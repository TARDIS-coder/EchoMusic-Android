package com.echomusic.android.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.echomusic.android.BuildConfig
import com.echomusic.android.R
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.AnimeArtGalleryRow
import com.echomusic.android.ui.components.AnimeChapterTitle
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.liquidClickable
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.glassBackground
import kotlinx.coroutines.delay

/**
 * 页面 push 进场动画（AppRoot 的 route transitionSpec：280ms 横移 + 220ms 淡入）结束后的等待时间；
 * 关于页的图标动画要等整页停稳才启动，否则图标会跟着整页位移，看起来不在屏幕正中。
 */
private const val PAGE_ENTER_SETTLE_MS = 320L

/** 项目仓库地址（关于页「项目地址」卡片里点击打开浏览器）。 */
private const val GITHUB_URL = "https://github.com/TARDIS-coder/Frostune"

/**
 * 关于页：应用信息、来源致谢、开源组件与免责声明。
 *
 * 启动动画（1.16.0，1.18.0 / 1.18.1 修正起始点）：
 * 1. 等页面 push 进场动画走完（整页 280ms 从右滑入 + 220ms 淡入）后图标才启动——否则整页还在右移，
 *    图标就算按 root 坐标放在屏幕中心，画出来也会偏右，看起来「没居中」；
 * 2. 图标先出现在**屏幕（root）正中央**且不可见（等根容器与图标的布局坐标都测到后才启动，
 *    避免先在终点闪一帧）；
 * 3. 约 380ms 原地渐显（带很轻的 0.92→1 放大，不位移）；
 * 4. 约 500ms 从正中央平滑移动到它自己的布局位置（只改 `graphicsLayer` 的 translation，
 *    不触发布局，滚动位置不受影响）；
 * 5. 到位后（`arrived`）其余 8 个元素（含「检查更新」胶囊）按 `index * 70ms` 交错淡入 + 上滑。
 */
