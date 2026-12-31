package com.echomusic.android.ui.components

import android.os.Build
import android.view.View
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground
import kotlin.math.roundToInt

/**
 * 只音（Mochi Ios27Menu）菜单开合弹簧的节奏：response 0.3s → stiffness 438.65、打开 damping 0.8、关闭 0.9。
 * 这里把刚度降到 260、打开阻尼降到 0.72：
 * - 这个菜单跑在独立 Dialog 窗口里，首次建窗时经常有几帧的绘制空档；太刚的弹簧会在首次真正上屏时已经接近终点，
 *   看起来就像「菜单直接出现、没有形变」；
 * - 260 仍保持同样的「打开轻微过冲、关闭更稳」的弹簧语言，但形变过程更长、过冲更清楚。
 */
private const val MENU_SPRING_STIFFNESS = 260f
private const val MENU_OPEN_DAMPING = 0.72f
private const val MENU_CLOSE_DAMPING = 0.9f

/** 内容在面板形状展开到约 14% 后才开始显影，0.72 前完全显示（与 Mochi 的 contentAt 思路一致）。 */
private fun menuContentReveal(progress: Float): Float {
    val t = ((progress - 0.14f) / 0.58f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * 锚点玻璃弹出菜单（2.2.0）：
 *
 * 参考只音 4.7.0 使用的 Mochi `MochiBarIconDropdown` / `Ios27Menu`：
 * - 打开：面板从触发按钮的真实矩形以形变方式展开到目标位置，用弹簧收尾（略软于只音的 438.65 刚度，见上）；
 * - 关闭：同样的弹簧改为 damping 0.9，面板缩回触发按钮后消失；
 * - 内容：形状展开到约 14% 后才淡入 + 轻微放大 + 去模糊，形状本身始终保持可见；
 * - 玻璃面板：250dp 宽、32dp 圆角、强玻璃材质、悬浮阴影；面板位于触发按钮下方，空间不足时翻到上方；
 * - 轻点外部 / 返回键关闭，没有参考菜单那样的全屏压暗。
 *
 * 形变完全用 graphicsLayer 完成：缩放围绕面板左上角，再平移使面板的可视矩形从锚点矩形
 * 精确插值到目标矩形（p=0 时与触发胶囊完全重合），因此任意锚点尺寸都不需要测量换算。
 *
 * 实现说明：菜单需要覆盖整个窗口（不受页面裁剪），所以用全屏透明 Dialog 承载；
 * Dialog 内的玻璃材质由 [GlassWindow] 提供独立窗口的折射底图。
 */
@Composable
fun GlassAnchoredMenu(
    expanded: Boolean,
    anchor: Rect?,
    onDismiss: () -> Unit,
    width: Dp = 250.dp,
    cornerRadius: Dp = 32.dp,
    onVisibilityChanged: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var rendered by remember { mutableStateOf(false) }
    var panelDrawn by remember { mutableStateOf(false) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    val ready = anchor != null &&
        rootSize.width > 0 && rootSize.height > 0 &&
        panelSize.width > 0 && panelSize.height > 0

    LaunchedEffect(expanded, ready, panelDrawn, anchor) {
        if (expanded) {
            if (!rendered) {
                rendered = true
                panelDrawn = false
            } else if (ready && panelDrawn) {
                // 面板已经以 p=0（完全覆盖触发胶囊）真正画到屏幕上，此时才启动弹簧形变。
                // 用「首帧已绘制」回调而不是固定等几帧：Dialog 首次建窗慢的手机上也不会把动画吃掉。
                onVisibilityChanged?.invoke(true)
                // 先让触发胶囊隐藏的状态落到下一帧，再开始放大面板，避免胶囊从面板旁边露出来一帧。
                withFrameNanos { }
                // 打开：形状轻微过冲（damping 0.72），内容跟着形状进度显影
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = MENU_OPEN_DAMPING,
                        stiffness = MENU_SPRING_STIFFNESS,
                        visibilityThreshold = 0.0005f,
                    ),
                )
            }
        } else if (rendered) {
            // 关闭：更「稳」的 0.9 阻尼，先收回按钮形状再从组合树移除
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = MENU_CLOSE_DAMPING,
                    stiffness = MENU_SPRING_STIFFNESS,
                    visibilityThreshold = 0.0005f,
                ),
            )
            rendered = false
            panelDrawn = false
            rootSize = IntSize.Zero
            panelSize = IntSize.Zero
            onVisibilityChanged?.invoke(false)
        }
    }

    val visibleAnchor = anchor
    if (rendered && visibleAnchor != null) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            GlassWindow {
                DialogWindowSetup()
                AnchoredMenuPanel(
                    anchor = visibleAnchor,
                    progress = progress,
                    width = width,
                    cornerRadius = cornerRadius,
                    rootSize = rootSize,
                    panelSize = panelSize,
                    onRootSize = { rootSize = it },
                    onPanelSize = { panelSize = it },
                    onPanelDrawn = { panelDrawn = true },
                    onDismiss = onDismiss,
                    content = content,
                )
            }
        }
    }
}

private class DrawOnce {
    var fired: Boolean = false
}

/** 让透明 Dialog 真正铺满整屏并关掉系统遮罩，保证锚点坐标与主窗口一致、动画不出现压暗层。 */
@Composable
private fun DialogWindowSetup() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = findDialogWindow(view)
        if (window != null) {
            window.setDimAmount(0f)
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
        }
        onDispose { }
    }
}

