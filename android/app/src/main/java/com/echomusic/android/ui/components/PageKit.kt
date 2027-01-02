package com.echomusic.android.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.echomusic.android.data.AppStyle
import com.echomusic.android.R
import com.echomusic.android.ui.theme.LocalBackdrop
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalGlassStyle
import com.echomusic.android.ui.theme.LocalLiquidGlassTheme
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.WinterTheme
import com.echomusic.android.ui.theme.glassBackground
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 详情类页面的最大内容宽度（大屏居中，与主界面一致）。 */
val PAGE_MAX_WIDTH: Dp = 640.dp

/**
 * 悬浮顶栏 / 搜索栏的内容让位高度：页面内容在顶部留出这段空间（列表通过 contentPadding 让位，
 * 滚动时内容仍会从悬浮栏下面经过并被玻璃实时采样，而不是被一块不透明栏挡在下面）。
 */
val LocalPageTopInset = compositionLocalOf { 0.dp }

/**
 * 页面内容超出底部悬浮栏（迷你播放器 + 底栏）的高度；滚动列表在末尾追加这段底部内边距，
 * 让最后一项可以滚到玻璃栏上方，而滚动过程中内容会从玻璃栏下面经过。
 */
val LocalBottomContentInset = compositionLocalOf { 0.dp }

/**
 * 悬浮栏（顶栏 / 搜索区）的触摸拦截：子控件先收到 Main pass 并正常点击，
 * 随后这里消费掉未被处理的事件，避免点中玻璃空白处时穿透到下面滚动内容里的列表项。
 */
fun Modifier.consumeOverlayTouches(): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            event.changes.forEach { it.consume() }
        }
    }
}

/**
 * 悬浮层 + 内容采样壳：内容先录进独立的 [LayerBackdrop]，上层 [overlay]（顶栏 / 搜索栏）再通过
 * `CombinedBackdrop(全局背景, 内容层)` 绘制玻璃，因此玻璃里出现的是实际页面内容 + 背景。
 *
 * [content] 收到实测的悬浮层高度，用于给列表顶部让位；不要让内容在让位区之外静止，否则玻璃下
 * 只会采样到透明背景。
 */
@Composable
fun GlassSceneScaffold(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit,
    content: @Composable (topInset: Dp) -> Unit,
) {
    if (LocalAnime.current) {
        AnimeSceneScaffold(modifier = modifier, overlay = overlay, content = content)
        return
    }
    val ambient = LocalBackdrop.current
    val scene = rememberLayerBackdrop()
    val combined = if (ambient != null) rememberCombinedBackdrop(ambient, scene) else null
    var overlayHeightPx by remember { mutableIntStateOf(0) }
    val overlayHeight = with(LocalDensity.current) { overlayHeightPx.toDp() }
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(scene),
        ) {
            CompositionLocalProvider(LocalPageTopInset provides overlayHeight) {
                content(overlayHeight)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .onSizeChanged { overlayHeightPx = it.height }
                .consumeOverlayTouches(),
            contentAlignment = Alignment.TopCenter,
        ) {
            CompositionLocalProvider(LocalBackdrop provides (combined ?: ambient)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter, content = overlay)
            }
        }
    }
}

/** 白猫日和的页面场景：与旧玻璃版一样测量悬浮层高度，但不录制任何 backdrop。 */
@Composable
private fun AnimeSceneScaffold(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit,
    content: @Composable (topInset: Dp) -> Unit,
) {
    var overlayHeightPx by remember { mutableIntStateOf(0) }
    val overlayHeight = with(LocalDensity.current) { overlayHeightPx.toDp() }
    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalPageTopInset provides overlayHeight) {
                content(overlayHeight)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .onSizeChanged { overlayHeightPx = it.height }
                .consumeOverlayTouches(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter, content = overlay)
        }
    }
}

/**
 * 统一页面顶栏（2.2.0 液态玻璃版）：一条 54dp 高的悬浮玻璃胶囊，内含圆形返回按钮、
 * 标题 / 可选副标题与右侧操作。所有二级页面共用它，让页面节奏与悬浮底栏保持一致。
 */
