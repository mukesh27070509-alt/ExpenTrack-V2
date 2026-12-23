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
data class GlassPalette(
    val isDark: Boolean,
    val background: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val glassSpecularRim: Color,
    val glassInnerShadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    background = ObsidianBg,
    glassFill = Color(0x1EFFFFFF),
    glassFillStrong = Color(0x2EFFFFFF),
    glassBorder = Color(0x3DFFFFFF),
    glassSpecularRim = Color(0x75FFFFFF),
    glassInnerShadow = Color(0x40000000),
    textPrimary = ObsidianTextPrimary,
    textSecondary = ObsidianTextSecondary,
    textTertiary = ObsidianTextTertiary,
    accent = LiquidCyan,
    accentSecondary = LiquidViolet,
    positive = LiquidEmerald,
    warning = LiquidAmber,
    danger = LiquidRose
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    background = PearlBg,
    glassFill = Color(0x9EFFFFFF),
    glassFillStrong = Color(0xCEFFFFFF),
    glassBorder = Color(0xE6FFFFFF),
    glassSpecularRim = Color(0xFFFFFFFF),
    glassInnerShadow = Color(0x1A0F172A),
    textPrimary = PearlTextPrimary,
    textSecondary = PearlTextSecondary,
    textTertiary = PearlTextTertiary,
    accent = LiquidIndigo,
    accentSecondary = LiquidCyan,
    positive = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48)
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = LiquidCyan,
    onPrimary = Color(0xFF041421),
    secondary = LiquidViolet,
    onSecondary = Color.White,
    tertiary = LiquidEmerald,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    error = LiquidRose
)

private val LightColorScheme = lightColorScheme(
    primary = LiquidIndigo,
    onPrimary = Color.White,
    secondary = LiquidCyan,
    onSecondary = Color(0xFF041421),
    tertiary = Color(0xFF059669),
    background = PearlBg,
    onBackground = PearlTextPrimary,
    surface = PearlSurface,
    onSurface = PearlTextPrimary,
    error = Color(0xFFE11D48)
)

@Composable
fun ExpentrakTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette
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

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExpentrakTypography,
            content = content
        )
    }
}
