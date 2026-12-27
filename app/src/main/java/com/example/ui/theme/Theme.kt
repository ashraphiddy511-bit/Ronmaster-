package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorMixSurface = PanelElevated.copy(alpha = 0.96f)
private val ColorMixOutline = HairlineBorder.copy(alpha = 0.65f)

private val RonMasterColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = BroadcastAmber,
    onSecondary = ObsidianCanvas,
    secondaryContainer = BroadcastAmberContainer,
    onSecondaryContainer = BroadcastAmber,
    tertiary = StudioEmerald,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = StudioEmeraldContainer,
    onTertiaryContainer = StudioEmerald,
    error = RecordingCoral,
    onError = ObsidianCanvas,
    errorContainer = RecordingCoralContainer,
    onErrorContainer = RecordingCoral,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = StudioDeck,
    onSurface = TextPrimary,
    surfaceVariant = TimelineSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = StudioDeck,
    surfaceContainer = TimelineSurface,
    surfaceContainerHigh = PanelElevated,
    surfaceContainerHighest = ColorMixSurface,
    outline = HairlineBorder,
    outlineVariant = ColorMixOutline,
)

val RonMasterShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun RonMasterTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = RonMasterColorScheme,
        typography = RonMasterTypography,
        shapes = RonMasterShapes,
        content = content
    )
}
