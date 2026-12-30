package com.echomusic.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.ui.Tab
import com.echomusic.android.ui.theme.EchoUltraGlass
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.applyEchoUltraGlass
import com.echomusic.android.ui.theme.echoUltraGlassSpec
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures

/**
 * 液态玻璃底部导航（参考 Kyant0/AndroidLiquidGlass 的 LiquidBottomTabs 思路）：
 * - 整条是液态玻璃：`drawBackdrop` 对 AppRoot 录制的背景层做 提饱和 → 模糊 →（1.17.0 起优先）超光学
 *   着色器：圆角 SDF 折射 + 边角色散 + 自适应 tint + 轮廓高光 + 描边细线（Android 13 以下或着色器不可用时
 *   退回 提饱和 → 模糊 → 镜片折射 + Highlight + 薄白 tint）；
 * - 选中项是一枚滑动的玻璃胶囊（spring 动画），胶囊另外做一次小半径折射 + 边角色散 + 内阴影 + 高光，
 *   形成「液态」的凸起高亮；图标与文字画在胶囊之上；
 * - 支持在整条上横向拖动：胶囊跟手走，松手回弹吸附到最近的 tab 并选中（点按仍然可用）。
 * 由 [com.echomusic.android.ui.AppRoot] 根据 `Session.navBarStyle` 决定是否使用（另一种是原版 GlassNavBar）。
 */
@Composable
fun LiquidNavBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val g = LocalGlassColors.current
    val dark = g.ink.luminance() > 0.5f
    val tabs = Tab.entries
    val count = tabs.size
    val index = tabs.indexOf(selected).coerceAtLeast(0)
    val barShape = RoundedCornerShape(26.dp)
    val pillShape = RoundedCornerShape(50)

    // 选中胶囊的滑动位置：带一点过冲的 spring，切换时有「液体晃动」感
    val anim = remember { Animatable(index.toFloat()) }
    // 手指横向拖动时胶囊位置的临时值（单位 = 第几个 tab，可为小数）；为 null 表示没在拖
    var dragIndex by remember { mutableStateOf<Float?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(index) {
        if (dragIndex == null) {
            anim.animateTo(index.toFloat(), spring(dampingRatio = 0.7f, stiffness = 380f))
        }
    }

    // 超光学着色器（Android 13+ 且编译通过）可用时整条底栏与选中胶囊都改由着色器一次完成 tint / 描边 /
    // 轮廓高光；否则保留原来的 drawBackdrop 配方（Highlight + barTint）。
    val ultra = EchoUltraGlass.isAvailable()
    val barSpec = echoUltraGlassSpec(strong = false, light = false, dark = dark)
    val pillSpec = echoUltraGlassSpec(strong = true, light = false, dark = dark)

    val barTint = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.20f)
    val pillTint = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.38f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(elevation = 14.dp, shape = barShape, clip = false, ambientColor = g.shadow, spotColor = g.shadow)
            .clip(barShape)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { barShape },
                effects = {
                    if (ultra) {
                        padding = maxOf(padding, barSpec.frostSigmaDp.dp.toPx() * 2f)
                        colorControls(saturation = barSpec.saturation)
                        blur(radius = barSpec.frostSigmaDp.dp.toPx())
                        try {
                            applyEchoUltraGlass(barShape, barSpec)
                        } catch (t: Throwable) {
                            lens(refractionHeight = 14.dp.toPx(), refractionAmount = 24.dp.toPx(), depthEffect = true)
                        }
                    } else {
                        vibrancy()
                        blur(radius = 10.dp.toPx())
                        lens(refractionHeight = 18.dp.toPx(), refractionAmount = 22.dp.toPx())
                    }
                },
                highlight = if (ultra) null else ({ Highlight(alpha = if (dark) 0.45f else 0.85f) }),
                shadow = null,
                onDrawSurface = if (ultra) null else ({ drawRect(barTint) }),
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        val itemWidth = (maxWidth - 8.dp) / count
        val itemWidthPx = with(LocalDensity.current) { itemWidth.toPx() }
        val edgePx = with(LocalDensity.current) { 4.dp.toPx() }
        val maxIndex = (count - 1).toFloat()

        // 选中胶囊：在图标层下面先画，位置跟着选中项滑动（拖动时跟着手指）
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(((dragIndex ?: anim.value) * itemWidthPx + edgePx).roundToInt(), 0) }
                .size(width = itemWidth, height = 56.dp)
                .clip(pillShape)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { pillShape },
                    effects = {
                        if (ultra) {
                            padding = maxOf(padding, pillSpec.frostSigmaDp.dp.toPx() * 2f)
                            colorControls(saturation = pillSpec.saturation)
                            blur(radius = pillSpec.frostSigmaDp.dp.toPx())
                            try {
                                applyEchoUltraGlass(pillShape, pillSpec)
                            } catch (t: Throwable) {
                                lens(
                                    refractionHeight = 14.dp.toPx(),
                                    refractionAmount = 26.dp.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        } else {
                            lens(
                                refractionHeight = 12.dp.toPx(),
                                refractionAmount = 18.dp.toPx(),
                                chromaticAberration = true,
                            )
                        }
                    },
                    highlight = if (ultra) null else ({ Highlight(alpha = if (dark) 0.5f else 0.9f) }),
                    shadow = {
                        Shadow(
                            radius = 12.dp,
                            color = Color.Black.copy(alpha = if (dark) 0.35f else 0.16f),
                        )
                    },
                    innerShadow = { InnerShadow(radius = 8.dp, alpha = 0.45f) },
                    onDrawSurface = if (ultra) null else ({ drawRect(pillTint) }),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(itemWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            // 按下位置决定胶囊从哪儿开始跟手（点在哪个 tab 上胶囊就落到哪儿）
                            dragIndex = ((offset.x - edgePx) / itemWidthPx).coerceIn(0f, maxIndex)
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            val cur = dragIndex ?: anim.value
                            dragIndex = (cur + amount / itemWidthPx).coerceIn(0f, maxIndex)
                        },
                        onDragEnd = {
                            val from = dragIndex
                            if (from != null) {
                                val target = from.roundToInt().coerceIn(0, count - 1)
                                dragIndex = null
                                scope.launch {
                                    // 让胶囊从松手位置继续弹到目标 tab，而不是跳回旧位置
                                    anim.snapTo(from)
                                    if (target == index) {
                                        anim.animateTo(target.toFloat(), spring(dampingRatio = 0.7f, stiffness = 380f))
                                    } else {
                                        onSelect(tabs[target])
                                    }
                                }
                            }
                        },
                        onDragCancel = { dragIndex = null },
                    )
                }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEachIndexed { i, t ->
                val isSelected = i == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .focusRing(pillShape)
                        .clickable { onSelect(t) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = t.icon,
                        contentDescription = t.label,
                        tint = if (isSelected) g.ink else g.inkSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = t.label,
                        style = TextStyle(
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) g.ink else g.inkSecondary,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
