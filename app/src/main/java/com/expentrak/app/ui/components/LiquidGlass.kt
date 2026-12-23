package com.expentrak.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expentrak.app.ui.theme.LiquidCyan
import com.expentrak.app.ui.theme.LiquidEmerald
import com.expentrak.app.ui.theme.LiquidIndigo
import com.expentrak.app.ui.theme.LiquidViolet
import com.expentrak.app.ui.theme.LocalGlassPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared spring physics tuned for an iOS 27 Liquid Glass bouncy feel.
 */
object LiquidSpring {
    val bouncy = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val snappy = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMedium
    )
    val gentle = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessLow
    )
}

/**
 * Ambient liquid aurora background so translucent glass surfaces visibly refract soft light.
 * Optimized using a single lightweight Canvas with zero heavy bitmaps or allocations per frame.
 */
@Composable
fun AmbientAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val alphaScale = if (glass.isDark) 0.28f else 0.20f

            // Orb 1: Cyan / Teal top-left drift
            val c1 = Offset(
                x = w * (0.22f + 0.14f * cos(phase)),
                y = h * (0.16f + 0.08f * sin(phase * 0.9f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LiquidCyan.copy(alpha = alphaScale), Color.Transparent),
                    center = c1,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = c1
            )

            // Orb 2: Violet / Indigo center-right drift
            val c2 = Offset(
                x = w * (0.82f + 0.12f * sin(phase)),
                y = h * (0.42f + 0.10f * cos(phase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LiquidViolet.copy(alpha = alphaScale * 0.95f), Color.Transparent),
                    center = c2,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = c2
            )

            // Orb 3: Emerald bottom-left glow
            val c3 = Offset(
                x = w * (0.28f + 0.16f * sin(phase + 1.4f)),
                y = h * (0.86f + 0.07f * cos(phase + 0.6f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (glass.isDark) LiquidEmerald else LiquidIndigo).copy(alpha = alphaScale * 0.75f),
                        Color.Transparent
                    ),
                    center = c3,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = c3
            )
        }
        content()
    }
}

/**
 * Bouncy spring press modifier giving every interactive control tactile physical feedback.
 */
fun Modifier.liquidBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val hapticFeedback = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = LiquidSpring.bouncy,
        label = "bounceScale"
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
 * Multi-layer iOS 27 Liquid Glass container:
 * - Translucent frosted gradient fill
 * - Diagonal specular rim highlight
 * - Subtle refractive inner sheen
 * - Lightweight ambient elevation
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    strong: Boolean = false,
    accentTint: Color? = null,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (strong) glass.glassFillStrong else glass.glassFill
    val tintColor = accentTint?.copy(alpha = if (glass.isDark) 0.14f else 0.10f) ?: Color.Transparent

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (glass.isDark) Color(0x66000000) else Color(0x1F1E293B),
                spotColor = (accentTint ?: glass.accent).copy(alpha = if (glass.isDark) 0.22f else 0.14f)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        baseFill.copy(alpha = (baseFill.alpha + 0.08f).coerceAtMost(1f)),
                        baseFill,
                        tintColor.copy(alpha = (tintColor.alpha + 0.04f).coerceAtMost(0.35f))
                    ),
                    start = Offset.Zero,
                    end = Offset(800f, 800f)
                )
            )
            .drawWithContent {
                drawContent()
                // Top-left specular light refraction edge
                val strokeWidth = 1.2.dp.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glass.glassSpecularRim,
                            glass.glassBorder.copy(alpha = 0.28f),
                            glass.glassSpecularRim.copy(alpha = 0.18f),
                            glass.glassBorder.copy(alpha = 0.45f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                    style = Stroke(width = strokeWidth)
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Floating Liquid Glass primary action button with glowing gradient and bouncy spring feedback.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColors: List<Color> = listOf(LiquidCyan, LiquidIndigo),
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 15.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    val glowColor = containerColors.firstOrNull() ?: LiquidCyan

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .liquidBounceClick(enabled = enabled, pressedScale = 0.93f, onClick = onClick)
            .shadow(
                elevation = if (enabled) 16.dp else 4.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.45f),
                spotColor = glowColor.copy(alpha = 0.60f)
            )
            .clip(shape)
            .background(
                brush = if (enabled) {
                    Brush.horizontalGradient(containerColors)
                } else {
                    Brush.horizontalGradient(listOf(Color(0x40FFFFFF), Color(0x28FFFFFF)))
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.18f)
                    )
                ),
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
 * Selectable translucent Liquid Glass pill chip with animated border/tint and spring bounce.
 */
@Composable
fun LiquidGlassChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val activeColor = accentColor ?: glass.accent
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = if (glass.isDark) 0.28f else 0.18f)
        } else {
            glass.glassFill
        },
        animationSpec = tween(220),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = 0.85f)
        } else {
            glass.glassBorder.copy(alpha = 0.55f)
        },
        animationSpec = tween(220),
        label = "chipBorder"
    )

    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .liquidBounceClick(pressedScale = 0.92f, onClick = onClick)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.4.dp else 1.dp, color = borderColor, shape = shape)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
