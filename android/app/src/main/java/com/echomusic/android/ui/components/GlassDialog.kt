package com.echomusic.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.glassBackground

/**
 * 统一的玻璃弹窗（替代此前各自直接用的 Material3 `AlertDialog`）。
 *
 * 窗口本体走全局玻璃材质（磨砂 / 液态随「界面质感」）：磨砂下是半透明底 + 顶高光 + 渐变亮边，
 * 液态下折射 [GlassWindow] 提供的灰阶底 + 主题色轻染柔光，tint / 亮边 / 辉光也跟随所选主题色。
 *
 * 参数与 AlertDialog 对齐（title / text / confirmButton / dismissButton），便于直接替换。
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val g = LocalGlassColors.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassWindow {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 26.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .glassBackground(RoundedCornerShape(28.dp), strong = true, elevation = 22.dp)
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                ) {
                    if (title != null) {
                        CompositionLocalProvider(LocalContentColor provides g.ink) {
                            ProvideTextStyle(
                                MaterialTheme.typography.headlineSmall.copy(
                                    color = g.ink,
                                ),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (LocalWinter.current) {
                                        WinterMark(size = 17.dp, strokeWidth = 1.4.dp)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    if (LocalAnime.current) {
                                        Icon(
                                            imageVector = Icons.Rounded.Pets,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    title()
                                }
                            }
                        }
                    }
                    if (text != null) {
                        if (title != null) Spacer(Modifier.height(10.dp))
                        CompositionLocalProvider(LocalContentColor provides g.inkSecondary) {
                            ProvideTextStyle(
                                MaterialTheme.typography.bodyMedium.copy(color = g.inkSecondary),
                            ) { text() }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (dismissButton != null) dismissButton()
                        confirmButton()
                    }
                }
            }
        }
    }
}