/** Dialog 的 ComposeView 可能隔着若干层包装视图，沿父链找到实现了 [DialogWindowProvider] 的那一层。 */
private fun findDialogWindow(view: View): Window? {
    var parent: ViewParent? = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) return parent.window
        parent = parent.parent
    }
    return (view.context as? DialogWindowProvider)?.window
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnchoredMenuPanel(
    anchor: Rect,
    progress: Animatable<Float, *>,
    width: Dp,
    cornerRadius: Dp,
    rootSize: IntSize,
    panelSize: IntSize,
    onRootSize: (IntSize) -> Unit,
    onPanelSize: (IntSize) -> Unit,
    onPanelDrawn: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val g = LocalGlassColors.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val marginPx = with(density) { 12.dp.roundToPx() }
    val gapPx = with(density) { 8.dp.roundToPx() }
    val safeLeft = with(density) { marginPx + safe.calculateStartPadding(layoutDirection).roundToPx() }
    val safeRight = rootSize.width - with(density) {
        marginPx + safe.calculateEndPadding(layoutDirection).roundToPx()
    }
    val safeTop = with(density) { marginPx + safe.calculateTopPadding().roundToPx() }
    val safeBottom = rootSize.height - with(density) {
        marginPx + safe.calculateBottomPadding().roundToPx()
    }
    // 内容比屏幕高时在面板内部滚动；首次测量前不限制高度，避免面板测成 0 高
    val maxHeight = if (rootSize.height > 0) {
        with(density) { (safeBottom - safeTop).coerceAtLeast(0).toDp() }
    } else {
        Dp.Unspecified
    }

    val panelW = panelSize.width.coerceAtLeast(1).toFloat()
    val panelH = panelSize.height.coerceAtLeast(1).toFloat()

    // 水平：触发胶囊在屏幕左半边时左对齐，否则右对齐；夹回安全区
    val alignEnd = anchor.center.x >= rootSize.width / 2f
    val desiredX = if (alignEnd) anchor.right - panelW else anchor.left
    val maxLeft = (safeRight - panelW).coerceAtLeast(safeLeft.toFloat())
    val targetX = desiredX.coerceIn(safeLeft.toFloat(), maxLeft)

    // 垂直：优先下方，放不下翻到上方，两边都不够则贴安全区
    val below = anchor.bottom + gapPx
    val above = anchor.top - gapPx - panelH
    val rawTargetY = when {
        below + panelH <= safeBottom -> below
        above >= safeTop -> above
        (safeBottom - anchor.bottom) >= (anchor.top - safeTop) ->
            (safeBottom - panelH).coerceAtLeast(safeTop.toFloat())
        else -> safeTop.toFloat()
    }
    val targetY = rawTargetY.coerceIn(
        safeTop.toFloat(),
        (safeBottom - panelH).coerceAtLeast(safeTop.toFloat()),
    )

    val p = progress.value
    val morphScaleX = ((anchor.width + (panelW - anchor.width) * p) / panelW).coerceAtLeast(0.001f)
    val morphScaleY = ((anchor.height + (panelH - anchor.height) * p) / panelH).coerceAtLeast(0.001f)
    val leftPx = anchor.left + (targetX - anchor.left) * p
    val topPx = anchor.top + (targetY - anchor.top) * p
    // 圆角从「按钮高度的一半」形变到 32dp（局部坐标：p=0 时会被 scaleY 压回一个胶囊）
    val k = p.coerceIn(0f, 1f)
    val endRadiusPx = with(density) { cornerRadius.toPx() }
    val localRadiusPx = (anchor.height / 2f) / morphScaleY * (1f - k) + endRadiusPx * k
    val radiusDp = with(density) { localRadiusPx.toDp() }
    val shape = RoundedCornerShape(radiusDp)
    val reveal = menuContentReveal(p)
    val drawOnce = remember { DrawOnce() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged(onRootSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "关闭菜单",
            ) { onDismiss() },
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = morphScaleX
                    scaleY = morphScaleY
                    translationX = leftPx - targetX
                    translationY = topPx - targetY
                    // 首次测量完成前保持不可见：避免用 0 尺寸算出的缩放闪一帧
                    alpha = if (rootSize.width > 0 && panelSize.width > 0) 1f else 0f
                }
                .drawWithContent {
                    drawContent()
                    if (!drawOnce.fired &&
                        rootSize.width > 0 && rootSize.height > 0 &&
                        panelSize.width > 0 && panelSize.height > 0
                    ) {
                        drawOnce.fired = true
                        onPanelDrawn()
                    }
                }
                .shadow(
                    elevation = 20.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = g.shadow,
                    spotColor = g.shadow,
                )
                // 玻璃本体也随圆角形变：从触发胶囊的半高圆角一路过渡到 32dp
                .glassBackground(
                    shape = shape,
                    strong = true,
                    elevation = 0.dp,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .onSizeChanged(onPanelSize),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .graphicsLayer {
                        alpha = reveal
                        scaleX = 0.94f + 0.06f * reveal
                        scaleY = 0.94f + 0.06f * reveal
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && reveal < 0.995f) {
                            val r = (1f - reveal) * 3.dp.toPx()
                            BlurEffect(r, r, TileMode.Decal)
                        } else {
                            null
                        }
                    },
                content = content,
            )
        }
    }
}
