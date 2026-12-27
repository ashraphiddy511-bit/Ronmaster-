package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromStudio
import com.example.data.StudioRepository
import com.example.data.UiState
import com.example.ui.StudioDestination
import com.example.ui.StudioViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CloudMonetizationScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.StudioEditorScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.RonMasterTheme
import com.example.ui.theme.StudioDeck
import com.example.ui.theme.TextMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RonMasterTheme {
                RonMasterRoot()
            }
        }
    }
}

private data class NavEntry(
    val destination: StudioDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_ENTRIES = listOf(
    NavEntry(StudioDestination.PROJECTS, R.string.nav_projects, Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen, "nav_projects"),
    NavEntry(StudioDestination.STUDIO, R.string.nav_studio, Icons.Rounded.MovieCreation, Icons.Outlined.MovieCreation, "nav_studio"),
    NavEntry(StudioDestination.EXPORT, R.string.nav_export, Icons.Rounded.FileUpload, Icons.Outlined.FileUpload, "nav_export"),
    NavEntry(StudioDestination.CLOUD, R.string.nav_cloud, Icons.Rounded.CloudDone, Icons.Outlined.CloudQueue, "nav_cloud"),
)

@Composable
private fun RonMasterRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            RonMasterStudioShell(
                currentUserId = uid,
                currentUserName = user.displayName ?: "RonMaster Creator",
                currentUserEmail = user.email ?: "",
            )
        }
    }
}

@Composable
private fun RonMasterStudioShell(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(
                    repository = StudioRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentUserEmail = currentUserEmail,
                )
            }
        }
    )

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val clipsState by viewModel.clipsState.collectAsStateWithLifecycle()
    val exportsState by viewModel.exportsState.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val activeToolTab by viewModel.editorToolTab.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val transitionTick by viewModel.transitionPreviewTick.collectAsStateWithLifecycle()
    val showGrid by viewModel.showGridOverlay.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back handler returns from secondary tabs to Projects
    BackHandler(enabled = currentTab != StudioDestination.PROJECTS) {
        viewModel.navigateTo(StudioDestination.PROJECTS)
    }

    val profile = (profileState as? UiState.Success)?.data
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val clips = (clipsState as? UiState.Success)?.data.orEmpty()
    val activeProject = viewModel.activeProjectFrom(projects)
    val usedStorageMb = projects.sumOf { it.cloudSizeMb }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = StudioDeck,
                        tonalElevation = 0.dp,
                    ) {
                        NAV_ENTRIES.forEach { entry ->
                            val selected = currentTab == entry.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(entry.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = stringResource(entry.labelRes)
                                    )
                                },
                                label = { Text(stringResource(entry.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(entry.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = StudioDeck) {
                        NAV_ENTRIES.forEach { entry ->
                            val selected = currentTab == entry.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(entry.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = stringResource(entry.labelRes)
                                    )
                                },
                                label = { Text(stringResource(entry.labelRes), maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(entry.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        StudioDestination.PROJECTS -> ProjectsScreen(
                            projectsState = projectsState,
                            profile = profile,
                            onOpenProject = viewModel::openProject,
                            onCreateProject = { title, ratio, res, cover ->
                                viewModel.createNewProject(title, ratio, res, cover)
                            },
                            onDeleteProject = viewModel::deleteProject,
                            onUpgradeClick = { viewModel.navigateTo(StudioDestination.CLOUD) }
                        )
                        StudioDestination.STUDIO -> StudioEditorScreen(
                            project = activeProject,
                            clips = clips,
                            profile = profile,
                            selectedClipId = selectedClipId,
                            activeToolTab = activeToolTab,
                            playheadMs = playheadMs,
                            isPlaying = isPlaying,
                            transitionTick = transitionTick,
                            showGrid = showGrid,
                            isSyncing = isSyncing,
                            onSelectToolTab = viewModel::setEditorToolTab,
                            onSelectClip = { viewModel.selectClip(it.id) },
                            onSeek = viewModel::seekTo,
                            onTogglePlay = viewModel::togglePlayback,
                            onToggleGrid = viewModel::toggleGridOverlay,
                            onApplyFilter = viewModel::applyFilter,
                            onApplyTransition = viewModel::applyTransition,
                            onPreviewTransition = viewModel::triggerTransitionPreview,
                            onUpdateProject = viewModel::updateProject,
                            onAddImportedClip = viewModel::addImportedClip,
                            onUpdateClip = viewModel::updateClip,
                            onDeleteClip = viewModel::deleteClip,
                            onOpenExport = { viewModel.navigateTo(StudioDestination.EXPORT) },
                            onGoProjects = { viewModel.navigateTo(StudioDestination.PROJECTS) }
                        )
                        StudioDestination.EXPORT -> ExportScreen(
                            project = activeProject,
                            profile = profile,
                            exportsState = exportsState,
                            exportProgress = exportProgress,
                            onRunExport = viewModel::runExport,
                            onMarkShared = viewModel::markExportShared,
                            onDeleteExport = viewModel::deleteExport,
                            onUpgradeClick = { viewModel.navigateTo(StudioDestination.CLOUD) }
                        )
                        StudioDestination.CLOUD -> CloudMonetizationScreen(
                            displayName = currentUserName,
                            email = currentUserEmail,
                            profile = profile,
                            projectCount = projects.size,
                            usedStorageMb = usedStorageMb,
                            onSelectPlan = viewModel::selectPlanTier,
                            onSignOut = {
                                viewModel.pausePlayback()
                                signOutFromStudio(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}
