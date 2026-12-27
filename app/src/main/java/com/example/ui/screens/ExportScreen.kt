package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CodecOption
import com.example.data.ExportRecord
import com.example.data.PlanTier
import com.example.data.ResolutionOption
import com.example.data.SocialDestination
import com.example.data.StudioProject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.safeEnum
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.RecordingCoral
import com.example.ui.theme.StudioDeck
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.TimelineSurface

@Composable
fun ExportScreen(
    project: StudioProject?,
    profile: UserProfile?,
    exportsState: UiState<List<ExportRecord>>,
    exportProgress: Float?,
    onRunExport: (StudioProject, ResolutionOption, CodecOption, Long, Int, SocialDestination, (ExportRecord) -> Unit) -> Unit,
    onMarkShared: (String) -> Unit,
    onDeleteExport: (String) -> Unit,
    onUpgradeClick: () -> Unit,
) {
    val context = LocalContext.current
    val planTier = safeEnum(profile?.planTier, PlanTier.FREE)

    var resolution by remember(project?.id) {
        mutableStateOf(
            if (planTier.unlocksProFx) safeEnum(project?.resolution, ResolutionOption.UHD_4K)
            else ResolutionOption.HD_1080P
        )
    }
    var codec by remember { mutableStateOf(CodecOption.H265_HEVC) }
    var fps by remember(project?.id) { mutableLongStateOf(project?.fps ?: 60L) }
    var bitrateMbps by remember(resolution) { mutableIntStateOf(resolution.defaultBitrateMbps) }
    var destination by remember(project?.id) {
        mutableStateOf(safeEnum(project?.socialTarget, SocialDestination.YOUTUBE_4K))
    }

    val durationSec = project?.durationSec ?: 45L
    val estimatedSizeMb = ((bitrateMbps * durationSec) / 8f * codec.sizeMultiplier)
        .toLong()
        .coerceAtLeast(1L)

    fun shareRecord(record: ExportRecord) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "RonMaster 4K Export: ${record.projectTitle}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Mastered with RonMaster (${record.resolution.replace('_', ' ')} • ${record.fps}fps • ${record.codec.replace('_', ' ')} • ${record.bitrateMbps} Mbps) ready for ${record.destination.replace('_', ' ')}."
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share RonMaster Export"))
        if (record.id.isNotBlank()) onMarkShared(record.id)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "4K Export & Social",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = project?.let { "Mastering \"${it.title}\" (${it.durationSec}s)" }
                        ?: "Select a project in Projects to configure export settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Estimated File Size Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF10222E), StudioDeck))
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ESTIMATED MASTER", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$estimatedSizeMb MB",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${resolution.dimensions} • ${fps}fps • ${codec.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BroadcastAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HighQuality,
                        contentDescription = null,
                        tint = BroadcastAmber,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // Resolution Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Resolution & Quality", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResolutionOption.entries.forEach { option ->
                        val locked = option.requiresPro && !planTier.unlocksProFx
                        val selected = option == resolution
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer else StudioDeck
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (locked) onUpgradeClick() else resolution = option
                                }
                                .padding(12.dp)
                                .testTag("export_res_${option.name.lowercase()}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurface
                                )
                                if (locked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Pro feature",
                                        tint = BroadcastAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${option.defaultBitrateMbps} Mbps",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (locked) BroadcastAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Codec + FPS + Bitrate
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioDeck)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Codec", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CodecOption.entries.forEach { option ->
                        FilterChip(
                            selected = codec == option,
                            onClick = { codec = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }

                Text("Frame Rate", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24L, 30L, 60L).forEach { value ->
                        FilterChip(
                            selected = fps == value,
                            onClick = { fps = value },
                            label = { Text("$value fps") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = BroadcastAmber
                            )
                        )
                    }
                }

                StudioSliderRow(
                    label = "Target Bitrate",
                    valueText = "$bitrateMbps Mbps",
                    value = bitrateMbps.toFloat(),
                    range = 8f..150f,
                    accent = ElectricCyan,
                    onValueChange = { bitrateMbps = it.toInt() },
                    onFinished = {}
                )
            }
        }

        // Direct Social Media Targets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Direct Social Destination", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SocialDestination.entries.forEach { target ->
                        val selected = target == destination
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) MaterialTheme.colorScheme.tertiaryContainer else StudioDeck)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) StudioEmerald else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { destination = target }
                                .padding(12.dp)
                                .testTag("social_${target.name.lowercase()}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) StudioEmerald else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = target.spec,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Render & Share Action
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (exportProgress != null) {
                    LinearProgressIndicator(
                        progress = { exportProgress },
                        color = StudioEmerald,
                        trackColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "Rendering ${resolution.label} master... ${(exportProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioEmerald
                    )
                }

                Button(
                    onClick = {
                        project?.let { proj ->
                            onRunExport(proj, resolution, codec, fps, bitrateMbps, destination) { record ->
                                shareRecord(record)
                            }
                        }
                    },
                    enabled = project != null && exportProgress == null,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianCanvas
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("render_and_share_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Render ${resolution.label} & Share to ${destination.label}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Export History
        item {
            Text(
                text = "CLOUD EXPORT HISTORY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        when (exportsState) {
            is UiState.Success -> {
                if (exportsState.data.isEmpty()) {
                    item {
                        Text(
                            text = "No exports yet. Render your first 4K master above to save it to your cloud history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(exportsState.data, key = { it.id }) { record ->
                        ExportHistoryRow(
                            record = record,
                            onShare = { shareRecord(record) },
                            onDelete = { onDeleteExport(record.id) }
                        )
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(exportsState.message, color = RecordingCoral, style = MaterialTheme.typography.bodySmall)
                }
            }
            UiState.Loading -> Unit
        }
    }
}

@Composable
private fun ExportHistoryRow(
    record: ExportRecord,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TimelineSurface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (record.status == "SHARED") ElectricCyan else StudioEmerald,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.projectTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${record.resolution.replace('_', ' ')} • ${record.fps}fps • ${record.estimatedSizeMb} MB • ${record.status}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onShare, modifier = Modifier.testTag("share_export_${record.id}")) {
            Icon(Icons.Rounded.Share, contentDescription = "Share export", tint = ElectricCyan)
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_export_${record.id}")) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete export", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