@Composable
fun PageTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backDescription: String = "返回",
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    if (LocalAnime.current) {
        AnimePageTopBar(
            title = title,
            onBack = onBack,
            modifier = modifier,
            subtitle = subtitle,
            backIcon = backIcon,
            backDescription = backDescription,
            trailing = trailing,
        )
        return
    }
    if (LocalWinter.current) {
        WinterPageTopBar(
            title = title,
            onBack = onBack,
            modifier = modifier,
            subtitle = subtitle,
            backIcon = backIcon,
            backDescription = backDescription,
            trailing = trailing,
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .height(54.dp)
            .glassBackground(RoundedCornerShape(27.dp), light = true, elevation = 10.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidClickable(shape = CircleShape, haptic = true, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = backIcon,
                    contentDescription = backDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 冬日主题：标题前加一枚雪花标
                if (LocalWinter.current) {
                    WinterMark(size = 14.dp, strokeWidth = 1.25.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke(this)
    }
}

/** 白猫日和的二级页面顶栏：不走玻璃胶囊，改为可直接压在页面背景上的纸感标题栏。 */
@Composable
private fun AnimePageTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String?,
    backIcon: ImageVector,
    backDescription: String,
    trailing: (@Composable RowScope.() -> Unit)?,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(54.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AnimeTheme.Card)
                    .border(1.dp, AnimeTheme.Line, CircleShape)
                    .clickable(onClick = onBack)
                    .focusRing(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = backIcon,
                    contentDescription = backDescription,
                    tint = AnimeTheme.Ink,
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.anime_purple_neko),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AnimeTheme.BluePale)
                        .border(1.dp, AnimeTheme.Card, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AnimeTheme.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AnimeTheme.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 20.dp),
                )
            }
        }
        trailing?.invoke(this)
    }
}

/** 冬日的悬浮顶栏：结霜玻璃胶囊 + 顶部积雪，标题前带雪花标。 */
@Composable
private fun WinterPageTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String?,
    backIcon: ImageVector,
    backDescription: String,
    trailing: (@Composable RowScope.() -> Unit)?,
) {
    val shape = RoundedCornerShape(27.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .height(54.dp)
            .glassBackground(shape, light = true, elevation = 10.dp)
            .snowCap(shape, seed = 9, intensity = 0.8f)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .glassBackground(CircleShape, light = true, elevation = 2.dp)
                    .liquidClickable(shape = CircleShape, haptic = true, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = backIcon,
                    contentDescription = backDescription,
                    tint = WinterTheme.Ink,
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WinterMark(size = 15.dp, color = WinterTheme.IceDeep, strokeWidth = 1.3.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = WinterTheme.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = WinterTheme.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 21.dp),
                )
            }
        }
        trailing?.invoke(this)
    }
}

/**
 * 详情页统一外壳：居中 + 最大宽度 + 状态栏留白。
 *
 * 2.2.0 起顶栏不再是内容上方的一块独立行，而是悬浮在内容之上的玻璃胶囊：
 * 内容铺满整页并用 [GlassSceneScaffold] 录进采样层，滚动时列表 / 封面会从顶栏下面经过，
 * 顶栏玻璃实时采样这些内容；[LocalPageTopInset] 是给滚动容器顶部让位的实测高度。
 * 页面背景仍来自 AppRoot 统一铺的渐变（这里不重复铺背景）。
 */
@Composable
fun GlassPage(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backDescription: String = "返回",
    trailing: (@Composable RowScope.() -> Unit)? = null,
    maxWidth: Dp = PAGE_MAX_WIDTH,
    /** 白猫日和的页面头图；不传时按页面标题自动挑一张角色插画。 */
    animeHero: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalAnime.current) {
        AnimePage(
            title = title,
            onBack = onBack,
            modifier = modifier,
            subtitle = subtitle,
            backIcon = backIcon,
            backDescription = backDescription,
            trailing = trailing,
            maxWidth = maxWidth,
            heroArt = animeHero,
            content = content,
        )
        return
    }
    if (LocalWinter.current) {
        WinterPage(
            title = title,
            onBack = onBack,
            modifier = modifier,
            subtitle = subtitle,
            backIcon = backIcon,
            backDescription = backDescription,
            trailing = trailing,
            maxWidth = maxWidth,
            content = content,
        )
        return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(modifier)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        GlassSceneScaffold(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxSize(),
            overlay = {
                PageTopBar(
                    title = title,
                    onBack = onBack,
                    subtitle = subtitle,
                    backIcon = backIcon,
                    backDescription = backDescription,
                    trailing = trailing,
                )
            },
            content = {
                Column(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            },
        )
    }
}

