package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.coverDrawableFor
import com.example.data.safeEnum
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MusicCyan
import com.example.ui.theme.RecordingCoral
import com.example.ui.theme.SfxAmber
import com.example.ui.theme.StudioDeck
import com.example.ui.theme.TimelineSurface
import com.example.ui.theme.VoiceViolet
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun TimelineStrip(
    clips: List<TimelineClip>,
    selectedClipId: String?,
    playheadMs: Long,
    totalDurationMs: Long,
    onSelectClip: (TimelineClip) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val videoClips = clips.filter { safeEnum(it.trackType, TrackType.VIDEO) == TrackType.VIDEO }
    val audioClips = clips.filter { safeEnum(it.trackType, TrackType.VIDEO) != TrackType.VIDEO }
    val scrollState = rememberScrollState()
    val safeTotal = totalDurationMs.coerceAtLeast(15000L)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioDeck)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            .padding(vertical = 8.dp)
    ) {
        // Scrubber slider synced to playhead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "00:00",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = (playheadMs.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac -> onSeek((frac * safeTotal).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = ElectricCyan,
                    activeTrackColor = ElectricCyan,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("timeline_scrubber")
            )
            Text(
                text = "%02d:%02d".format((safeTotal / 1000L) / 60L, (safeTotal / 1000L) % 60L),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(4.dp))

        // Video track
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackHeaderBadge(icon = Icons.Rounded.Videocam, tint = ElectricCyan)
            Spacer(Modifier.width(8.dp))
            if (videoClips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TimelineSurface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap Import Media to add video",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                videoClips.forEachIndexed { idx, clip ->
                    val isSelected = clip.id == selectedClipId
                    val fallbackRes = coverDrawableFor(clip.sourceKey)
                    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
                    val imageModel: Any = if (clip.localUri.isNotBlank()) clip.localUri else fallbackRes

                    Box(
                        modifier = Modifier
                            .width(128.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectClip(clip) }
                            .testTag("timeline_clip_${idx}")
                    ) {
                        AsyncImage(
                            model = imageModel,
                            contentDescription = clip.label,
                            placeholder = previewPainter,
                            error = painterResource(fallbackRes),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f))
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = clip.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (clip.muted) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeOff,
                                    contentDescription = "Muted",
                                    tint = RecordingCoral,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    // Transition diamond indicator between video clips
                    if (idx < videoClips.lastIndex) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(BroadcastAmber.copy(alpha = 0.18f))
                                .border(1.dp, BroadcastAmber.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Transition ${clip.transitionAfter}",
                                tint = BroadcastAmber,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Audio multi-track lane (Voiceover + Music + SFX waveforms)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackHeaderBadge(icon = Icons.Rounded.GraphicEq, tint = MusicCyan)
            Spacer(Modifier.width(8.dp))
            if (audioClips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TimelineSurface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap Import Audio to add music/voice",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                audioClips.forEachIndexed { idx, clip ->
                    val type = safeEnum(clip.trackType, TrackType.MUSIC)
                    val accent = when (type) {
                        TrackType.VOICE -> VoiceViolet
                        TrackType.SFX -> SfxAmber
                        else -> MusicCyan
                    }
                    val icon = when (type) {
                        TrackType.VOICE -> Icons.Rounded.Mic
                        TrackType.SFX -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.MusicNote
                    }
                    val isSelected = clip.id == selectedClipId
                    val barSeed = (clip.label.hashCode() and 0xFF) / 255f

                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .width(if (type == TrackType.MUSIC) 220.dp else 155.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = if (clip.muted) 0.08f else 0.16f))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ElectricCyan else accent.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectClip(clip) }
                            .testTag("audio_clip_$idx")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                            val barCount = 34
                            val step = size.width / barCount
                            val centerY = size.height / 2f
                            for (i in 0 until barCount) {
                                val amp = abs(sin((i * 0.65f) + barSeed * 12f)) * 0.72f + 0.15f
                                val halfH = (if (clip.muted) 0.08f else amp) * (size.height * 0.36f)
                                drawLine(
                                    color = accent.copy(alpha = if (clip.muted) 0.3f else 0.7f),
                                    start = Offset(i * step + step * 0.5f, centerY - halfH),
                                    end = Offset(i * step + step * 0.5f, centerY + halfH),
                                    strokeWidth = 2.5f
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (clip.muted) Icons.Rounded.VolumeOff else icon,
                                contentDescription = type.label,
                                tint = if (clip.muted) RecordingCoral else accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = clip.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackHeaderBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
