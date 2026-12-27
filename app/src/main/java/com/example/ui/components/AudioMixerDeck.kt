package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.EqPreset
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.RecordingCoral
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.TimelineSurface
import com.example.ui.theme.VoiceViolet
import kotlin.math.sin

@Composable
fun AudioMixerDeck(
    masterVolume: Int,
    voiceGainDb: Int,
    musicVolume: Int,
    noiseReduction: Int,
    eqPreset: EqPreset,
    isPlaying: Boolean,
    onMasterVolumeChange: (Int) -> Unit,
    onVoiceGainChange: (Int) -> Unit,
    onMusicVolumeChange: (Int) -> Unit,
    onNoiseReductionChange: (Int) -> Unit,
    onEqPresetSelected: (EqPreset) -> Unit,
    onCommitChanges: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "vu")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vuPhase"
    )
    val gainFactor = (masterVolume / 100f).coerceIn(0f, 1.5f)
    val activeAmp = if (isPlaying) 1f else 0.35f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live EQ Curve + Stereo VU Meter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TimelineSurface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // EQ curve
            Column(modifier = Modifier.weight(1.3f)) {
                Text(
                    text = "EQ • ${eqPreset.label.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(4.dp))
                Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                    val bands = eqPreset.bands
                    val step = size.width / (bands.size - 1)
                    // Midline
                    drawLine(
                        color = ColorWhiteSubtle,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1f
                    )
                    val path = Path()
                    bands.forEachIndexed { idx, value ->
                        val x = idx * step
                        val y = size.height * (1f - value.coerceIn(0.08f, 0.92f))
                        if (idx == 0) path.moveTo(x, y) else {
                            val prevX = (idx - 1) * step
                            val prevY = size.height * (1f - bands[idx - 1].coerceIn(0.08f, 0.92f))
                            path.cubicTo((prevX + x) / 2f, prevY, (prevX + x) / 2f, y, x, y)
                        }
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(VoiceViolet, ElectricCyan, StudioEmerald)),
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }
            }

            // Stereo VU Meter
            Column(modifier = Modifier.weight(1f)) {
                val peakDb = (((masterVolume / 150f) * 0.85f + (voiceGainDb + 24) / 36f * 0.15f) * 18 - 16).toInt()
                Text(
                    text = "OUT ${if (peakDb >= 0) "+$peakDb" else "$peakDb"} dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (peakDb > 0) BroadcastAmber else StudioEmerald
                )
                Spacer(Modifier.height(6.dp))
                Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                    val bars = 18
                    val gap = 3f
                    val barW = (size.width - gap * (bars - 1)) / bars
                    val levelL = (gainFactor * 0.65f + 0.15f * sin(phase) * activeAmp).coerceIn(0.05f, 1f)
                    val levelR = (gainFactor * 0.62f + 0.18f * sin(phase + 1.1f) * activeAmp).coerceIn(0.05f, 1f)
                    val litL = (bars * levelL).toInt()
                    val litR = (bars * levelR).toInt()
                    val rowH = (size.height - 6f) / 2f
                    for (i in 0 until bars) {
                        val color = when {
                            i >= bars - 2 -> RecordingCoral
                            i >= bars - 5 -> BroadcastAmber
                            else -> StudioEmerald
                        }
                        val x = i * (barW + gap)
                        drawRoundRect(
                            color = if (i < litL) color else color.copy(alpha = 0.15f),
                            topLeft = Offset(x, 0f),
                            size = Size(barW, rowH),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRoundRect(
                            color = if (i < litR) color else color.copy(alpha = 0.15f),
                            topLeft = Offset(x, rowH + 6f),
                            size = Size(barW, rowH),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }
        }

        // EQ Preset chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EqPreset.entries.forEach { preset ->
                val selected = preset == eqPreset
                FilterChip(
                    selected = selected,
                    onClick = { onEqPresetSelected(preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = ElectricCyan,
                    )
                )
            }
        }

        // Audio mixer faders
        StudioSliderRow(
            label = "Master Volume",
            valueText = "$masterVolume%",
            value = masterVolume.toFloat(),
            range = 0f..150f,
            accent = ElectricCyan,
            onValueChange = { onMasterVolumeChange(it.toInt()) },
            onFinished = onCommitChanges,
        )
        StudioSliderRow(
            label = "Voice Gain",
            valueText = "${if (voiceGainDb > 0) "+$voiceGainDb" else "$voiceGainDb"} dB",
            value = voiceGainDb.toFloat(),
            range = -24f..12f,
            accent = VoiceViolet,
            onValueChange = { onVoiceGainChange(it.toInt()) },
            onFinished = onCommitChanges,
        )
        StudioSliderRow(
            label = "Music Bed",
            valueText = "$musicVolume%",
            value = musicVolume.toFloat(),
            range = 0f..100f,
            accent = StudioEmerald,
            onValueChange = { onMusicVolumeChange(it.toInt()) },
            onFinished = onCommitChanges,
        )
        StudioSliderRow(
            label = "Noise Reduction",
            valueText = "$noiseReduction%",
            value = noiseReduction.toFloat(),
            range = 0f..100f,
            accent = BroadcastAmber,
            onValueChange = { onNoiseReductionChange(it.toInt()) },
            onFinished = onCommitChanges,
        )
    }
}

private val ColorWhiteSubtle = androidx.compose.ui.graphics.Color(0x28FFFFFF)

@Composable
fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: androidx.compose.ui.graphics.Color,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.height(30.dp)
        )
    }
}
