package com.echomusic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.ui.Tab
import com.echomusic.android.ui.theme.EchoUltraGlass
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalLiquidGlassTheme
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 液态玻璃底部导航（1.21.0 按 CurrentMusicX 的 iOS 液态玻璃底栏重制；2.0.1 按它的
 * `DampedDragAnimation` / `FloatingBottomBar` 逐项修好拖拽形变与松手定位）。
 *
 * 外观：
 * - 64dp 圆形玻璃条（4dp 内边距）；未选中项只有图标 + 文字（墨色），选中项图标与文字用主题色；
 * - 选中项是一枚 56dp 高的玻璃胶囊（4dp 横向内缩）：玻璃底 + 主题色薄 tint + 按压时才出现的镜片折射 /
 *   内阴影 / 高光，画在图标下层；整条玻璃与胶囊共用 AppRoot 的 backdrop（与其它页面玻璃卡片同源）。
 *
 * 交互（对齐 CurrentMusicX）：
 * - 点按任意 tab 选中，胶囊用 spring(1f, 1000f) 临界阻尼滑过去（不过冲，落点精确对齐图标）；
 * - 按住选中胶囊拖动：`value` 以 spring(1f, 1000f) 跟随目标值（目标值按增量累加，慢慢跟手而不是瞬移），
 *   速度来自 VelocityTracker（tab/s）经 spring(0.5f, 300f) 平滑 → 面板做 ±20% 的液体拉伸 / 压扁；
 *   按压时胶囊放大到 78/56（CMX 的 pressedScale）、整条底栏横向拉伸 16dp、图标放大到 1.2 倍；
 *   松手先切到最近的 tab，再把 value 吸附到整数位，等 `value` 进入目标 2.5% 范围内后才收回按压形变；
 * - 在底栏其它区域横向滑动 ≥ 40dp 等价于 CMX 的 rootNavigationSwipe：切到相邻 tab；
 * - 拖动时累计位移换算成整条底栏 ≤4dp 的 EaseOut 橡皮筋位移，松手 spring(1f, 300f) 回 0；
 * - 每跨过一个 tab 一次触感反馈；按压时在胶囊处叠一层 Plus 混合的柔光（对应 InteractiveHighlight）。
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
    val liquidTheme = LocalLiquidGlassTheme.current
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

    // CMX 的 DampedDragAnimation：value（连续位置，单位 tab）/ velocity（tab 速度，驱动液体形变）/
    // pressProgress（按压进度）/ scaleX、scaleY（按压缩放，pressedScale = 78/56）
    val drag = remember {
        NavBarDragState(
            scope = scope,
            initial = index.toFloat(),
            range = 0f..maxIndex,
            pressedScale = 78f / 56f,
        )
    }
    val currentIndex by rememberUpdatedState(index)
    val currentSelect by rememberUpdatedState(onSelect)

    // 对应 CMX 的 snapshotFlow { selected() }：外部（点击 / 滑动 / 其它入口）切 tab 时吸附过去
    LaunchedEffect(drag) {
        snapshotFlow { currentIndex }.collectLatest { idx ->
            if (abs(drag.targetValue - idx) > 0.0001f) drag.animateToValue(idx.toFloat())
        }
    }

    val edgePx = with(density) { 4.dp.toPx() }
    val rubberBandPx = with(density) { 4.dp.toPx() }
    val stretchPx = with(density) { 16.dp.toPx() }
    val tabEdgePx = with(density) { 8.dp.toPx() }
    val swipeThreshold = with(density) { 40.dp.toPx() }

    /** CMX 的 panelOffset：累计拖动位移 → 归一化到条宽 → ≤4dp 的 EaseOut 橡皮筋位移。 */
    fun panelOffsetPx(): Float {
        if (barWidthPx <= 0f) return 0f
        val fraction = (drag.panelDrag / barWidthPx).coerceIn(-1f, 1f)
        return rubberBandPx * sign(fraction) * EaseOut.transform(abs(fraction))
    }

    val ultra = EchoUltraGlass.isAvailable()
    val barSpec = echoUltraGlassSpec(strong = false, light = false, dark = dark, theme = liquidTheme)
    val capsuleSpec = echoUltraGlassSpec(strong = true, light = false, dark = dark, theme = liquidTheme)
    val barTint = if (dark) {
        lerp(liquidTheme.tint, Color.White, 0.55f).copy(alpha = 0.12f)
    } else {
        lerp(liquidTheme.tint, Color.White, 0.25f).copy(alpha = 0.22f)
    }
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.22f else 0.10f)
    val tabWidthDp = with(density) { tabWidthPx.toDp() }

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
            .graphicsLayer { translationX = panelOffsetPx() },
        contentAlignment = Alignment.CenterStart,
    ) {
        // 1) 玻璃条：按压时横向拉伸 16dp（以中心为轴，对应 CMX base Row 的 scaleX/scaleY）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f + (stretchPx / barWidthPx.coerceAtLeast(1f)) * drag.press.value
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
                )
                .snowCap(barShape, seed = 11, intensity = 0.95f),
        )

        // 2) 按压高亮（对应 InteractiveHighlight）：整条加一层 6% 的 Plus 白 + 胶囊中心处一团径向柔光
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = drag.press.value
            if (p > 0.001f && tabWidthPx > 0f) {
                drawRect(liquidTheme.highlight.copy(alpha = 0.075f * p), blendMode = BlendMode.Plus)
                val cx = edgePx + (drag.value.value + 0.5f) * tabWidthPx
                val cy = size.height / 2f
                val r = size.minDimension * 1.2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            liquidTheme.highlight.copy(alpha = 0.16f * p),
                            liquidTheme.glow.copy(alpha = 0.08f * p),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                    blendMode = BlendMode.Plus,
                )
            }
        }

        // 3) 选中胶囊：精确跟随 value；按压缩放（scaleX/scaleY → 78/56）+ 速度驱动的液体拉伸 / 压扁；
        //    玻璃底 + 主题色薄 tint + 按压才出现的镜片折射 / 内阴影 / 高光（画在图标下层）
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (edgePx + drag.value.value * tabWidthPx).roundToInt().coerceAtLeast(0),
                        0,
                    )
                }
                .size(width = tabWidthDp, height = 56.dp)
                .graphicsLayer {
                    val v = drag.velocity.value / 10f
                    scaleX = drag.scaleX.value / (1f - (v * 0.75f).coerceIn(-0.2f, 0.2f))
                    scaleY = drag.scaleY.value * (1f - (v * 0.25f).coerceIn(-0.2f, 0.2f))
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { barShape },
                    effects = {
                        if (ultra) {
                            padding = maxOf(padding, capsuleSpec.frostSigmaDp.dp.toPx() * 2f)
                            colorControls(saturation = capsuleSpec.saturation)
                            blur(radius = capsuleSpec.frostSigmaDp.dp.toPx())
                            try {
                                applyEchoUltraGlass(barShape, capsuleSpec)
                            } catch (t: Throwable) {
                                lens(refractionHeight = 14.dp.toPx(), refractionAmount = 26.dp.toPx(), depthEffect = true)
                            }
                        } else {
                            vibrancy()
                            blur(radius = 4.dp.toPx())
                            val p = drag.press.value
                            if (p > 0.01f) {
                                lens(
                                    refractionHeight = 10.dp.toPx() * p,
                                    refractionAmount = 14.dp.toPx() * p,
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        }
                    },
                    highlight = if (ultra) {
                        null
                    } else {
                        { Highlight(alpha = drag.press.value * (if (dark) 0.5f else 0.85f)) }
                    },
                    shadow = null,
                    innerShadow = if (ultra) {
                        null
                    } else {
                        {
                            val p = drag.press.value
                            InnerShadow(
                                radius = 8.dp * p,
                                color = Color.Black.copy(alpha = 0.15f),
                                alpha = p,
                            )
                        }
                    },
                    onDrawSurface = {
                        val p = drag.press.value
                        // 选中胶囊的主题色薄层：静止 10%，按压升到 17%；顶部再加一道主题色反光
                        drawRect(liquidTheme.glow.copy(alpha = 0.10f + 0.07f * p))
                        drawRect(
                            Brush.verticalGradient(
                                0f to liquidTheme.highlight.copy(alpha = 0.10f + 0.06f * p),
                                0.55f to Color.Transparent,
                            ),
                        )
                    },
                )
                .snowCap(barShape, seed = 23, intensity = 0.68f),
        )

        // 4) tab 内容：图标 + 文字（选中主题色 / 未选中墨色）；按压时整体放大到 1.2 倍。
        //    点击 / 滑动 / 拖动统一由上一层透明手势层处理（避免与胶囊的拖拽争抢命中）。
        Row(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, t ->
                NavTab(
                    tab = t,
                    selected = i == index,
                    accent = accent,
                    inkSecondary = g.inkSecondary,
                    press = { drag.press.value },
                    onClick = { currentSelect(t) },
                )
            }
        }

        // 5) 透明手势层（最上层）：
        //    - 按在胶囊上 → 胶囊拖拽（DampedDrag 语义：跟手 / 速度形变 / 松手吸附最近 tab）；
        //    - 按在其它位置 → 轻点选中该 tab；横向滑动 ≥ 40dp 切到相邻 tab（CMX 的 rootNavigationSwipe）。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (tabWidthPx <= 0f) return@awaitEachGesture
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val downX = down.position.x
                        val pillCenterX = edgePx + (drag.value.value + 0.5f) * tabWidthPx
                        // 胶囊宽 tabWidth（按压时放大到 78/56），命中范围放宽一点，靠近边缘也能拖
                        val onPill = abs(downX - pillCenterX) <= tabWidthPx * 0.62f
                        val downTab = (((downX - edgePx) / tabWidthPx) - 0.5f)
                            .roundToInt()
                            .coerceIn(0, count - 1)

                        if (onPill) {
                            drag.press()
                            var dragging = false
                            var totalDx = 0f
                            var lastX = downX
                            var hapticAt = drag.value.value.roundToInt()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dx = change.position.x - lastX
                                lastX = change.position.x
                                totalDx += dx
                                // 过 touchSlop 才算拖拽（与 CMX DampedDragAnimation 一致：轻点胶囊不移动）
                                if (!dragging && abs(totalDx) >= viewConfiguration.touchSlop) dragging = true
                                if (dragging) {
                                    change.consume()
                                    drag.dragBy(dx / tabWidthPx)
                                    drag.panelDrag += dx
                                    val nearest = drag.value.value.roundToInt()
                                    if (nearest != hapticAt) {
                                        hapticAt = nearest
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                            if (dragging) {
                                val target = drag.targetValue.roundToInt().coerceIn(0, count - 1)
                                if (target != currentIndex) currentSelect(tabs[target])
                                drag.animateToValue(target.toFloat())
                            } else {
                                drag.release()
                            }
                            drag.resetPanel()
                        } else {
                            // 非胶囊区域：轻点选 tab / 横向滑动切相邻 tab（rootNavigationSwipe）
                            var totalDx = 0f
                            var lastX = downX
                            var swiping = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dx = change.position.x - lastX
                                lastX = change.position.x
                                totalDx += dx
                                if (!swiping && abs(totalDx) >= swipeThreshold) swiping = true
                                if (swiping) change.consume()
                            }
                            if (swiping) {
                                val next = (currentIndex + if (totalDx < 0f) 1 else -1).coerceIn(0, count - 1)
                                if (next != currentIndex) currentSelect(tabs[next])
                            } else if (abs(totalDx) < viewConfiguration.touchSlop && downTab != currentIndex) {
                                currentSelect(tabs[downTab])
                            }
                        }
                    }
                },
        )
    }
}

