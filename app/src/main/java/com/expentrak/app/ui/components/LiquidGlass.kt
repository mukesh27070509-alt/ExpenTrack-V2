package com.expentrak.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expentrak.app.ui.theme.BurnishedGold
import com.expentrak.app.ui.theme.ChampagneGold
import com.expentrak.app.ui.theme.LocalLuxuryPalette
import com.expentrak.app.ui.theme.MidnightInk
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Refined spring physics for smooth, weighted luxury motion.
 */
object LuxurySpring {
    val weighted = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow
    )
    val snappy = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMedium
    )
    val gentle = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessLow
    )
}

/**
 * Optimized distorted ambient blur backdrop.
 * Uses rotated, slowly morphing elliptical color lobes rendered on a single Canvas.
 * On Android 12+ (API 31+), applies hardware-accelerated RenderEffect blur strictly to the
 * background mesh layer (never blurring foreground text or cards) for a silky distorted glow.
 */
@Composable
fun AmbientBlurBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLuxuryPalette.current
    val transition = rememberInfiniteTransition(label = "distortedBlur")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blurPhase"
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .fillMaxSize()
            .blur(radius = 52.dp)
    } else {
        Modifier.fillMaxSize()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Canvas(modifier = blurModifier) {
            val w = size.width
            val h = size.height
            val alpha = if (palette.isDark) 0.22f else 0.16f

            // Lobe 1: Distorted rotating champagne gold haze (top-left)
            val c1 = Offset(
                x = w * (0.20f + 0.10f * cos(phase)),
                y = h * (0.14f + 0.06f * sin(phase * 1.1f))
            )
            withTransform({
                rotate(degrees = 24f + 16f * sin(phase), pivot = c1)
                scale(scaleX = 1.35f + 0.15f * cos(phase), scaleY = 0.80f + 0.12f * sin(phase), pivot = c1)
            }) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.blurBlobPrimary.copy(alpha = alpha), Color.Transparent),
                        center = c1,
                        radius = w * 0.56f
                    ),
                    topLeft = Offset(c1.x - w * 0.56f, c1.y - w * 0.56f),
                    size = Size(w * 1.12f, w * 1.12f)
                )
            }

            // Lobe 2: Distorted velvet plum haze (center-right)
            val c2 = Offset(
                x = w * (0.86f + 0.09f * sin(phase * 0.9f)),
                y = h * (0.44f + 0.08f * cos(phase))
            )
            withTransform({
                rotate(degrees = -32f + 18f * cos(phase * 0.8f), pivot = c2)
                scale(scaleX = 0.88f + 0.14f * sin(phase), scaleY = 1.32f + 0.12f * cos(phase), pivot = c2)
            }) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.blurBlobSecondary.copy(alpha = alpha * 0.88f), Color.Transparent),
                        center = c2,
                        radius = w * 0.54f
                    ),
                    topLeft = Offset(c2.x - w * 0.54f, c2.y - w * 0.54f),
                    size = Size(w * 1.08f, w * 1.08f)
                )
            }

            // Lobe 3: Subtle deep emerald haze (bottom-left)
            val c3 = Offset(
                x = w * (0.28f + 0.12f * sin(phase + 1.6f)),
                y = h * (0.86f + 0.05f * cos(phase + 0.8f))
            )
            withTransform({
                rotate(degrees = 14f + 20f * sin(phase + 0.7f), pivot = c3)
                scale(scaleX = 1.28f, scaleY = 0.78f, pivot = c3)
            }) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.blurBlobTertiary.copy(alpha = alpha * 0.75f), Color.Transparent),
                        center = c3,
                        radius = w * 0.50f
                    ),
                    topLeft = Offset(c3.x - w * 0.50f, c3.y - w * 0.50f),
                    size = Size(w * 1.00f, w * 1.00f)
                )
            }
        }
        content()
    }
}

/**
 * Tactile weighted press animation modifier for buttons, cards, and chips.
 */
fun Modifier.luxuryBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val hapticFeedback = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = LuxurySpring.weighted,
        label = "luxuryBounce"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (haptic) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

/**
 * Matte opaque luxury card container — NO glass effect, NO translucent white rim.
 * Uses deep obsidian / crisp porcelain surfaces with fine satin hairline borders.
 */
@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    accentTint: Color? = null,
    elevation: Dp = 6.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLuxuryPalette.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val baseSurface = if (elevated) palette.surfaceElevated else palette.surface
    val borderColor = if (accentTint != null) {
        accentTint.copy(alpha = if (palette.isDark) 0.42f else 0.36f)
    } else {
        palette.border
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (palette.isDark) Color(0x80000000) else Color(0x181B1917),
                spotColor = if (palette.isDark) Color(0x80000000) else Color(0x141B1917)
            )
            .clip(shape)
            .background(
                if (accentTint != null) {
                    Brush.linearGradient(
                        colors = listOf(
                            baseSurface,
                            baseSurface.copy(alpha = 0.99f)
                        ),
                        start = Offset.Zero,
                        end = Offset(600f, 600f)
                    )
                } else {
                    Brush.linearGradient(listOf(baseSurface, baseSurface))
                }
            )
            .then(
                if (accentTint != null) {
                    Modifier.background(
                        accentTint.copy(alpha = if (palette.isDark) 0.06f else 0.045f)
                    )
                } else {
                    Modifier
                }
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Primary matte satin-gradient luxury button.
 */
@Composable
fun LuxuryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColors: List<Color> = listOf(ChampagneGold, BurnishedGold),
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalLuxuryPalette.current
    val shape = RoundedCornerShape(16.dp)
    val glowColor = containerColors.firstOrNull() ?: ChampagneGold

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .luxuryBounceClick(enabled = enabled, pressedScale = 0.96f, onClick = onClick)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.25f),
                spotColor = glowColor.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                brush = if (enabled) {
                    Brush.horizontalGradient(containerColors)
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            palette.surfaceElevated,
                            palette.surfaceElevated
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (enabled) {
                    Color.White.copy(alpha = 0.16f)
                } else {
                    palette.border
                },
                shape = shape
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Refined matte pill chip with animated border and subtle accent fill.
 */
@Composable
fun LuxuryChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalLuxuryPalette.current
    val activeColor = accentColor ?: palette.accent
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = if (palette.isDark) 0.20f else 0.14f)
        } else {
            palette.surfaceElevated
        },
        animationSpec = tween(200),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = 0.85f)
        } else {
            palette.border
        },
        animationSpec = tween(200),
        label = "chipBorder"
    )

    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .luxuryBounceClick(pressedScale = 0.95f, onClick = onClick)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.2.dp else 1.dp, color = borderColor, shape = shape)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Utility color helper for dark text on champagne gold buttons.
 */
val LuxuryOnGold: Color = MidnightInk
