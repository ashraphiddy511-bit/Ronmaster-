package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AspectRatioOption
import com.example.data.CodecOption
import com.example.data.CoverKey
import com.example.data.EqPreset
import com.example.data.ExportRecord
import com.example.data.FilterPreset
import com.example.data.PlanTier
import com.example.data.ResolutionOption
import com.example.data.SocialDestination
import com.example.data.StudioProject
import com.example.data.StudioRepository
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.TransitionPreset
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.safeEnum
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudioDestination {
    PROJECTS, STUDIO, EXPORT, CLOUD
}

enum class EditorToolTab(val label: String) {
    CLIP("Clips"), FILTERS("Filters"), TRANSITIONS("Transitions"), AUDIO("Audio")
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String,
) : ViewModel() {

    private val _currentTab = MutableStateFlow(StudioDestination.PROJECTS)
    val currentTab: StateFlow<StudioDestination> = _currentTab.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _editorToolTab = MutableStateFlow(EditorToolTab.FILTERS)
    val editorToolTab: StateFlow<EditorToolTab> = _editorToolTab.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _transitionPreviewTick = MutableStateFlow(0)
    val transitionPreviewTick: StateFlow<Int> = _transitionPreviewTick.asStateFlow()

    private val _showGridOverlay = MutableStateFlow(true)
    val showGridOverlay: StateFlow<Boolean> = _showGridOverlay.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _exportProgress = MutableStateFlow<Float?>(null)
    val exportProgress: StateFlow<Float?> = _exportProgress.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private var playbackJob: Job? = null

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("profile", error) { emit(UiState.Error(it)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val projectsState: StateFlow<UiState<List<StudioProject>>> = repository.observeProjects(currentUserId)
        .map<List<StudioProject>, UiState<List<StudioProject>>> { list ->
            if (_selectedProjectId.value == null && list.isNotEmpty()) {
                _selectedProjectId.value = list.first().id
            }
            UiState.Success(list)
        }
        .catch { error -> handleStreamError("projects", error) { emit(UiState.Error(it)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val clipsState: StateFlow<UiState<List<TimelineClip>>> = _selectedProjectId
        .flatMapLatest { projId ->
            if (projId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeClips(currentUserId, projId)
                    .map<List<TimelineClip>, UiState<List<TimelineClip>>> { UiState.Success(it) }
                    .catch { error -> handleStreamError("clips", error) { emit(UiState.Error(it)) } }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val exportsState: StateFlow<UiState<List<ExportRecord>>> = repository.observeExports(currentUserId)
        .map<List<ExportRecord>, UiState<List<ExportRecord>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("exports", error) { emit(UiState.Error(it)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, currentUserName)
        }
    }

    fun navigateTo(destination: StudioDestination) {
        if (destination != StudioDestination.STUDIO) {
            pausePlayback()
        }
        _currentTab.value = destination
    }

    fun openProject(projectId: String) {
        _selectedProjectId.value = projectId
        _selectedClipId.value = null
        _playheadMs.value = 0L
        pausePlayback()
        _currentTab.value = StudioDestination.STUDIO
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
    }

    fun setEditorToolTab(tab: EditorToolTab) {
        _editorToolTab.value = tab
    }

    fun toggleGridOverlay() {
        _showGridOverlay.value = !_showGridOverlay.value
    }

    fun seekTo(ms: Long, maxMs: Long) {
        _playheadMs.value = ms.coerceIn(0L, maxMs.coerceAtLeast(1000L))
    }

    fun triggerTransitionPreview() {
        _transitionPreviewTick.value += 1
    }

    fun togglePlayback(totalDurationMs: Long) {
        if (_isPlaying.value) {
            pausePlayback()
            return
        }
        val safeTotal = totalDurationMs.coerceAtLeast(5000L)
        _isPlaying.value = true
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastClipIdx = (_playheadMs.value / 15000L)
            while (_isPlaying.value) {
                delay(40L)
                val next = _playheadMs.value + 40L
                val newClipIdx = next / 15000L
                if (newClipIdx != lastClipIdx) {
                    lastClipIdx = newClipIdx
                    _transitionPreviewTick.value += 1
                }
                if (next >= safeTotal) {
                    _playheadMs.value = 0L
                    lastClipIdx = 0L
                    _transitionPreviewTick.value += 1
                } else {
                    _playheadMs.value = next
                }
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun createNewProject(
        title: String,
        aspectRatio: AspectRatioOption,
        resolution: ResolutionOption,
        coverKey: CoverKey,
        fps: Long = 60L,
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val estimatedMb = if (resolution == ResolutionOption.UHD_4K) 420L else if (resolution == ResolutionOption.RAW_4K_60) 780L else 180L
            val project = StudioProject(
                title = title.trim().ifEmpty { "RonMaster Edit" },
                aspectRatio = aspectRatio.name,
                resolution = resolution.name,
                fps = fps,
                durationSec = 45L,
                activeFilter = FilterPreset.TEAL_ORANGE.name,
                filterIntensity = 70L,
                exposure = 0L,
                contrast = 8L,
                saturation = 6L,
                activeTransition = TransitionPreset.CROSS_DISSOLVE.name,
                transitionDurationMs = 450L,
                masterVolume = 100L,
                voiceGainDb = 0L,
                musicVolume = 65L,
                noiseReduction = 35L,
                eqPreset = EqPreset.CINEMA_WIDE.name,
                clipCount = 3L,
                coverKey = coverKey.name,
                status = "CLOUD_SYNCED",
                cloudSizeMb = estimatedMb,
                socialTarget = if (aspectRatio == AspectRatioOption.RATIO_9_16) {
                    SocialDestination.TIKTOK_REELS.name
                } else {
                    SocialDestination.YOUTUBE_4K.name
                },
            )
            val result = repository.createProject(project)
            result.onSuccess { newId ->
                val starterClips = listOf(
                    TimelineClip(
                        trackType = TrackType.VIDEO.name,
                        label = "${coverKey.label} Intro",
                        sourceKey = coverKey.name,
                        startMs = 0L,
                        durationMs = 15000L,
                        transitionAfter = TransitionPreset.WHIP_PAN.name,
                        orderIndex = 0L
                    ),
                    TimelineClip(
                        trackType = TrackType.VIDEO.name,
                        label = "Tokyo Neon Sequence",
                        sourceKey = CoverKey.NEON.name,
                        startMs = 15000L,
                        durationMs = 15000L,
                        transitionAfter = TransitionPreset.CROSS_DISSOLVE.name,
                        orderIndex = 1L
                    ),
                    TimelineClip(
                        trackType = TrackType.VIDEO.name,
                        label = "Alpine Twilight Outro",
                        sourceKey = CoverKey.ALPINE.name,
                        startMs = 30000L,
                        durationMs = 15000L,
                        transitionAfter = TransitionPreset.LUMA_FADE.name,
                        orderIndex = 2L
                    ),
                    TimelineClip(
                        trackType = TrackType.VOICE.name,
                        label = "Studio Voiceover",
                        sourceKey = coverKey.name,
                        startMs = 0L,
                        durationMs = 28000L,
                        volume = 110L,
                        orderIndex = 3L
                    ),
                    TimelineClip(
                        trackType = TrackType.MUSIC.name,
                        label = "Synthwave Score",
                        sourceKey = coverKey.name,
                        startMs = 0L,
                        durationMs = 45000L,
                        volume = 65L,
                        orderIndex = 4L
                    ),
                )
                starterClips.forEach { clip -> repository.addClip(newId, clip) }
                refreshCloudUsage()
                _selectedProjectId.value = newId
                _currentTab.value = StudioDestination.STUDIO
                _toastMessages.emit("Project created & synced to cloud")
            }.onFailure {
                _toastMessages.emit("Could not create project: ${it.message}")
            }
            _isSyncing.value = false
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.deleteProject(projectId)
                .onSuccess {
                    if (_selectedProjectId.value == projectId) {
                        _selectedProjectId.value = null
                    }
                    refreshCloudUsage()
                    _toastMessages.emit("Project removed from cloud")
                }
                .onFailure {
                    _toastMessages.emit("Delete failed: ${it.message}")
                }
            _isSyncing.value = false
        }
    }

    fun updateProject(projectId: String, updates: Map<String, Any>, silent: Boolean = true) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.updateProjectFields(projectId, updates)
                .onSuccess {
                    if (!silent) _toastMessages.emit("Saved to cloud")
                }
                .onFailure {
                    _toastMessages.emit("Sync error: ${it.message}")
                }
            _isSyncing.value = false
        }
    }

    fun applyFilter(projectId: String, filter: FilterPreset) {
        updateProject(projectId, mapOf("activeFilter" to filter.name))
    }

    fun applyTransition(projectId: String, transition: TransitionPreset) {
        updateProject(projectId, mapOf("activeTransition" to transition.name))
        triggerTransitionPreview()
    }

    fun addImportedClip(
        projectId: String,
        trackType: TrackType,
        label: String,
        localUri: String,
        sourceKey: CoverKey = CoverKey.STUDIO,
        existingCount: Int,
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val clip = TimelineClip(
                trackType = trackType.name,
                label = label.take(60),
                sourceKey = if (localUri.isNotBlank()) "LOCAL_URI" else sourceKey.name,
                localUri = localUri.take(500),
                startMs = (existingCount * 10000L).coerceAtMost(3500000L),
                durationMs = 15000L,
                volume = if (trackType == TrackType.MUSIC) 70L else 100L,
                transitionAfter = TransitionPreset.CROSS_DISSOLVE.name,
                orderIndex = existingCount.toLong().coerceAtMost(99L),
            )
            repository.addClip(projectId, clip)
                .onSuccess { newClipId ->
                    _selectedClipId.value = newClipId
                    repository.updateProjectFields(
                        projectId,
                        mapOf("clipCount" to (existingCount + 1L).coerceAtMost(50L))
                    )
                    _toastMessages.emit("Added ${trackType.label.lowercase()} clip to timeline")
                }
                .onFailure {
                    _toastMessages.emit("Failed to add clip: ${it.message}")
                }
            _isSyncing.value = false
        }
    }

    fun updateClip(projectId: String, clipId: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.updateClipFields(projectId, clipId, updates)
                .onFailure { _toastMessages.emit("Clip update failed: ${it.message}") }
            _isSyncing.value = false
        }
    }

    fun deleteClip(projectId: String, clipId: String, remainingCount: Long) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.deleteClip(projectId, clipId)
                .onSuccess {
                    if (_selectedClipId.value == clipId) _selectedClipId.value = null
                    repository.updateProjectFields(
                        projectId,
                        mapOf("clipCount" to remainingCount.coerceAtLeast(0L))
                    )
                    _toastMessages.emit("Clip removed")
                }
                .onFailure { _toastMessages.emit("Failed to remove clip: ${it.message}") }
            _isSyncing.value = false
        }
    }

    fun runExport(
        project: StudioProject,
        resolution: ResolutionOption,
        codec: CodecOption,
        fps: Long,
        bitrateMbps: Int,
        destination: SocialDestination,
        onComplete: (ExportRecord) -> Unit,
    ) {
        viewModelScope.launch {
            _exportProgress.value = 0.05f
            for (step in 1..10) {
                delay(160L)
                _exportProgress.value = step / 10f
            }
            val sizeMb = ((bitrateMbps * project.durationSec) / 8f * codec.sizeMultiplier)
                .toLong()
                .coerceIn(1L, 50000L)
            val record = ExportRecord(
                projectId = project.id,
                projectTitle = project.title,
                resolution = resolution.name,
                codec = codec.name,
                fps = fps,
                bitrateMbps = bitrateMbps.toLong(),
                estimatedSizeMb = sizeMb,
                destination = destination.name,
                status = "READY",
            )
            repository.recordExport(record)
                .onSuccess { id ->
                    repository.updateProjectFields(
                        project.id,
                        mapOf(
                            "status" to "EXPORTED",
                            "resolution" to resolution.name,
                            "fps" to fps,
                            "socialTarget" to destination.name,
                            "cloudSizeMb" to sizeMb.coerceAtMost(20000L),
                        )
                    )
                    refreshCloudUsage()
                    _toastMessages.emit("${resolution.label} master ready for ${destination.label}")
                    onComplete(record.copy(id = id))
                }
                .onFailure {
                    _toastMessages.emit("Export failed: ${it.message}")
                }
            _exportProgress.value = null
        }
    }

    fun markExportShared(exportId: String) {
        viewModelScope.launch {
            repository.updateExportStatus(exportId, "SHARED")
        }
    }

    fun deleteExport(exportId: String) {
        viewModelScope.launch {
            repository.deleteExport(exportId)
                .onSuccess { _toastMessages.emit("Export deleted from history") }
        }
    }

    fun selectPlanTier(tier: PlanTier) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.updatePlanTier(currentUserId, tier)
                .onSuccess { _toastMessages.emit("${tier.label} plan activated (${tier.quotaDisplay} cloud)") }
                .onFailure { _toastMessages.emit("Plan update failed: ${it.message}") }
            _isSyncing.value = false
        }
    }

    fun refreshCloudUsage() {
        viewModelScope.launch {
            val currentList = (projectsState.value as? UiState.Success)?.data ?: return@launch
            val totalMb = currentList.sumOf { it.cloudSizeMb }
            repository.updateStorageUsed(currentUserId, totalMb)
        }
    }

    fun activeProjectFrom(projects: List<StudioProject>): StudioProject? {
        val id = _selectedProjectId.value
        return projects.firstOrNull { it.id == id } ?: projects.firstOrNull()
    }

    private suspend fun handleStreamError(
        name: String,
        error: Throwable,
        emitError: suspend (String) -> Unit,
    ) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "Error observing $name", root)
        emitError(root.message ?: "Unable to sync $name")
    }

    override fun onCleared() {
        super.onCleared()
        pausePlayback()
    }

    private companion object {
        const val TAG = "StudioVM"
    }
}

fun formatTimecode(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val frames = ((ms % 1000L) * 30L / 1000L).coerceIn(0L, 29L)
    return "%02d:%02d:%02d".format(mins, secs, frames)
}
