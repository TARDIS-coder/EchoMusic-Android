package com.echomusic.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echomusic.android.ui.theme.AnimeTheme

/**
 * 白猫日和的插画卡：奶白相片框 + 细雾蓝描边 + 柔和投影，保留原图背景。
 *
 * 调用方负责给出尺寸；透明立绘建议 [ContentScale.Fit] + [AnimeTheme.Paper] 背景，
 * 整幅插画可用 [ContentScale.Crop]。
 */
@Composable
fun AnimeArtCard(
    @DrawableRes art: Int,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    backgroundColor: Color = AnimeTheme.Paper,
    frame: Dp = 6.dp,
    shape: Shape = RoundedCornerShape(26.dp),
    showPaw: Boolean = true,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .shadow(10.dp, shape, clip = false, ambientColor = AnimeTheme.Shadow, spotColor = AnimeTheme.Shadow)
            .background(AnimeTheme.Card, shape)
            .border(1.dp, AnimeTheme.Line, shape)
            .padding(frame),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(backgroundColor),
        ) {
            Image(
                painter = painterResource(art),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
            overlay()
        }
        if (showPaw) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(26.dp)
                    .shadow(3.dp, CircleShape, clip = false, ambientColor = AnimeTheme.Shadow, spotColor = AnimeTheme.Shadow)
                    .background(AnimeTheme.Card, CircleShape)
                    .border(1.dp, AnimeTheme.Line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = AnimeTheme.BlueDeep,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
