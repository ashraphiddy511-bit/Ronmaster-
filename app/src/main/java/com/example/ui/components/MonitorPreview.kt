package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AspectRatioOption
import com.example.data.FilterPreset
import com.example.data.ResolutionOption
import com.example.data.TransitionPreset
import com.example.data.coverDrawableFor
import com.example.data.safeEnum
import com.example.ui.formatTimecode
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.StudioEmerald
import kotlin.math.sin

fun buildGradingColorMatrix(
    filter: FilterPreset,
    intensity: Float,
    exposure: Float,
    contrast: Float,
    saturation: Float,
): ColorMatrix {
    val mix = intensity.coerceIn(0f, 1f)
    val effSat = ((1f + (filter.saturation - 1f) * mix) * (1f + saturation / 50f)).coerceIn(0f, 2.5f)
    val effContrast = ((1f + (filter.contrast - 1f) * mix) * (1f + contrast / 100f)).coerceIn(0.4f, 2.2f)
    val effBrightness = (filter.brightness * mix) + exposure * 1.1f
    val rGain = 1f + (filter.rGain - 1f) * mix
    val gGain = 1f + (filter.gGain - 1f) * mix
    val bGain = 1f + (filter.bGain - 1f) * mix

    val satMatrix = ColorMatrix().apply { setToSaturation(effSat) }
    val translate = effBrightness + (1f - effContrast) * 128f
    val toneValues = floatArrayOf(
        effContrast * rGain, 0f, 0f, 0f, translate,
        0f, effContrast * gGain, 0f, 0f, translate,
        0f, 0f, effContrast * bGain, 0f, translate,
        0f, 0f, 0f, 1f, 0f,
    )
    val toneMatrix = ColorMatrix(toneValues)
    satMatrix.timesAssign(toneMatrix)
    return satMatrix
}

@Composable
fun MonitorPreview(
    sourceKey: String,
    localUri: String,
    aspectRatio: AspectRatioOption,
    resolution: ResolutionOption,
    fps: Long,
    filter: FilterPreset,
    filterIntensity: Int,
    exposure: Int,
    contrast: Int,
    saturation: Int,
    transition: TransitionPreset,
    transitionDurationMs: Int,
    transitionTick: Int,
    playheadMs: Long,
    showGrid: Boolean,
    showWatermark: Boolean,
    modifier: Modifier = Modifier,
) {
    val transitionProgress = remember { Animatable(1f) }
    LaunchedEffect(transitionTick) {
        if (transitionTick > 0) {
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = transitionDurationMs.coerceIn(180, 1800),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val colorFilter = remember(filter, filterIntensity, exposure, contrast, saturation) {
        ColorFilter.colorMatrix(
            buildGradingColorMatrix(
                filter = filter,
                intensity = filterIntensity / 100f,
                exposure = exposure.toFloat(),
                contrast = contrast.toFloat(),
                saturation = saturation.toFloat(),
            )
        )
    }

    val fallbackRes = coverDrawableFor(sourceKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    val imageModel: Any = if (localUri.isNotBlank()) localUri else fallbackRes
    val p = transitionProgress.value
    val isTransitioning = p < 0.99f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp, max = 250.dp)
            .background(ObsidianCanvas),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .aspectRatio(aspectRatio.ratio.coerceIn(0.6f, 2.1f))
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .background(Color.Black)
        ) {
            AsyncImage(
                model = imageModel,
                contentDescription = "Live 4K video preview frame",
                placeholder = previewPainter,
                error = painterResource(fallbackRes),
                colorFilter = colorFilter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isTransitioning) {
                            when (transition) {
                                TransitionPreset.CUT -> Unit
                                TransitionPreset.CROSS_DISSOLVE -> alpha = 0.2f + 0.8f * p
                                TransitionPreset.WHIP_PAN -> {
                                    translationX = (1f - p) * size.width * 0.35f
                                    scaleX = 1f + (1f - p) * 0.12f
                                }
                                TransitionPreset.ZOOM_BLUR -> {
                                    val s = 1f + (1f - p) * 0.45f
                                    scaleX = s
                                    scaleY = s
                                    alpha = 0.35f + 0.65f * p
                                }
                                TransitionPreset.GLITCH_SYNC -> {
                                    translationX = sin(p * 30f) * (1f - p) * 28f
                                    scaleX = 1f + (1f - p) * 0.08f
                                }
                                TransitionPreset.LUMA_FADE -> alpha = p * p
                                TransitionPreset.FLASH_WHITE -> alpha = 0.4f + 0.6f * p
                            }
                        }
                    }
            )

            // Transition flash / vignette overlay
            if (isTransitioning && transition == TransitionPreset.FLASH_WHITE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = (1f - p) * 0.85f))
                )
            }
            if (isTransitioning && transition == TransitionPreset.GLITCH_SYNC) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ElectricCyan.copy(alpha = (1f - p) * 0.35f),
                                    Color.Transparent,
                                    BroadcastAmber.copy(alpha = (1f - p) * 0.28f),
                                )
                            )
                        )
                )
            }

            // Rule of thirds cinema guide
            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val guideColor = Color.White.copy(alpha = 0.18f)
                    drawLine(guideColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                    drawLine(guideColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                    drawLine(guideColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                    drawLine(guideColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                }
            }

            // Top telemetry strip
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianCanvas.copy(alpha = 0.78f),
                ) {
                    Text(
                        text = "${resolution.label} • ${fps}fps",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (resolution.requiresPro) BroadcastAmber else StudioEmerald,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (filter != FilterPreset.NONE) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianCanvas.copy(alpha = 0.78f),
                    ) {
                        Text(
                            text = filter.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Bottom timecode & Free watermark indicator
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianCanvas.copy(alpha = 0.82f),
                ) {
                    Text(
                        text = formatTimecode(playheadMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (showWatermark) {
                    Text(
                        text = "RONMASTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier
                            .background(ObsidianCanvas.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FilterThumbnailPreview(
    sourceKey: String,
    filter: FilterPreset,
    modifier: Modifier = Modifier,
) {
    val fallbackRes = coverDrawableFor(sourceKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    val colorFilter = remember(filter) {
        ColorFilter.colorMatrix(buildGradingColorMatrix(filter, 1f, 0f, 0f, 0f))
    }
    AsyncImage(
        model = fallbackRes,
        contentDescription = filter.label,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        colorFilter = colorFilter,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

fun safeTransition(raw: String?): TransitionPreset = safeEnum(raw, TransitionPreset.CROSS_DISSOLVE)