/**
 * CurrentMusicX `DampedDragAnimation` 的等价实现（只保留底栏需要的部分）：
 * - `value`：连续位置（tab），spring(1f, 1000f) 临界阻尼跟随目标值，落点不过冲；
 * - `dragBy`：把拖动增量加到「目标值」上再动画，因此快速连续拖动不会跳变 / 漂移；
 * - `velocity`：用 [VelocityTracker] 采样 value 的变化（tab/s）并经 spring(0.5f, 300f) 平滑，松手衰减到 0；
 * - `press` / `scaleX` / `scaleY`：按下拉到 1 / pressedScale；松手后等 `value` 进入目标 2.5% 范围才收回。
 */
private class NavBarDragState(
    private val scope: CoroutineScope,
    initial: Float,
    private val range: ClosedRange<Float>,
    private val pressedScale: Float,
) {
    private val valueSpec = spring<Float>(dampingRatio = 1f, stiffness = 1000f, visibilityThreshold = 0.001f)
    private val velocitySpec = spring<Float>(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.01f)
    private val pressSpec = spring<Float>(dampingRatio = 1f, stiffness = 1000f, visibilityThreshold = 0.001f)
    private val scaleXSpec = spring<Float>(dampingRatio = 0.6f, stiffness = 250f, visibilityThreshold = 0.001f)
    private val scaleYSpec = spring<Float>(dampingRatio = 0.7f, stiffness = 250f, visibilityThreshold = 0.001f)

    val value = Animatable(initial, 0.001f)
    val velocity = Animatable(0f, 5f)
    val press = Animatable(0f, 0.001f)
    val scaleX = Animatable(1f, 0.001f)
    val scaleY = Animatable(1f, 0.001f)

    /** 拖动目标值（tab）；由 [dragBy] 同步累加，避免连续拖动事件丢增量。 */
    var targetValue: Float = initial
        private set

    /** 累计拖动位移（px），用于整条底栏的橡皮筋位移；用 State 承载，绘制阶段读取才会跟着重绘。 */
    private val panelDragState = mutableFloatStateOf(0f)
    var panelDrag: Float
        get() = panelDragState.floatValue
        set(value) {
            panelDragState.floatValue = value
        }

    private val mutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    fun press() {
        velocityTracker.resetTracking()
        scope.launch {
            launch { press.animateTo(1f, pressSpec) }
            launch { scaleX.animateTo(pressedScale, scaleXSpec) }
            launch { scaleY.animateTo(pressedScale, scaleYSpec) }
        }
    }

    fun release() {
        scope.launch {
            // 等一帧让松手触发的吸附动画先把 target 定下来
            withFrameNanos { }
            if (value.value != value.targetValue) {
                val threshold = (range.endInclusive - range.start) * 0.025f
                snapshotFlow { value.value }
                    .filter { abs(it - value.targetValue) < threshold }
                    .first()
            }
            launch { press.animateTo(0f, pressSpec) }
            launch { scaleX.animateTo(1f, scaleXSpec) }
            launch { scaleY.animateTo(1f, scaleYSpec) }
        }
    }

    /** 拖动 delta（tab）：加到目标值上并动画过去，同时按帧采样速度。 */
    fun dragBy(deltaTabs: Float) {
        val target = (targetValue + deltaTabs).coerceIn(range)
        targetValue = target
        scope.launch {
            launch { value.animateTo(target, valueSpec) { updateVelocity() } }
        }
    }

    /** 吸附到某个 tab（外部切换或松手吸附）：按压 → 滑块 → 速度归零 → 等落定后收回按压形变。 */
    fun animateToValue(target: Float) {
        val t = target.coerceIn(range)
        targetValue = t
        scope.launch {
            mutex.mutate {
                press()
                launch { value.animateTo(t, valueSpec) }
                if (velocity.value != 0f) launch { velocity.animateTo(0f, velocitySpec) }
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(System.currentTimeMillis(), Offset(value.value, 0f))
        val targetVelocity = velocityTracker.calculateVelocity().x / (range.endInclusive - range.start)
        scope.launch { velocity.animateTo(targetVelocity, velocitySpec) }
    }

    /** 松手后把橡皮筋位移 spring 回 0（CMX: spring(1f, 300f, 0.5f)）。 */
    fun resetPanel() {
        val from = panelDrag
        if (from == 0f) return
        scope.launch {
            androidx.compose.animation.core.animate(
                initialValue = from,
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 1f, stiffness = 300f, visibilityThreshold = 0.5f),
            ) { v, _ -> panelDrag = v }
            panelDrag = 0f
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
            .graphicsLayer {
                val s = 1f + 0.2f * press()
                scaleX = s
                scaleY = s
            }
            // 指针事件由最上层的手势层统一处理（不然会与胶囊拖拽抢命中）；
            // 这里的 clickable 保留遥控器 / 键盘焦点与无障碍语义（指针已被手势层截走，不会重复触发）。
            .focusRing(CircleShape)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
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
