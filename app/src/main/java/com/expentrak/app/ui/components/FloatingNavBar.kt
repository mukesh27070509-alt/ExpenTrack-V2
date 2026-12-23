package com.expentrak.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expentrak.app.ui.AppTab
import com.expentrak.app.ui.theme.LocalGlassPalette

/**
 * Floating iOS 27 Liquid Glass bottom navigation capsule with a spring-animated active lens.
 * Automatically scales smoothly across every phone width.
 */
@Composable
fun FloatingLiquidNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val tabs = remember {
        listOf(
            Triple(AppTab.HISTORY, "History", Icons.Rounded.History),
            Triple(AppTab.HOME, "Home", Icons.Rounded.AddCircle),
            Triple(AppTab.ANALYSIS, "Analysis", Icons.Rounded.PieChart)
        )
    }
    val selectedIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val capsuleShape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = capsuleShape,
                    ambientColor = if (glass.isDark) Color(0x88000000) else Color(0x281E293B),
                    spotColor = glass.accent.copy(alpha = 0.25f)
                )
                .clip(capsuleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glass.glassFillStrong.copy(alpha = if (glass.isDark) 0.42f else 0.88f),
                            glass.glassFill.copy(alpha = if (glass.isDark) 0.28f else 0.76f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glass.glassSpecularRim,
                            glass.glassBorder.copy(alpha = 0.3f),
                            glass.glassSpecularRim.copy(alpha = 0.5f)
                        )
                    ),
                    shape = capsuleShape
                )
                .padding(6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.62f,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                ),
                label = "navLensOffset"
            )

            // Sliding translucent liquid lens pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                glass.accent.copy(alpha = if (glass.isDark) 0.32f else 0.20f),
                                glass.accentSecondary.copy(alpha = if (glass.isDark) 0.18f else 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = glass.glassSpecularRim.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp)
                    )
            )

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                tabs.forEach { (tab, label, icon) ->
                    val isSelected = tab == selectedTab
                    NavBarItem(
                        label = label,
                        icon = icon,
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 0.96f,
        animationSpec = LiquidSpring.bouncy,
        label = "navItemScale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) glass.textPrimary else glass.textTertiary,
        animationSpec = tween(220),
        label = "navItemColor"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) glass.accent else contentColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
    }
}
