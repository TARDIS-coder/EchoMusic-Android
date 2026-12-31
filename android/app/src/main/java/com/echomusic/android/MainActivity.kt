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
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.Session
import com.echomusic.android.data.ThemeMode
import com.echomusic.android.ui.AppRoot
import com.echomusic.android.ui.SplashOverlay
import com.echomusic.android.ui.theme.EchoTheme
import com.echomusic.android.ui.theme.resolveDarkTheme

/** 启动动画是否已经播过（进程级，旋转屏幕 / Activity 重建不再重播）。 */
private var splashShown = false

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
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
