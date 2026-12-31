package com.echomusic.android

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.imageLoader
import coil.request.ImageRequest
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.MainFeed
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Session
import com.echomusic.android.data.ThemeMode
import com.echomusic.android.data.mainFeedCoverUrls
import com.echomusic.android.ui.AppRoot
import com.echomusic.android.ui.AppThemeSignature
import com.echomusic.android.ui.SplashOverlay
import com.echomusic.android.ui.ThemeSwitchOverlay
import com.echomusic.android.ui.theme.EchoTheme
import com.echomusic.android.ui.theme.resolveDarkTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** 启动动画是否已经播过（进程级，旋转屏幕 / Activity 重建不再重播）。 */
private var splashShown = false

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val themeMode by Session.themeModeFlow.collectAsStateWithLifecycle()
            val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
            val themeColor by Session.themeColorFlow.collectAsStateWithLifecycle()
            val winter = appTheme == AppTheme.WINTER
            val anime = appTheme == AppTheme.ANIME
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val effectiveDark = resolveDarkTheme(darkTheme, themeColor, winter, anime)
            val themeSignature = AppThemeSignature(appTheme, themeColor, effectiveDark)
            val view = LocalView.current
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !effectiveDark
                    isAppearanceLightNavigationBars = !effectiveDark
                }
            }
            EchoTheme(darkTheme = effectiveDark, color = themeColor, winter = winter, anime = anime) {
                // 2.1.1 启动动画：每次冷启动播一次（同进程内旋转屏幕不重播），播完自动淡出露出主界面。
                // 先只组合启动页，等动画快进入淡出时再组合主界面：避免首帧的主界面玻璃 / 图片 / 网络初始化
                // 与启动动画抢主线程造成卡顿；启动页会在 2.92s 的淡出起点等主界面完成首次布局后再继续淡出。
                val startWithSplash = remember { !splashShown }
                var splash by remember { mutableStateOf(startWithSplash) }
                var showContent by remember { mutableStateOf(!startWithSplash) }
                var contentLaidOut by remember { mutableStateOf(!startWithSplash) }
                var contentReady by remember { mutableStateOf(!startWithSplash) }
                // 启动动画一开播就同时静默预热首页：首页聚合数据 + 已登录账号资料并发，
                // 首页数据返回后在后台预取封面图。失败不打扰用户，交给首页 / 账号页原有逻辑重试。
                LaunchedEffect(startWithSplash) {
                    if (!startWithSplash) return@LaunchedEffect
                    prefetchStartupData(context.applicationContext as EchoApp)
                }
                LaunchedEffect(contentLaidOut) {
                    if (contentLaidOut && !contentReady) {
                        // 等主界面完成首次布局后的下一帧再允许启动页淡出，确保首帧绘制也已提交。
                        withFrameNanos { }
                        contentReady = true
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (showContent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned {
                                    if (!contentLaidOut) contentLaidOut = true
                                },
                        ) {
                            AppRoot()
                        }
                    }
                    if (splash) {
                        SplashOverlay(
                            contentReady = contentReady,
                            onFadeReady = { showContent = true },
                            onFinished = {
                                splash = false
                                splashShown = true
                            },
                        )
                    }
                    // 主题切换过渡：不重建主界面，只用旧主题底色 + 小徽章淡出，避免重复组合 AppRoot。
                    ThemeSwitchOverlay(signature = themeSignature)
                }
            }
        }
        requestNotificationPermissionIfNeeded()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
    }
}

/**
 * 启动页播放期间的静默预热。
 *
 * - [MusicRepository.mainFeed] 自带 5 分钟内存缓存，首页稍后读取同一份缓存；
 * - [MusicRepository.syncProfileOnce] 与 [AppRoot] 共用去重逻辑，不会重复拉账号资料；
 * - 首页数据返回后顺带把封面图交给 Coil 预取，减少首页出现时的空白封面。
 */
private suspend fun prefetchStartupData(app: EchoApp) {
    val repo = app.container.repo
    coroutineScope {
        val feedDeferred = async {
            try {
                repo.mainFeed()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 网络失败时首页仍会按其原有逻辑展示重试 / 加载态
                null
            }
        }
        val profileDeferred = async {
            try {
                repo.syncProfileOnce()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
        }
        val feed = feedDeferred.await()
        if (feed != null) prefetchFeedCovers(app, feed)
        profileDeferred.await()
    }
}

/** 把首页聚合数据中的封面 URL 交给 Coil 预取（不阻塞启动页动画）。 */
private fun prefetchFeedCovers(app: EchoApp, feed: MainFeed) {
    val loader = app.imageLoader
    mainFeedCoverUrls(feed).forEach { url ->
        loader.enqueue(
            ImageRequest.Builder(app)
                .data(url)
                .build(),
        )
    }
}
