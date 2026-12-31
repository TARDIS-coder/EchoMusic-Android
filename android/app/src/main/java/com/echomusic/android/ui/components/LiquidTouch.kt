package com.echomusic.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import com.echomusic.android.data.AppStyle
import com.echomusic.android.ui.theme.LocalGlassStyle
import com.echomusic.android.ui.theme.LocalLiquidGlassTheme

/**
 * 全应用统一的液态玻璃点触反馈。
 *
 * - 仅 AppStyle.LIQUID 时接管点击反馈；磨砂玻璃保持原来的 focusRing + Material ripple；
 * - 按下时整体轻微「压扁」→ 松手回弹（0.975 → 1，spring），模拟软玻璃被手指按下去；
 * - 按压期间在表面叠一层主题色高光 + 中心柔光 + 顶部反光，颜色来自 [LocalLiquidGlassTheme]；
 * - 默认不触发触感，底栏 / 分段条等强交互组件可显式 `haptic = true`，避免列表滚动误触震动。
 */
@Composable
fun Modifier.liquidClickable(
    shape: Shape,
    enabled: Boolean = true,
    role: Role? = null,
    haptic: Boolean = false,
    pressScale: Float = 0.975f,
    onClick: () -> Unit,
): Modifier {
    if (LocalGlassStyle.current != AppStyle.LIQUID) {
        return this
            .focusRing(shape)
            .clickable(enabled = enabled, role = role, onClick = onClick)
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val theme = LocalLiquidGlassTheme.current
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f, visibilityThreshold = 0.001f),
        label = "liquid-press-scale",
    )

    LaunchedEffect(pressed) {
        if (pressed && enabled && haptic) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .focusRing(shape)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
        .drawWithContent {
            drawContent()
            if (pressed && enabled) {
                // 按压时升起一层主题色软光：顶部反光 + 中心柔光 + 很淡的整体提亮
                val glowAlpha = if (theme.dark) 0.15f else 0.18f
                drawRect(theme.highlight.copy(alpha = 0.04f))
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            theme.highlight.copy(alpha = glowAlpha),
                            theme.glow.copy(alpha = glowAlpha * 0.50f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.32f),
                        radius = maxOf(size.width, size.height) * 0.82f,
                    ),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(theme.highlight.copy(alpha = 0.07f), Color.Transparent),
                        endY = size.height * 0.46f,
                    ),
                )
            }
        }
}
