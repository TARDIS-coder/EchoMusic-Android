package com.echomusic.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.R
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.ThemeColor
import com.echomusic.android.data.ThemeColorGroup
import com.echomusic.android.ui.components.WinterMark
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.GlassTokens
import com.echomusic.android.ui.theme.WinterTheme
import com.echomusic.android.ui.theme.glassSeed
import com.echomusic.android.ui.theme.seed
import kotlinx.coroutines.delay

/** 主题切换动画的判断依据：应用主题、普通主题色与最终明暗。 */
data class AppThemeSignature(
    val appTheme: AppTheme,
    val color: ThemeColor,
    val dark: Boolean,
)

/**
 * 全应用主题切换的过渡层。
 *
 * 当 [signature] 变化时，用旧主题的渐变背景铺满一帧并淡出（480ms），中间显示旧主题的小徽章与名称，
 * 让新主题的界面从旧主题的底色里浮现出来。首次进入应用不触发；只改变非视觉状态也不会触发。
 * 它不复制主界面、不引入第二个导航树，因此不会重复组合播放器或页面副作用。
 */
@Composable
fun ThemeSwitchOverlay(
    signature: AppThemeSignature,
    modifier: Modifier = Modifier,
) {
    var previous by remember { mutableStateOf(signature) }
    var veil by remember { mutableStateOf<AppThemeSignature?>(null) }
    val fade = remember { Animatable(0f) }

    LaunchedEffect(signature) {
        if (signature != previous) {
            veil = previous
            previous = signature
            fade.snapTo(1f)
            // 先停留 260ms 让旧主题徽章与名称看清，再在 900ms 内淡出（总计约 1.16 秒）。
            delay(260)
            fade.animateTo(0f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
            veil = null
        } else {
            previous = signature
        }
    }

    veil?.let { old ->
        val colors = themeVeilColors(old)
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fade.value }
                .background(Brush.verticalGradient(colors)),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        val p = fade.value
                        scaleX = 1.08f - 0.08f * p
                        scaleY = 1.08f - 0.08f * p
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.86f))
                    .border(1.dp, Color.White.copy(alpha = 0.70f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 28.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (old.appTheme) {
                    AppTheme.ANIME -> Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = AnimeTheme.BlueDeep,
                        modifier = Modifier.size(38.dp),
                    )
                    AppTheme.WINTER -> WinterMark(
                        size = 38.dp,
                        color = WinterTheme.Primary,
                        strokeWidth = 1.6.dp,
                    )
                    AppTheme.DEFAULT -> Image(
                        painter = painterResource(R.drawable.ic_launcher_full),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(CircleShape),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${old.appTheme.label}主题",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AnimeTheme.Ink),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "正在切换主题",
                    style = TextStyle(fontSize = 9.5.sp, color = AnimeTheme.InkSecondary),
                )
            }
        }
    }
}

/** 旧主题的底色：默认主题按当时的主题色 / 明暗推导，应用主题读取各自的固定渐变。 */
private fun themeVeilColors(signature: AppThemeSignature): List<Color> = when (signature.appTheme) {
    AppTheme.ANIME -> AnimeTheme.Gradient
    AppTheme.WINTER -> WinterTheme.glass().gradient
    AppTheme.DEFAULT -> {
        val glass = when (signature.color.group) {
            ThemeColorGroup.SOLID -> GlassTokens.forSolid(signature.color.seed, signature.dark)
            ThemeColorGroup.GRADIENT -> GlassTokens.forTheme(signature.color.glassSeed, signature.dark)
        }
        glass.gradient
    }
}
