package com.expentrak.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class LuxuryPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val blurBlobPrimary: Color,
    val blurBlobSecondary: Color,
    val blurBlobTertiary: Color
)

private val DarkLuxuryPalette = LuxuryPalette(
    isDark = true,
    background = ObsidianCanvas,
    surface = ObsidianSurface,
    surfaceElevated = ObsidianSurfaceElevated,
    border = ObsidianBorder,
    borderAccent = ObsidianBorderGold,
    textPrimary = ObsidianTextPrimary,
    textSecondary = ObsidianTextSecondary,
    textTertiary = ObsidianTextTertiary,
    accent = ChampagneGold,
    accentSecondary = VelvetPlum,
    onAccent = MidnightInk,
    positive = RoyalEmerald,
    warning = WarmAmber,
    danger = CrimsonRose,
    blurBlobPrimary = Color(0xFFC89B4F),
    blurBlobSecondary = Color(0xFF6B4E9B),
    blurBlobTertiary = Color(0xFF1F7A61)
)

private val LightLuxuryPalette = LuxuryPalette(
    isDark = false,
    background = AlabasterCanvas,
    surface = AlabasterSurface,
    surfaceElevated = AlabasterSurfaceElevated,
    border = AlabasterBorder,
    borderAccent = AlabasterBorderGold,
    textPrimary = AlabasterTextPrimary,
    textSecondary = AlabasterTextSecondary,
    textTertiary = AlabasterTextTertiary,
    accent = BurnishedGold,
    accentSecondary = DeepBronze,
    onAccent = Color.White,
    positive = DeepEmerald,
    warning = Color(0xFFB57618),
    danger = Color(0xFFB53B52),
    blurBlobPrimary = Color(0xFFDAB675),
    blurBlobSecondary = Color(0xFFB8A2D4),
    blurBlobTertiary = Color(0xFF8CC4B0)
)

val LocalLuxuryPalette = staticCompositionLocalOf { DarkLuxuryPalette }

private val DarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = MidnightInk,
    secondary = VelvetPlum,
    onSecondary = Color.White,
    tertiary = RoyalEmerald,
    background = ObsidianCanvas,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianBorder,
    error = CrimsonRose
)

private val LightColorScheme = lightColorScheme(
    primary = BurnishedGold,
    onPrimary = Color.White,
    secondary = DeepBronze,
    onSecondary = Color.White,
    tertiary = DeepEmerald,
    background = AlabasterCanvas,
    onBackground = AlabasterTextPrimary,
    surface = AlabasterSurface,
    onSurface = AlabasterTextPrimary,
    surfaceVariant = AlabasterSurfaceElevated,
    onSurfaceVariant = AlabasterTextSecondary,
    outline = AlabasterBorder,
    error = Color(0xFFB53B52)
)

@Composable
fun ExpentrakTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkLuxuryPalette else LightLuxuryPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalLuxuryPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExpentrakTypography,
            content = content
        )
    }
}
