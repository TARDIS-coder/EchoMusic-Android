package com.echomusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.glassBackground

/**
 * 模态底部面板的统一外壳（2.0.3）：播放队列 / 音频增强 / 音量 / 歌词选项共用，
 * 取代此前各自直接用的 `ModalBottomSheet(containerColor = glassBgStrong)`（那只是一层半透明纯色，
 * 与全局玻璃卡片长得不一样）。
 *
 * 现在的做法：
 * - 系统 sheet 容器完全透明（只留圆角裁切与拖拽 / 滑出动画），内容区自己画玻璃：
 *   顶部两角 30dp 圆角 + `glassBackground(strong = true, elevation = 22)` —— 磨砂玻璃下是半透明白底 +
 *   顶高光 + 白描边；液态玻璃模式下走与全局卡片同一套 backdrop 折射 / 超光学着色器；
 * - 外层套 [GlassWindow]（灰阶底 + 很淡的主题色柔光当折射源），
 *   这样在独立窗口里也能折射并跟随主题色；
 * - 顶部一根玻璃化的拖拽指示条，底部按系统导航栏留白。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val g = LocalGlassColors.current
    val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = Color.Transparent,
        contentColor = g.ink,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.30f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        GlassWindow {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .glassBackground(sheetShape, strong = true, elevation = 22.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (LocalWinter.current) {
                        WinterMark(size = 15.dp, color = g.inkSecondary.copy(alpha = 0.65f))
                    } else if (LocalAnime.current) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = g.inkSecondary.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(g.inkSecondary.copy(alpha = 0.35f)),
                        )
                    }
                }
                content()
            }
        }
    }
}
