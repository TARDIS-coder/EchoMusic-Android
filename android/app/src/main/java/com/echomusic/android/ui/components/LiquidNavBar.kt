package com.echomusic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.launch

/**
 * 液态玻璃底部导航（1.21.0 起按 CurrentMusicX 的 iOS 液态玻璃底栏重制）。
 *
 * 外观：
 * - 64dp 圆形玻璃条，内部 4dp 留白；未选中项只有图标 + 文字（墨色），选中项图标与文字用主题色；
 * - 选中项是一枚 56dp 高的玻璃胶囊（4dp 横向内缩）：玻璃底（提饱和 → 模糊 → 镜片折射）+ 主题色薄 tint +
 *   按压时才出现的镜片折射 / 内阴影 / 高光；胶囊画在图标下层，图标与文字透过玻璃可见；
 * - 整条玻璃与胶囊共用同一块 backdrop（与其它页面玻璃卡片同源），磨砂 / 液态质感、深浅色、8 套主题色自适应。
 *
 * 交互（对齐 CurrentMusicX）：
 * - 点按任意 tab 选中，胶囊用带轻微过冲的 spring 滑过去；
 * - 按住任意位置（包括胶囊或其它 tab）横向拖动：胶囊跟手连续移动（可跨多个 tab），松手按最近 tab 吸附并选中；
 *   越过两端时整条底栏做 4dp 以内的橡皮筋位移，松手回弹；拖动速度会带一点拉伸 / 压扁的「液体」变形；
 * - 按压时整条玻璃横向拉伸 16dp、图标放大到 1.18 倍，并在胶囊处浮现一团柔光；
 * - 每跨过一个 tab 给一次触感反馈。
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
    val accent = MaterialTheme.colorScheme.primary
    val tabs = Tab.entries
    val count = tabs.size
    val index = tabs.indexOf(selected).coerceAtLeast(0)
    val maxIndex = (count - 1).toFloat()

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val barShape = CircleShape

    // 布局尺寸（px）：整条宽度 / 单个 tab 宽度（= (条宽 - 8dp) / tab 数）
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var tabWidthPx by remember { mutableFloatStateOf(0f) }

    // 指示胶囊位置（连续值，单位 = 第几个 tab）：拖动时直接跟手，松手 / 切换时由 animate 平滑趋近
    var value by remember { mutableFloatStateOf(index.toFloat()) }
    // 按压进度 0..1：控制拉伸、镜片折射、内阴影、高光、柔光
    val press = remember { Animatable(0f) }
    // 拖动速度（px/s）：松手后衰减，期间带一点横向拉伸 / 纵向压扁
    var velocity by remember { mutableFloatStateOf(0f) }
    // 越界拖动累计位移（px），用于整条底栏的橡皮筋位移
    var edge by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    // 松手后的吸附动画进行中：避免和外部切换的 LaunchedEffect 抢同一个 value
    var snapping by remember { mutableStateOf(false) }

    val currentIndex by rememberUpdatedState(index)
    val currentSelect by rememberUpdatedState(onSelect)

    // 外部切换 tab 时让胶囊滑过去（拖动 / 松手吸附期间不打断）
    LaunchedEffect(index) {
        if (dragging || snapping) return@LaunchedEffect
        if (abs(value - index) > 0.001f) {
            animate(
                initialValue = value,
                targetValue = index.toFloat(),
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 360f),
            ) { v, _ -> value = v }
        }
    }

    val edgePx = with(density) { 4.dp.toPx() }
    val rubberBandPx = with(density) { 4.dp.toPx() }
    val stretchPx = with(density) { 16.dp.toPx() }
    val tabEdgePx = with(density) { 8.dp.toPx() }

    /** 整条底栏的橡皮筋位移（px）：拖动越界时最多 4dp，松手回弹到 0。 */
    fun panelOffsetPx(): Float {
        if (barWidthPx <= 0f) return 0f
        val fraction = (edge / barWidthPx).coerceIn(-1f, 1f)
        return rubberBandPx * sign(fraction) * (1f - (1f - abs(fraction)).pow(2))
    }

    val ultra = EchoUltraGlass.isAvailable()
    val barSpec = echoUltraGlassSpec(strong = false, light = false, dark = dark)
    val barTint = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.20f)
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.22f else 0.10f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .onGloballyPositioned { coords ->
                val w = coords.size.width.toFloat()
                if (w > 0f) {
                    barWidthPx = w
                    tabWidthPx = ((w - tabEdgePx) / count).coerceAtLeast(1f)
                }
            }
            .graphicsLayer { translationX = panelOffsetPx() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    scope.launch { press.animateTo(1f, spring(dampingRatio = 0.92f, stiffness = 900f)) }
                    // 按下的位置对应哪个 tab（拖动时胶囊从这里开始跟手）
                    val downTab = (((down.position.x - edgePx) / tabWidthPx) - 0.5f)
                        .roundToInt()
                        .coerceIn(0, count - 1)
                    var totalDx = 0f
                    var lastX = down.position.x
                    var lastTime = down.uptimeMillis
                    var draggingNow = false
                    var hapticAt = value.roundToInt()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dx = change.position.x - lastX
                        lastX = change.position.x
                        val dt = (change.uptimeMillis - lastTime).coerceAtLeast(1L)
                        lastTime = change.uptimeMillis
                        if (!draggingNow) {
                            totalDx += dx
                            if (abs(totalDx) > viewConfiguration.touchSlop && tabWidthPx > 0f) {
                                draggingNow = true
                                dragging = true
                                snapping = false
                                // 从按下的 tab 开始跟手
                                value = downTab.toFloat()
                                velocity = 0f
                                edge = 0f
                                hapticAt = downTab
                                change.consume()
                            }
                        } else if (tabWidthPx > 0f) {
                            change.consume()
                            val raw = value + dx / tabWidthPx
                            val clamped = raw.coerceIn(0f, maxIndex)
                            value = clamped
                            // 速度做一点平滑，松手时用于拉伸变形
                            val instant = dx / dt * 1000f
                            velocity = velocity * 0.55f + instant * 0.45f
                            // 越界才累计橡皮筋位移，回到范围内清零
                            if (raw < 0f || raw > maxIndex) {
                                edge = (edge + dx).coerceIn(-barWidthPx, barWidthPx)
                            } else if (edge != 0f) {
                                edge = 0f
                            }
                            val nowIndex = clamped.roundToInt()
                            if (nowIndex != hapticAt) {
                                hapticAt = nowIndex
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                    if (draggingNow) {
                        val target = value.roundToInt().coerceIn(0, count - 1)
                        val from = value
                        val initialVelocity = velocity
                        val targetIndex = currentIndex
                        // 先切 tab（index 变化触发的 LaunchedEffect 会因 snapping=true 让位），
                        // 再由这里把胶囊从松手位置带速度吸附到目标
                        dragging = false
                        snapping = true
                        if (target != targetIndex) currentSelect(tabs[target])
                        scope.launch {
                            try {
                                animate(
                                    initialValue = from,
                                    targetValue = target.toFloat(),
                                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f),
                                    initialVelocity = initialVelocity,
                                ) { v, _ -> value = v }
                            } finally {
                                snapping = false
                            }
                        }
                        // 速度与越界位移各自衰减回 0
                        scope.launch {
                            animate(
                                initialValue = velocity,
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 1f, stiffness = 260f),
                            ) { v, _ -> velocity = v }
                        }
                        scope.launch {
                            animate(
                                initialValue = edge,
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
                            ) { v, _ -> edge = v }
                        }
                    } else {
                        dragging = false
                    }
                    scope.launch { press.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 320f)) }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val tabWidthDp = with(density) { tabWidthPx.toDp() }

        // 1) 玻璃条：按压时横向拉伸 16dp（以中心为轴），拖动越界时整条做橡皮筋位移
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f + (stretchPx / barWidthPx.coerceAtLeast(1f)) * press.value
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .shadow(elevation = 10.dp, shape = barShape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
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
        )

        // 2) 按压柔光：跟着胶囊中心走的一团柔和径向亮斑（对应用户按下时底栏内部的 light highlight）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = press.value
            if (p > 0.01f && tabWidthPx > 0f) {
                val cx = edgePx + (value + 0.5f) * tabWidthPx
                val cy = size.height / 2f
                val r = tabWidthPx * (0.62f + 0.3f * p)
                val spot = (if (dark) Color.White else Color.Black).copy(
                    alpha = (if (dark) 0.16f else 0.05f) * p,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(spot, spot.copy(alpha = spot.alpha * 0.35f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                )
            }
        }

        // 3) 选中胶囊：跟手移动；按住拉伸 / 拖动速度带出的液体变形；玻璃底 + 主题色薄 tint + 按压才出现的
        //    镜片折射、内阴影与高光（画在图标下层）
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (edgePx + value * tabWidthPx).roundToInt().coerceAtLeast(0),
                        0,
                    )
                }
                .size(width = tabWidthDp, height = 56.dp)
                .graphicsLayer {
                    val w = size.width.coerceAtLeast(1f)
                    val stretch = 1f + (with(density) { 14.dp.toPx() } / w) * press.value
                    val v = velocity / 10f
                    scaleX = stretch / (1f - (v * 0.75f).coerceIn(-0.2f, 0.2f))
                    scaleY = 1f - (v * 0.25f).coerceIn(-0.2f, 0.2f)
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { barShape },
                    effects = {
                        vibrancy()
                        blur(radius = 4.dp.toPx())
                        val p = press.value
                        if (p > 0.01f) {
                            lens(
                                refractionHeight = 10.dp.toPx() * p,
                                refractionAmount = 14.dp.toPx() * p,
                                depthEffect = true,
                                chromaticAberration = true,
                            )
                        }
                    },
                    highlight = { Highlight(alpha = press.value * (if (dark) 0.5f else 0.85f)) },
                    shadow = null,
                    innerShadow = {
                        val p = press.value
                        InnerShadow(
                            radius = 8.dp * p,
                            color = Color.Black.copy(alpha = 0.15f),
                            alpha = p,
                        )
                    },
                    onDrawSurface = {
                        val p = press.value
                        // 玻璃底（浅色更白一点，深色用薄白）
                        drawRect(if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.50f))
                        // 主题色薄 tint：未按压 14%，按压时加浓到 22%
                        drawRect(accent.copy(alpha = 0.14f + 0.08f * p))
                        // 按压时内部压暗一点点，衬托高光
                        drawRect(Color.Black.copy(alpha = 0.03f * p))
                    },
                ),
        )

        // 4) tab 内容：图标 + 文字（选中主题色 / 未选中墨色）；按压时整体放大到 1.18 倍
        Row(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, t ->
                val isSelected = i == index
                NavTab(
                    tab = t,
                    selected = isSelected,
                    accent = accent,
                    inkSecondary = g.inkSecondary,
                    press = { press.value },
                    onClick = { onSelect(t) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.NavTab(
    tab: Tab,
    selected: Boolean,
    accent: Color,
    inkSecondary: Color,
    press: () -> Float,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) accent else inkSecondary,
        animationSpec = tween(220),
        label = "nav-tint",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .then(
                Modifier.graphicsLayer {
                    val s = 1f + 0.18f * press()
                    scaleX = s
                    scaleY = s
                },
            )
            .focusRing(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = tab.label,
            style = TextStyle(
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
            ),
            maxLines = 1,
        )
    }
}
