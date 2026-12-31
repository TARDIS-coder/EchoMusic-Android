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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
            val themeColor by Session.themeColorFlow.collectAsStateWithLifecycle()
            val winter = themeMode == ThemeMode.WINTER
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.WINTER -> false
                ThemeMode.DARK -> true
            }
            val effectiveDark = resolveDarkTheme(darkTheme, themeColor, winter)
            val view = LocalView.current
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !effectiveDark
                    isAppearanceLightNavigationBars = !effectiveDark
                }
            }
            EchoTheme(darkTheme = effectiveDark, color = themeColor, winter = winter) {
                // 2.1.1 启动动画：每次冷启动播一次（同进程内旋转屏幕不重播），播完自动淡出露出主界面
                var splash by remember { mutableStateOf(!splashShown) }
                Box(modifier = Modifier.fillMaxSize()) {
                    AppRoot()
                    if (splash) {
                        SplashOverlay(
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