/** 白猫日和的详情页外壳：顶栏和内容在同一列布局中，内容从新顶栏下方开始。 */
@Composable
private fun AnimePage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String?,
    backIcon: ImageVector,
    backDescription: String,
    trailing: (@Composable RowScope.() -> Unit)?,
    maxWidth: Dp,
    heroArt: Int?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(modifier)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = maxWidth).fillMaxSize()) {
            val art = heroArt ?: animePageArt(title)
            AnimePageHero(
                art = art,
                title = title,
                subtitle = subtitle,
                modifier = Modifier.padding(top = 4.dp),
                height = 124.dp,
                onBack = onBack,
                backIcon = backIcon,
                backDescription = backDescription,
                trailing = trailing,
            )
            Spacer(Modifier.height(6.dp))
            CompositionLocalProvider(LocalPageTopInset provides 0.dp) {
                Column(modifier = Modifier.fillMaxSize(), content = content)
            }
        }
    }
}

/** 冬日主题的详情页外壳：雪景头图 + 内容，不再使用悬浮玻璃顶栏。 */
@Composable
private fun WinterPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String?,
    backIcon: ImageVector,
    backDescription: String,
    trailing: (@Composable RowScope.() -> Unit)?,
    maxWidth: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(modifier)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = maxWidth).fillMaxSize()) {
            WinterPageHero(
                title = title,
                subtitle = subtitle,
                modifier = Modifier.padding(top = 4.dp),
                height = 124.dp,
                onBack = onBack,
                backIcon = backIcon,
                backDescription = backDescription,
                trailing = trailing,
            )
            Spacer(Modifier.height(6.dp))
            CompositionLocalProvider(LocalPageTopInset provides 0.dp) {
                Column(modifier = Modifier.fillMaxSize(), content = content)
            }
        }
    }
}

/**
 * 液态玻璃分段切换条（收藏页的「我的收藏 / 我的歌单」、设置页顶栏的分类、搜索类型、歌手页 tab 共用）。
 *
 * 2.2.0 起与底部导航 [LiquidNavBar] 共用 CurrentMusicX 的薄玻璃配方：
 * - 选中项是一枚玻璃胶囊：提饱和 → 4dp 模糊 → 镜片折射、40% 表面着色、0.75 亮边高光，
 *   按压时再叠内阴影；磨砂模式下是实心 surface 胶囊；文字与图标随选中项淡入主题色；
 * - 点按任意分段 → 胶囊用 spring(1f, 1000f) 临界阻尼滑过去（不过冲，落点正好盖住该分段）；
 * - 按住选中胶囊左右拖动：位置 `value` 用 spring 跟手（目标值累加），速度经 spring(0.5f, 300f) 平滑 →
 *   胶囊按速度做液体拉伸 / 压扁（横向最多 ±20%，纵向反向 ±20%），按压时略微鼓起；
 *   每跨过一个分段反馈一次触感，松手按最近的段吸附并回调 onSelect；
 * - 在空白分段上横向滑动 ≥ 24dp 切相邻分段，轻点则直接选中该分段。
 */
