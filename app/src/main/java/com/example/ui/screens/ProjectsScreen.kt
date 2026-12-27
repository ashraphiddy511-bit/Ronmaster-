package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AspectRatioOption
import com.example.data.CoverKey
import com.example.data.PlanTier
import com.example.data.ResolutionOption
import com.example.data.StudioProject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.coverDrawableFor
import com.example.data.safeEnum
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.RecordingCoral
import com.example.ui.theme.StudioDeck
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.TimelineSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    projectsState: UiState<List<StudioProject>>,
    profile: UserProfile?,
    onOpenProject: (String) -> Unit,
    onCreateProject: (String, AspectRatioOption, ResolutionOption, CoverKey) -> Unit,
    onDeleteProject: (String) -> Unit,
    onUpgradeClick: () -> Unit,
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var projectPendingDelete by remember { mutableStateOf<StudioProject?>(null) }

    val planTier = safeEnum(profile?.planTier, PlanTier.FREE)
    val usedMb = (projectsState as? UiState.Success)?.data?.sumOf { it.cloudSizeMb } ?: (profile?.storageUsedMb ?: 0L)
    val quotaMb = profile?.storageQuotaMb ?: planTier.quotaMb
    val usageFraction = (usedMb.toFloat() / quotaMb.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.brand_wordmark),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cloud Video & Audio Studio",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = onUpgradeClick,
                        shape = RoundedCornerShape(12.dp),
                        color = if (planTier == PlanTier.FREE) BroadcastAmber.copy(alpha = 0.16f) else StudioEmerald.copy(alpha = 0.16f),
                        modifier = Modifier.testTag("plan_badge_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Plan tier",
                                tint = if (planTier == PlanTier.FREE) BroadcastAmber else StudioEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = planTier.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (planTier == PlanTier.FREE) BroadcastAmber else StudioEmerald
                            )
                        }
                    }
                }
            }

            // Cloud Storage Strip
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(StudioDeck, Color(0xFF102029))
                            )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = StudioEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Direct Cloud Store",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${usedMb} MB / ${planTier.quotaDisplay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                    LinearProgressIndicator(
                        progress = { usageFraction },
                        color = if (usageFraction > 0.85f) RecordingCoral else ElectricCyan,
                        trackColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Projects List
            when (projectsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RecordingCoral.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = projectsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RecordingCoral,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val projects = projectsState.data
                    if (projects.isEmpty()) {
                        item {
                            EmptyProjectsCard(
                                onCreateClick = { showCreateSheet = true },
                                onSampleClick = {
                                    onCreateProject(
                                        "Coastal Reel 4K",
                                        AspectRatioOption.RATIO_16_9,
                                        ResolutionOption.UHD_4K,
                                        CoverKey.SUNSET,
                                    )
                                }
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "SYNCED PROJECTS (${projects.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(projects, key = { it.id }) { project ->
                            ProjectCard(
                                project = project,
                                onOpen = { onOpenProject(project.id) },
                                onDelete = { projectPendingDelete = project }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = ElectricCyan,
            contentColor = ObsidianCanvas,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("new_project_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Text(
                    text = stringResource(R.string.new_project),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = StudioDeck,
        ) {
            CreateProjectSheetContent(
                onCancel = { showCreateSheet = false },
                onConfirm = { title, ratio, res, cover ->
                    showCreateSheet = false
                    onCreateProject(title, ratio, res, cover)
                }
            )
        }
    }

    projectPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
            containerColor = StudioDeck,
            title = { Text("Delete Project?") },
            text = { Text("Remove \"${target.title}\" and all its timeline clips from your cloud studio?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target.id)
                        projectPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_project")
                ) {
                    Text("Delete", color = RecordingCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProjectCard(
    project: StudioProject,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val ratio = safeEnum(project.aspectRatio, AspectRatioOption.RATIO_16_9)
    val res = safeEnum(project.resolution, ResolutionOption.UHD_4K)
    val fallbackRes = coverDrawableFor(project.coverKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(StudioDeck)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 8.5f)
        ) {
            AsyncImage(
                model = fallbackRes,
                contentDescription = project.title,
                placeholder = previewPainter,
                error = painterResource(fallbackRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianCanvas.copy(alpha = 0.85f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallBadge(res.label, if (res.requiresPro) BroadcastAmber else StudioEmerald)
                SmallBadge("${project.fps} FPS", ElectricCyan)
                SmallBadge(ratio.label, Color.White)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ElectricCyan.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Open in studio",
                        tint = ObsidianCanvas,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${project.clipCount} clips • ${project.durationSec}s • ${project.cloudSizeMb} MB • ${project.status.replace('_', ' ')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (project.status == "EXPORTED") StudioEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_project_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete project",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyProjectsCard(
    onCreateClick: () -> Unit,
    onSampleClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(StudioDeck)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ElectricCyan.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MovieCreation,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(
            text = stringResource(R.string.empty_projects_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.empty_projects_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onSampleClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianCanvas
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("load_sample_project_button")
        ) {
            Text(stringResource(R.string.load_sample_project))
        }
        OutlinedButton(
            onClick = onCreateClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("empty_create_project_button")
        ) {
            Text("Custom Studio Setup")
        }
    }
}

@Composable
private fun CreateProjectSheetContent(
    onCancel: () -> Unit,
    onConfirm: (String, AspectRatioOption, ResolutionOption, CoverKey) -> Unit,
) {
    var title by remember { mutableStateOf("RonMaster 4K Cut") }
    var ratio by remember { mutableStateOf(AspectRatioOption.RATIO_16_9) }
    var resolution by remember { mutableStateOf(ResolutionOption.UHD_4K) }
    var cover by remember { mutableStateOf(CoverKey.SUNSET) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "New Studio Project",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 80) title = it },
            label = { Text("Project Title") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("project_title_input")
        )

        Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectRatioOption.entries.forEach { option ->
                FilterChip(
                    selected = ratio == option,
                    onClick = { ratio = option },
                    label = { Text("${option.label} • ${option.platformHint}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = ElectricCyan,
                    )
                )
            }
        }

        Text("Target Quality", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResolutionOption.entries.forEach { option ->
                FilterChip(
                    selected = resolution == option,
                    onClick = { resolution = option },
                    label = { Text(option.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = BroadcastAmber,
                    )
                )
            }
        }

        Text("Starter Footage Frame", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CoverKey.entries.forEach { key ->
                val selected = cover == key
                val preview = if (LocalInspectionMode.current) painterResource(key.drawableRes) else null
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { cover = key }
                ) {
                    AsyncImage(
                        model = key.drawableRes,
                        contentDescription = key.label,
                        placeholder = preview,
                        error = painterResource(key.drawableRes),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onConfirm(title, ratio, resolution, cover) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianCanvas
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("confirm_create_project")
            ) {
                Text("Create & Open")
            }
        }
    }
}

@Composable
private fun SmallBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ObsidianCanvas.copy(alpha = 0.8f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