@Composable
fun AboutScreen(onBack: () -> Unit, onOpenUpdate: () -> Unit = {}) {
    // 屏幕（root）中心；图标布局位置在 root 中的中心
    var stageCenter by remember { mutableStateOf<Offset?>(null) }
    var iconCenter by remember { mutableStateOf<Offset?>(null) }
    val fadeIn = remember { Animatable(0f) }
    val move = remember { Animatable(0f) }
    var arrived by remember { mutableStateOf(false) }
    val measured = stageCenter != null && iconCenter != null
    // 图标从布局位置平移到屏幕正中央所需的位移
    val delta = if (measured) stageCenter!! - iconCenter!! else Offset.Zero
    val context = LocalContext.current

    LaunchedEffect(measured) {
        if (!measured) return@LaunchedEffect
        stageCenter ?: return@LaunchedEffect
        iconCenter ?: return@LaunchedEffect
        // 页面 push 进场：280ms 横移 + 220ms 淡入（见 AppRoot 的 route transitionSpec）。
        // 这期间整页带 graphicsLayer 位移，图标按 root 坐标算出来的「屏幕正中」会被一起带走，
        // 所以等它结束（320ms 留一点余量）再开始图标动画。
        delay(PAGE_ENTER_SETTLE_MS)
        // 阶段 1：在正中央原地渐显
        fadeIn.animateTo(1f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
        // 阶段 2：从正中央移动到布局位置
        move.animateTo(1f, tween(durationMillis = 500, easing = FastOutSlowInEasing))
        // 阶段 3：图标到位，其余元素才开始交错入场
        arrived = true
    }

    GlassPage(title = "关于", onBack = onBack) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    // 1.18.0 修复：起始位置用「整屏（root）中心」而不是内容区（顶栏以下）中心——
                    // 后者比屏幕中心低约 28dp，图标看起来偏下。root 覆盖整个窗口（edge-to-edge），其中心即屏幕中心。
                    val root = coords.findRootCoordinates()
                    stageCenter = Offset(root.size.width / 2f, root.size.height / 2f)
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = LocalPageTopInset.current),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .onGloballyPositioned { coords ->
                            // 只记第一次：此时还没有位移，拿到的是图标的布局位置
                            if (iconCenter == null) {
                                iconCenter = coords.localToRoot(
                                    Offset(coords.size.width / 2f, coords.size.height / 2f),
                                )
                            }
                        }
                        .graphicsLayer {
                            // 两个坐标都测到之前保持不可见，避免在终点闪一帧
                            alpha = if (measured) fadeIn.value else 0f
                            val s = 0.92f + 0.08f * fadeIn.value
                            scaleX = s
                            scaleY = s
                            val k = 1f - move.value
                            translationX = delta.x * k
                            translationY = delta.y * k
                        }
                        .clip(RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_full),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Frostune",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.enterAnimation(1, ready = arrived),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.enterAnimation(2, ready = arrived),
                )
                Spacer(Modifier.height(12.dp))
                // 1.18.0：关于页直接进「检查更新」页（与 设置 → 关于 → 检查更新 同一入口）
                // 1.18.1：补上交错入场（之前漏了 enterAnimation，一打开页面它就杵在那里）
                Row(
                    modifier = Modifier
                        // 1.18.2：enterAnimation 必须放在链首（最外层）——放链尾时它的 graphicsLayer 只罩住
                        // Row 自己的文字，外层 glassBackground 画的胶囊底不受 alpha 影响，于是「文字没了、壳先出来」。
                        .enterAnimation(3, ready = arrived)
                        .height(34.dp)
                        .glassBackground(RoundedCornerShape(50), elevation = 6.dp)
                        .liquidClickable(RoundedCornerShape(50), onClick = onOpenUpdate)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "检查更新",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "一个用 Kotlin + Jetpack Compose 写的酷狗概念版第三方播放器。" +
                        "界面与交互参考 EchoMusic 桌面端，接口协议对齐 KuGouMusicApi（lite 概念版签名）。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.enterAnimation(4, ready = arrived),
                )
                Spacer(Modifier.height(22.dp))

                if (LocalAnime.current) {
                    AnimeQuoteCard(
                        art = R.drawable.anime_silver_maid,
                        quote = "今天也要好好听歌，把喜欢的旋律都收进白猫日和。",
                        speaker = "白猫日和来信",
                        modifier = Modifier.enterAnimation(5, ready = arrived),
                    )
                    Spacer(Modifier.height(18.dp))
                    AnimeChapterTitle(
                        title = "日和插画集",
                        eyebrow = "ILLUSTRATION GALLERY · 12 PIECES",
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .enterAnimation(5, ready = arrived),
                    )
                    Spacer(Modifier.height(10.dp))
                    AnimeArtGalleryRow(
                        modifier = Modifier.enterAnimation(6, ready = arrived),
                    )
                    Spacer(Modifier.height(20.dp))
                }

                // 2.1.1：项目地址（GitHub 链接，点击用浏览器打开）
                AboutCard("项目地址", modifier = Modifier.enterAnimation(5, ready = arrived)) {
                    AboutLink(
                        label = "GitHub 仓库",
                        value = "TARDIS-coder/Frostune",
                        onClick = { openInBrowser(context, GITHUB_URL) },
                    )
                    AboutLine("开源协议", "GPL-3.0")
                }
                Spacer(Modifier.height(14.dp))
                AboutCard("灵感与来源", modifier = Modifier.enterAnimation(6, ready = arrived)) {
                    AboutLine("EchoMusic 桌面端", "hoowhoami/EchoMusic · GPL-3.0")
                    AboutLine("接口协议参考", "MakcRe/KuGouMusicApi · MIT")
                    AboutLine("播放内核", "AndroidX Media3 / ExoPlayer")
                }
                Spacer(Modifier.height(14.dp))
                AboutCard("开源组件", modifier = Modifier.enterAnimation(7, ready = arrived)) {
                    AboutLine("界面", "Jetpack Compose · Material 3")
                    AboutLine("液态玻璃", "Kyant0/AndroidLiquidGlass · Apache-2.0")
                    AboutLine("网络", "OkHttp · org.json")
                    AboutLine("图片", "Coil")
                    AboutLine("测试", "JUnit 4")
                }
                Spacer(Modifier.height(14.dp))
                AboutCard("免责声明", modifier = Modifier.enterAnimation(8, ready = arrived)) {
                    Text(
                        text = "Frostune 是非官方的个人学习项目，与酷狗音乐官方无任何关联。" +
                            "所有歌曲、歌词、评论等内容与版权均归酷狗音乐及其权利人所有，本应用不存储、不传播任何音频文件，" +
                            "仅调用公开接口进行播放与展示。请勿用于商业用途；如相关方认为内容不当，请联系删除。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Made with ♥ for music",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.enterAnimation(9, ready = arrived),
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

/**
 * 关于页的入场动画：第 [index] 个元素延迟 `index * 70ms` 后淡入 + 上滑，
 * 只改 `graphicsLayer` 的 alpha / translationY，不触发布局，滚动位置不受影响。
 * [ready] 为 false 时保持 alpha 0、不启动（等图标启动动画到位后再开始交错）。
 */
@Composable
private fun Modifier.enterAnimation(
    index: Int,
    ready: Boolean = true,
    distanceDp: Int = 18,
): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index, ready) {
        if (!ready) return@LaunchedEffect
        delay(index * 70L)
        progress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * distanceDp.dp.toPx()
    }
}

@Composable
private fun AboutCard(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GlassPanel(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** 打开外部浏览器（没装浏览器时静默忽略，不让关于页崩掉）。 */
private fun openInBrowser(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

/** 可点击的一行：右侧值用主题色 + 箭头，点击执行 [onClick]。 */
@Composable
private fun AboutLink(label: String, value: String, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .focusRing(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }
}