@Composable
fun GlassSegmentedTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
) {
    if (labels.isEmpty()) return
    if (LocalAnime.current) {
        AnimeSegmentedTabs(labels = labels, selected = selected, onSelect = onSelect, modifier = modifier)
        return
    }
    val g = LocalGlassColors.current
    val dark = g.ink.luminance() > 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val liquidTheme = LocalLiquidGlassTheme.current
    // 仅纯白主题：白色玻璃滑钮叠在白色分段条上时，用中性墨色薄层与描边把轮廓拉出来
    val pureWhite = g.solid && liquidTheme.seed.luminance() > 0.99f
    val surfaceTint = if (dark) {
        lerp(Color(0xFF252528), liquidTheme.tint, 0.22f)
    } else {
        lerp(Color.White, liquidTheme.tint, 0.18f)
    }
    val backdrop = LocalBackdrop.current
    val liquidBackdrop = backdrop?.takeIf {
        LocalGlassStyle.current == AppStyle.LIQUID && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
    val count = labels.size
    val index = selected.coerceIn(0, count - 1)
    val shape = RoundedCornerShape(50)
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var barWidthPx by remember { mutableFloatStateOf(0f) }
    val padPx = with(density) { TAB_PAD.toPx() }
    val segWidthPx = ((barWidthPx - padPx * 2f) / count).coerceAtLeast(1f)
    val segWidthDp = with(density) { segWidthPx.toDp() }
    val swipeThresholdPx = with(density) { 24.dp.toPx() }
    val drag = remember {
        SegDragState(
            scope = scope,
            initial = index.toFloat(),
            range = 0f..(count - 1).coerceAtLeast(1).toFloat(),
        )
    }
    val currentIndex by rememberUpdatedState(index)
    val currentSelect by rememberUpdatedState(onSelect)

    LaunchedEffect(drag) {
        snapshotFlow { currentIndex }.collectLatest { idx ->
            if (abs(drag.targetValue - idx) > 0.0001f) drag.animateToValue(idx.toFloat())
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TAB_HEIGHT + TAB_PAD * 2)
            .onGloballyPositioned { coords ->
                val w = coords.size.width.toFloat()
                if (w > 0f) barWidthPx = w
            }
            .glassBackground(shape, light = true, elevation = elevation),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(TAB_PAD)) {
            // 1) 选中胶囊：跟随 value；按压缩放 + 速度驱动的液体拉伸 / 压扁
            Box(
                modifier = Modifier
                    .offset { IntOffset((drag.value.value * segWidthPx).roundToInt().coerceAtLeast(0), 0) }
                    .size(width = segWidthDp, height = TAB_HEIGHT)
                    .graphicsLayer {
                        val p = drag.press.value
                        val v = drag.velocity.value / 10f
                        val base = 1f + 0.06f * p
                        scaleX = base / (1f - (v * 0.6f).coerceIn(-0.2f, 0.2f))
                        scaleY = base * (1f - (v * 0.2f).coerceIn(-0.2f, 0.2f))
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(shape)
                    .then(
                        if (liquidBackdrop != null) {
                            Modifier.drawBackdrop(
                                backdrop = liquidBackdrop,
                                shape = { shape },
                                effects = {
                                    // 与液态底栏同源：提饱和 → 4dp 模糊 → 镜片折射
                                    vibrancy()
                        blur(radius = 3.dp.toPx())
                                    lens(
                                        refractionHeight = 18.dp.toPx(),
                                        refractionAmount = 24.dp.toPx(),
                                        depthEffect = true,
                                    )
                                },
                                highlight = { Highlight(alpha = 0.75f) },
                                shadow = null,
                                innerShadow = {
                                    val p = drag.press.value
                                    InnerShadow(
                                        radius = 8.dp * p,
                                        color = Color.Black.copy(alpha = 0.15f),
                                        alpha = p * 0.75f,
                                    )
                                },
                                onDrawSurface = {
                                    val p = drag.press.value
                                    drawRect(surfaceTint.copy(alpha = 0.40f))
                                    if (pureWhite) {
                                        drawRect(g.ink.copy(alpha = if (dark) 0.12f else 0.10f))
                                    }
                                    drawRect(liquidTheme.glow.copy(alpha = 0.08f + 0.08f * p))
                                    drawRect(
                                        Brush.verticalGradient(
                                            0f to liquidTheme.highlight.copy(alpha = 0.14f + 0.06f * p),
                                            0.55f to Color.Transparent,
                                        ),
                                    )
                                },
                            )
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.surface, shape)
                        },
                    )
                    .then(
                        if (pureWhite && liquidBackdrop != null) {
                            Modifier.border(
                                width = 1.dp,
                                color = g.ink.copy(alpha = if (dark) 0.28f else 0.20f),
                                shape = shape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .snowCap(shape, seed = 31, intensity = 0.68f),
            )

            // 2) 分段文字（选中项主题色 / 未选中次要墨色）
            Row(modifier = Modifier.fillMaxSize()) {
                labels.forEachIndexed { i, label ->
                    SegTabLabel(
                        label = label,
                        selected = i == index,
                        accent = accent,
                        onClick = { currentSelect(i) },
                    )
                }
            }

            // 3) 透明手势层：按在胶囊上拖动；按在其它分段上轻点选中 / 横滑切相邻
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (segWidthPx <= 0f) return@awaitEachGesture
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val downX = down.position.x
                            val pillCenterX = (drag.value.value + 0.5f) * segWidthPx
                            val onPill = abs(downX - pillCenterX) <= segWidthPx * 0.62f
                            val downTab = ((downX / segWidthPx) - 0.5f).roundToInt().coerceIn(0, count - 1)

                            if (onPill && count > 1) {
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
                                    if (!dragging && abs(totalDx) >= viewConfiguration.touchSlop) dragging = true
                                    if (dragging) {
                                        change.consume()
                                        drag.dragBy(dx / segWidthPx)
                                        val nearest = drag.value.value.roundToInt()
                                        if (nearest != hapticAt) {
                                            hapticAt = nearest
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                                if (dragging) {
                                    val target = drag.targetValue.roundToInt().coerceIn(0, count - 1)
                                    if (target != currentIndex) currentSelect(target)
                                    drag.animateToValue(target.toFloat())
                                } else {
                                    drag.release()
                                }
                            } else {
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
                                    if (!swiping && abs(totalDx) >= swipeThresholdPx) swiping = true
                                    if (swiping) change.consume()
                                }
                                if (swiping && count > 1) {
                                    val next = (currentIndex + if (totalDx < 0f) 1 else -1).coerceIn(0, count - 1)
                                    if (next != currentIndex) currentSelect(next)
                                } else if (abs(totalDx) < viewConfiguration.touchSlop && downTab != currentIndex) {
                                    currentSelect(downTab)
                                }
                            }
                        }
                    },
            )
        }
    }
}

/** 白猫日和的分段条：白色纸卡底 + 雾蓝选中胶囊，不再使用液态拖动动画和 backdrop。 */
@Composable
private fun AnimeSegmentedTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val index = selected.coerceIn(0, labels.lastIndex)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AnimeTheme.Card)
            .border(1.dp, AnimeTheme.Line, RoundedCornerShape(18.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { i, label ->
            val active = i == index
            val bg by animateColorAsState(
                targetValue = if (active) AnimeTheme.BluePale else Color.Transparent,
                animationSpec = tween(180),
                label = "anime-seg-bg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .focusRing(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) AnimeTheme.BlueDark else AnimeTheme.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 分段条的高度 / 内边距 / 圆角半径常量。 */
private val TAB_HEIGHT: Dp = 36.dp
private val TAB_PAD: Dp = 4.dp

@Composable
private fun RowScope.SegTabLabel(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) accent else LocalGlassColors.current.inkSecondary,
        animationSpec = tween(220),
        label = "seg-tint",
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .focusRing(RoundedCornerShape(50), 1.dp)
            // 指针事件由上层透明手势层统一处理；这里的 clickable 保留遥控器 / 键盘焦点与无障碍语义
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 分段条滑块的拖拽状态（[LiquidNavBar] 的 NavBarDragState 精简版）：
 * - `value`：连续位置（分段索引），spring(1f, 1000f) 临界阻尼跟随目标，落点不过冲；
 * - `dragBy`：增量加到「目标值」上再动画，连续拖动不丢增量；
 * - `velocity`：[VelocityTracker] 采样的速度（分段/s），spring(0.5f, 300f) 平滑，用来做液体形变；
 * - `press`：按下拉到 1、松手等 `value` 进入目标 2.5% 范围后才收回。
 */
private class SegDragState(
    private val scope: CoroutineScope,
    initial: Float,
    private val range: ClosedRange<Float>,
) {
    private val valueSpec = spring<Float>(dampingRatio = 1f, stiffness = 1000f, visibilityThreshold = 0.001f)
    private val velocitySpec = spring<Float>(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.01f)
    private val pressSpec = spring<Float>(dampingRatio = 1f, stiffness = 1000f, visibilityThreshold = 0.001f)

    val value = Animatable(initial, 0.001f)
    val velocity = Animatable(0f, 5f)
    val press = Animatable(0f, 0.001f)

    var targetValue: Float = initial
        private set

    private val mutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    fun press() {
        velocityTracker.resetTracking()
        scope.launch { press.animateTo(1f, pressSpec) }
    }

    fun release() {
        scope.launch {
            withFrameNanos { }
            if (value.value != value.targetValue) {
                val threshold = (range.endInclusive - range.start) * 0.025f
                snapshotFlow { value.value }
                    .filter { abs(it - value.targetValue) < threshold }
                    .first()
            }
            press.animateTo(0f, pressSpec)
        }
    }

    fun dragBy(deltaTabs: Float) {
        val target = (targetValue + deltaTabs).coerceIn(range)
        targetValue = target
        scope.launch { value.animateTo(target, valueSpec) { updateVelocity() } }
    }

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
        val span = (range.endInclusive - range.start).coerceAtLeast(1f)
        val targetVelocity = velocityTracker.calculateVelocity().x / span
        scope.launch { velocity.animateTo(targetVelocity, velocitySpec) }
    }
}

/**
 * 统一的玻璃卡片容器：`glassBackground`（磨砂 / 液态随全局「界面质感」）+ 内边距。
 * 替代 AboutCard / InfoCard / SettingsCard 里各自包一层的 `Surface(color = Transparent)`。
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    light: Boolean = false,
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassBackground(shape, strong = strong, light = light, elevation = elevation)
            .padding(contentPadding),
        content = content,
    )
}
