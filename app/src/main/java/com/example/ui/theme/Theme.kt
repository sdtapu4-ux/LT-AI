package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LtAiDarkColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = ObsidianVoid,
    primaryContainer = Color(0xFF0A2A42),
    onPrimaryContainer = CyanBright,
    secondary = ElectricViolet,
    onSecondary = TextPrimaryDark,
    secondaryContainer = Color(0xFF23174A),
    onSecondaryContainer = VioletGlow,
    tertiary = RoyalBlue,
    onTertiary = TextPrimaryDark,
    tertiaryContainer = Color(0xFF10254D),
    onTertiaryContainer = Color(0xFFBFDBFE),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = DeepSpaceNavy,
    onSurface = TextPrimaryDark,
    surfaceVariant = Color(0xFF15203B),
    onSurfaceVariant = TextSecondaryDark,
    outline = GlassBorderDark,
    outlineVariant = GlassSubtleBorder,
    error = CoralError,
    onError = TextPrimaryDark
)

private val LtAiLightColorScheme = lightColorScheme(
    primary = CyanDeepLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F4FF),
    onPrimaryContainer = Color(0xFF002633),
    secondary = VioletDeepLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = BlueDeepLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = FrostedCanvasLight,
    onBackground = TextPrimaryLight,
    surface = GlassSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFE3ECFA),
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = Color(0x1F0B1324),
    error = CoralError,
    onError = Color.White
)

val LtAiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class PerformanceMode { PERFORMANCE, BALANCED, ULTRA }

data class AnimationSettings(
    val enabled: Boolean = true,
    val intensity: Float = 0.85f,
    val motionSpeed: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val lightingIntensity: Float = 0.8f,
    val hapticsEnabled: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED
) {
    val effectiveMotionFactor: Float
        get() = when {
            !enabled || reducedMotion -> 0f
            performanceMode == PerformanceMode.PERFORMANCE -> 0.45f * intensity
            performanceMode == PerformanceMode.BALANCED -> 0.85f * intensity
            else -> 1.15f * intensity
        }

    val effectiveLightingFactor: Float
        get() = when {
            !enabled -> 0.25f
            performanceMode == PerformanceMode.PERFORMANCE -> 0.35f * lightingIntensity
            else -> lightingIntensity
        }
}

val LocalAnimationSettings = staticCompositionLocalOf { AnimationSettings() }

@Composable
fun LtAiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    textScale: Float = 1.0f,
    animationSettings: AnimationSettings = AnimationSettings(),
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) LtAiDarkColorScheme else LtAiLightColorScheme

    CompositionLocalProvider(LocalAnimationSettings provides animationSettings) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildLtAiTypography(textScale),
            shapes = LtAiShapes,
            content = content
        )
    }
}
