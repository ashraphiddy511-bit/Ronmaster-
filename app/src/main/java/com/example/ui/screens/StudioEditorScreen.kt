package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AspectRatioOption
import com.example.data.CoverKey
import com.example.data.EqPreset
import com.example.data.FilterPreset
import com.example.data.PlanTier
import com.example.data.ResolutionOption
import com.example.data.StudioProject
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.TransitionPreset
import com.example.data.UserProfile
import com.example.data.safeEnum
import com.example.ui.EditorToolTab
import com.example.ui.components.AudioMixerDeck
import com.example.ui.components.FilterThumbnailPreview
import com.example.ui.components.MonitorPreview
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TimelineStrip
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.RecordingCoral
import com.example.ui.theme.StudioDeck
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.TimelineSurface

@Composable
fun StudioEditorScreen(
    project: StudioProject?,
    clips: List<TimelineClip>,
    profile: UserProfile?,
    selectedClipId: String?,
    activeToolTab: EditorToolTab,
    playheadMs: Long,
    isPlaying: Boolean,
    transitionTick: Int,
    showGrid: Boolean,
    isSyncing: Boolean,
    onSelectToolTab: (EditorToolTab) -> Unit,
    onSelectClip: (TimelineClip) -> Unit,
    onSeek: (Long, Long) -> Unit,
    onTogglePlay: (Long) -> Unit,
    onToggleGrid: () -> Unit,
    onApplyFilter: (String, FilterPreset) -> Unit,
    onApplyTransition: (String, TransitionPreset) -> Unit,
    onPreviewTransition: () -> Unit,
    onUpdateProject: (String, Map<String, Any>, Boolean) -> Unit,
    onAddImportedClip: (String, TrackType, String, String, CoverKey, Int) -> Unit,
    onUpdateClip: (String, String, Map<String, Any>) -> Unit,
    onDeleteClip: (String, String, Long) -> Unit,
    onOpenExport: () -> Unit,
    onGoProjects: () -> Unit,
) {
    if (project == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "No project selected",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Open or create a cloud project first to launch the 4K studio editor.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onGoProjects,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianCanvas),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Go to Projects")
            }
        }
        return
    }

    val context = LocalContext.current
    val planTier = safeEnum(profile?.planTier, PlanTier.FREE)
    val aspectRatio = safeEnum(project.aspectRatio, AspectRatioOption.RATIO_16_9)
    val resolution = safeEnum(project.resolution, ResolutionOption.UHD_4K)
    val activeFilter = safeEnum(project.activeFilter, FilterPreset.TEAL_ORANGE)
    val activeTransition = safeEnum(project.activeTransition, TransitionPreset.CROSS_DISSOLVE)
    val eqPreset = safeEnum(project.eqPreset, EqPreset.CINEMA_WIDE)

    val videoClips = clips.filter { safeEnum(it.trackType, TrackType.VIDEO) == TrackType.VIDEO }
    val selectedClip = clips.firstOrNull { it.id == selectedClipId } ?: videoClips.firstOrNull()
    val totalDurationMs = (project.durationSec * 1000L).coerceAtLeast(15000L)

    // Determine currently displayed clip frame from playhead
    val previewClip = if (videoClips.isNotEmpty()) {
        val index = ((playheadMs / 15000L).toInt()).coerceIn(0, videoClips.lastIndex)
        videoClips[index]
    } else null

    // Local live slider state synced to project changes
    var filterIntensity by remember(project.id, project.filterIntensity) { mutableIntStateOf(project.filterIntensity.toInt()) }
    var exposure by remember(project.id, project.exposure) { mutableIntStateOf(project.exposure.toInt()) }
    var contrast by remember(project.id, project.contrast) { mutableIntStateOf(project.contrast.toInt()) }
    var saturation by remember(project.id, project.saturation) { mutableIntStateOf(project.saturation.toInt()) }
    var transitionDurMs by remember(project.id, project.transitionDurationMs) { mutableIntStateOf(project.transitionDurationMs.toInt()) }
    var masterVol by remember(project.id, project.masterVolume) { mutableIntStateOf(project.masterVolume.toInt()) }
    var voiceGainDb by remember(project.id, project.voiceGainDb) { mutableIntStateOf(project.voiceGainDb.toInt()) }
    var musicVol by remember(project.id, project.musicVolume) { mutableIntStateOf(project.musicVolume.toInt()) }
    var noiseRed by remember(project.id, project.noiseReduction) { mutableIntStateOf(project.noiseReduction.toInt()) }

    LaunchedEffect(project.id) {
        filterIntensity = project.filterIntensity.toInt()
        exposure = project.exposure.toInt()
        contrast = project.contrast.toInt()
        saturation = project.saturation.toInt()
        transitionDurMs = project.transitionDurationMs.toInt()
        masterVol = project.masterVolume.toInt()
        voiceGainDb = project.voiceGainDb.toInt()
        musicVol = project.musicVolume.toInt()
        noiseRed = project.noiseReduction.toInt()
    }

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAddImportedClip(
                project.id,
                TrackType.VIDEO,
                "Imported Clip",
                uri.toString(),
                CoverKey.STUDIO,
                clips.size
            )
        }
    }

    // Storage Access Framework Audio Picker (zero storage permission!)
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Provider may not grant persistable permission
            }
            onAddImportedClip(
                project.id,
                TrackType.MUSIC,
                "Imported Track",
                uri.toString(),
                CoverKey.STUDIO,
                clips.size
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top studio bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioDeck)
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (isSyncing) BroadcastAmber else StudioEmerald,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isSyncing) "Syncing..." else "Cloud Synced • ${aspectRatio.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSyncing) BroadcastAmber else StudioEmerald
                    )
                }
            }
            IconButton(
                onClick = onToggleGrid,
                modifier = Modifier.testTag("toggle_grid_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridOn,
                    contentDescription = "Toggle cinema grid",
                    tint = if (showGrid) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onOpenExport,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianCanvas
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("studio_export_button")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Live 4K Monitor Preview
        MonitorPreview(
            sourceKey = previewClip?.sourceKey ?: project.coverKey,
            localUri = previewClip?.localUri ?: "",
            aspectRatio = aspectRatio,
            resolution = resolution,
            fps = project.fps,
            filter = activeFilter,
            filterIntensity = filterIntensity,
            exposure = exposure,
            contrast = contrast,
            saturation = saturation,
            transition = activeTransition,
            transitionDurationMs = transitionDurMs,
            transitionTick = transitionTick,
            playheadMs = playheadMs,
            showGrid = showGrid,
            showWatermark = !planTier.removesWatermark,
        )

        // Transport bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianCanvas)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onSeek(0L, totalDurationMs) },
                    modifier = Modifier.testTag("jump_start_button")
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Jump to start", tint = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(
                    onClick = { onTogglePlay(totalDurationMs) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ElectricCyan)
                        .testTag("play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = ObsidianCanvas
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("import_media_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Media", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("import_audio_button")
                ) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Audio", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Multi-track timeline
        TimelineStrip(
            clips = clips,
            selectedClipId = selectedClip?.id,
            playheadMs = playheadMs,
            totalDurationMs = totalDurationMs,
            onSelectClip = onSelectClip,
            onSeek = { ms -> onSeek(ms, totalDurationMs) }
        )

        // Editor tool tabs
        TabRow(
            selectedTabIndex = activeToolTab.ordinal,
            containerColor = StudioDeck,
            contentColor = ElectricCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[activeToolTab.ordinal]),
                    color = ElectricCyan
                )
            }
        ) {
            EditorToolTab.entries.forEach { tab ->
                Tab(
                    selected = activeToolTab == tab,
                    onClick = { onSelectToolTab(tab) },
                    text = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Active Tool Deck
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ObsidianCanvas)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            when (activeToolTab) {
                EditorToolTab.CLIP -> {
                    ClipInspectorPanel(
                        clip = selectedClip,
                        remainingAfterDelete = (clips.size - 1L).coerceAtLeast(0L),
                        onUpdateClip = { updates ->
                            selectedClip?.let { onUpdateClip(project.id, it.id, updates) }
                        },
                        onDeleteClip = {
                            selectedClip?.let {
                                onDeleteClip(project.id, it.id, (clips.size - 1L).coerceAtLeast(0L))
                            }
                        }
                    )
                }
                EditorToolTab.FILTERS -> {
                    FiltersDeck(
                        sourceKey = previewClip?.sourceKey ?: project.coverKey,
                        activeFilter = activeFilter,
                        intensity = filterIntensity,
                        exposure = exposure,
                        contrast = contrast,
                        saturation = saturation,
                        onSelectFilter = { onApplyFilter(project.id, it) },
                        onIntensityChange = { filterIntensity = it },
                        onExposureChange = { exposure = it },
                        onContrastChange = { contrast = it },
                        onSaturationChange = { saturation = it },
                        onCommit = {
                            onUpdateProject(
                                project.id,
                                mapOf(
                                    "filterIntensity" to filterIntensity.toLong(),
                                    "exposure" to exposure.toLong(),
                                    "contrast" to contrast.toLong(),
                                    "saturation" to saturation.toLong(),
                                ),
                                true
                            )
                        }
                    )
                }
                EditorToolTab.TRANSITIONS -> {
                    TransitionsDeck(
                        activeTransition = activeTransition,
                        durationMs = transitionDurMs,
                        onSelect = { onApplyTransition(project.id, it) },
                        onDurationChange = { transitionDurMs = it },
                        onCommitDuration = {
                            onUpdateProject(project.id, mapOf("transitionDurationMs" to transitionDurMs.toLong()), true)
                        },
                        onPreview = onPreviewTransition
                    )
                }
                EditorToolTab.AUDIO -> {
                    AudioMixerDeck(
                        masterVolume = masterVol,
                        voiceGainDb = voiceGainDb,
                        musicVolume = musicVol,
                        noiseReduction = noiseRed,
                        eqPreset = eqPreset,
                        isPlaying = isPlaying,
                        onMasterVolumeChange = { masterVol = it },
                        onVoiceGainChange = { voiceGainDb = it },
                        onMusicVolumeChange = { musicVol = it },
                        onNoiseReductionChange = { noiseRed = it },
                        onEqPresetSelected = { preset ->
                            onUpdateProject(project.id, mapOf("eqPreset" to preset.name), true)
                        },
                        onCommitChanges = {
                            onUpdateProject(
                                project.id,
                                mapOf(
                                    "masterVolume" to masterVol.toLong(),
                                    "voiceGainDb" to voiceGainDb.toLong(),
                                    "musicVolume" to musicVol.toLong(),
                                    "noiseReduction" to noiseRed.toLong(),
                                ),
                                true
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClipInspectorPanel(
    clip: TimelineClip?,
    remainingAfterDelete: Long,
    onUpdateClip: (Map<String, Any>) -> Unit,
    onDeleteClip: () -> Unit,
) {
    if (clip == null) {
        Text(
            text = "Select a video or audio clip on the timeline to trim, adjust speed, or mute.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
        return
    }
    var volume by remember(clip.id, clip.volume) { mutableIntStateOf(clip.volume.toInt()) }
    var durationSec by remember(clip.id, clip.durationMs) { mutableIntStateOf((clip.durationMs / 1000L).toInt().coerceAtLeast(1)) }
    val speedOptions = listOf(50L, 100L, 150L, 200L, 300L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(clip.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${clip.trackType} • ${clip.durationMs / 1000L}s • ${clip.speedPercent / 100f}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }
            IconButton(
                onClick = { onUpdateClip(mapOf("muted" to !clip.muted)) },
                modifier = Modifier.testTag("clip_mute_button")
            ) {
                Icon(
                    imageVector = if (clip.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = if (clip.muted) "Unmute clip" else "Mute clip",
                    tint = if (clip.muted) RecordingCoral else StudioEmerald
                )
            }
            IconButton(
                onClick = onDeleteClip,
                modifier = Modifier.testTag("clip_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete clip ($remainingAfterDelete left)",
                    tint = RecordingCoral
                )
            }
        }

        Text("Playback Speed", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            speedOptions.forEach { sp ->
                FilterChip(
                    selected = clip.speedPercent == sp,
                    onClick = { onUpdateClip(mapOf("speedPercent" to sp)) },
                    label = { Text("${sp / 100f}x") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = ElectricCyan
                    )
                )
            }
        }

        StudioSliderRow(
            label = "Trim Duration",
            valueText = "${durationSec}s",
            value = durationSec.toFloat(),
            range = 1f..60f,
            accent = ElectricCyan,
            onValueChange = { durationSec = it.toInt() },
            onFinished = { onUpdateClip(mapOf("durationMs" to durationSec * 1000L)) }
        )

        StudioSliderRow(
            label = "Clip Volume",
            valueText = "$volume%",
            value = volume.toFloat(),
            range = 0f..150f,
            accent = StudioEmerald,
            onValueChange = { volume = it.toInt() },
            onFinished = { onUpdateClip(mapOf("volume" to volume.toLong())) }
        )
    }
}

@Composable
private fun FiltersDeck(
    sourceKey: String,
    activeFilter: FilterPreset,
    intensity: Int,
    exposure: Int,
    contrast: Int,
    saturation: Int,
    onSelectFilter: (FilterPreset) -> Unit,
    onIntensityChange: (Int) -> Unit,
    onExposureChange: (Int) -> Unit,
    onContrastChange: (Int) -> Unit,
    onSaturationChange: (Int) -> Unit,
    onCommit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterPreset.entries.forEach { preset ->
                val selected = preset == activeFilter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(78.dp)
                        .clickable { onSelectFilter(preset) }
                        .testTag("filter_${preset.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp, 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        FilterThumbnailPreview(
                            sourceKey = sourceKey,
                            filter = preset,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (preset.proOnly) {
                            Surface(
                                color = BroadcastAmber,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                            ) {
                                Text(
                                    text = "PRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianCanvas,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioSliderRow("LUT Intensity", "$intensity%", intensity.toFloat(), 0f..100f, ElectricCyan, { onIntensityChange(it.toInt()) }, onCommit)
            StudioSliderRow("Exposure", if (exposure > 0) "+$exposure" else "$exposure", exposure.toFloat(), -50f..50f, BroadcastAmber, { onExposureChange(it.toInt()) }, onCommit)
            StudioSliderRow("Contrast", if (contrast > 0) "+$contrast" else "$contrast", contrast.toFloat(), -50f..50f, StudioEmerald, { onContrastChange(it.toInt()) }, onCommit)
            StudioSliderRow("Saturation", if (saturation > 0) "+$saturation" else "$saturation", saturation.toFloat(), -50f..50f, Color(0xFFA78BFA), { onSaturationChange(it.toInt()) }, onCommit)
        }
    }
}

@Composable
private fun TransitionsDeck(
    activeTransition: TransitionPreset,
    durationMs: Int,
    onSelect: (TransitionPreset) -> Unit,
    onDurationChange: (Int) -> Unit,
    onCommitDuration: () -> Unit,
    onPreview: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Custom Transitions", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(
                onClick = onPreview,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("preview_transition_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Preview FX")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TransitionPreset.entries.forEach { preset ->
                val selected = preset == activeTransition
                Column(
                    modifier = Modifier
                        .width(108.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else TimelineSurface)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) BroadcastAmber else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(preset) }
                        .padding(12.dp)
                        .testTag("transition_${preset.name.lowercase()}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (selected) BroadcastAmber else ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        if (preset.proOnly) {
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelSmall,
                                color = BroadcastAmber
                            )
                        }
                    }
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        StudioSliderRow(
            label = "Transition Duration",
            valueText = "${durationMs} ms",
            value = durationMs.toFloat(),
            range = 150f..2000f,
            accent = BroadcastAmber,
            onValueChange = { onDurationChange(it.toInt()) },
            onFinished = onCommitDuration
        )
    }
}
