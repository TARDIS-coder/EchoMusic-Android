package com.echomusic.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.R
import com.echomusic.android.core.UpdateInfo
import com.echomusic.android.ui.components.AnimeMiniTag
import com.echomusic.android.ui.components.AnimeTitleFont
import com.echomusic.android.ui.theme.AnimeTheme
import java.util.Locale

/**
 * 白猫日和的版本档案卡（当前版本 / 已是最新 / 撕页前的旧海报共用）。
 *
 * 和通用版的深色「版本档案卡」不同：奶白渐变纸底 + 灰白裙角色插画 + 墨色衬线版本号，
 * 卡面保持完全不透明，撕页时不会透出下方的新版本卡。
 */
@Composable
internal fun AnimePosterFace(
    versionName: String,
    versionCode: Int,
    hint: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AnimeTheme.BluePale, AnimeTheme.Paper, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                ),
            ),
    ) {
        // 角色主视觉：占据卡片上半部，下沿用奶白渐隐融进纸底
        Image(
            painter = painterResource(R.drawable.anime_grey_white_dress),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.66f)
                .align(Alignment.TopCenter),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to AnimeTheme.Paper.copy(alpha = 0f),
                        0.32f to AnimeTheme.Paper.copy(alpha = 0.05f),
                        0.50f to AnimeTheme.Paper.copy(alpha = 0.68f),
                        0.62f to AnimeTheme.Paper,
                        1f to AnimeTheme.Paper,
                    ),
                ),
        )
        // 左上品牌
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(18.dp)
                .clip(RoundedCornerShape(50))
                .background(AnimeTheme.Card.copy(alpha = 0.84f))
                .border(1.dp, AnimeTheme.Line.copy(alpha = 0.75f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(AnimeTheme.Card)
                    .border(1.dp, AnimeTheme.Line, CircleShape),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_full),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "Frostune",
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.Ink,
                        letterSpacing = 1.1.sp,
                    ),
                )
                Text(
                    text = "白猫日和 · 版本档案",
                    style = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                        color = AnimeTheme.BlueDeep,
                        letterSpacing = 0.9.sp,
                    ),
                )
            }
        }
        AnimeMiniTag(
            text = "CURRENT BUILD",
            modifier = Modifier.align(Alignment.TopEnd).padding(18.dp),
            background = AnimeTheme.Card.copy(alpha = 0.88f),
            contentColor = AnimeTheme.BlueDeep,
        )
        // 下半部：版本号 + 爪印弧线 + 版本码 + 提示
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = AnimeTheme.BlueDeep,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "WHITE CAT DAYS · VERSION",
                    style = TextStyle(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.BlueDeep,
                        letterSpacing = 1.15.sp,
                    ),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "v",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.InkSecondary,
                    ),
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = versionName,
                    style = TextStyle(
                        fontFamily = AnimeTitleFont,
                        fontSize = versionNameFontSize(versionName),
                        lineHeight = 50.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.Ink,
                        letterSpacing = (-0.6).sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Canvas(modifier = Modifier.size(width = 84.dp, height = 14.dp)) {
                val path = Path().apply {
                    moveTo(3f, 2f)
                    quadraticTo(size.width * 0.5f, size.height * 1.35f, size.width - 3f, 2f)
                }
                drawPath(
                    path = path,
                    color = AnimeTheme.Blue.copy(alpha = 0.9f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "versionCode $versionCode",
                style = TextStyle(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AnimeTheme.InkSecondary,
                    letterSpacing = 0.4.sp,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AnimeTheme.Card)
                    .border(1.dp, AnimeTheme.Line, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = hint,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AnimeTheme.BlueDark,
                    ),
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "白猫日和 · 今天也要好好听歌",
                style = TextStyle(fontSize = 8.5.sp, color = AnimeTheme.InkFaint),
            )
        }
    }
}

/**
 * 白猫日和的「发现新版本」卡片，尺寸与旧海报一致，撕开后原地露出。
 * 奶白纸底 + 蓝发猫耳立绘 + 衬线大版本号，和当前版本档案卡是一对。
 */
@Composable
internal fun AnimeUpdateHero(
    info: UpdateInfo,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(AnimeTheme.BluePale, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                ),
            )
            .border(1.dp, AnimeTheme.Card.copy(alpha = 0.9f), shape),
    ) {
        // 右下角色插画
        Image(
            painter = painterResource(R.drawable.anime_blue_neko),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.80f)
                .fillMaxHeight(0.86f),
        )
        // 左侧奶白渐隐，保证文字与版本号清晰
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to AnimeTheme.Paper.copy(alpha = 0.98f),
                        0.40f to AnimeTheme.Paper.copy(alpha = 0.94f),
                        0.66f to AnimeTheme.Paper.copy(alpha = 0.38f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        // 左上：发现新版本
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(24.dp).background(AnimeTheme.BlueDeep, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "发现新版本",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = AnimeTheme.InkSecondary,
                    ),
                )
                Text(
                    text = "WHITE CAT DAYS · NEW RELEASE",
                    style = TextStyle(
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.BlueDeep,
                        letterSpacing = 0.9.sp,
                    ),
                )
            }
        }
        AnimeMiniTag(
            text = "NEW",
            modifier = Modifier.align(Alignment.TopEnd).padding(20.dp),
            background = AnimeTheme.Pink.copy(alpha = 0.94f),
            contentColor = Color.White,
        )
        // 中部版本号
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.62f)
                .padding(start = 20.dp, end = 18.dp),
        ) {
            Text(
                text = "Frostune",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AnimeTheme.InkSecondary,
                ),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = info.versionName.ifBlank { "v${info.versionCode}" },
                style = TextStyle(
                    fontFamily = AnimeTitleFont,
                    fontSize = versionNameFontSize(info.versionName.ifBlank { "v${info.versionCode}" }),
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = AnimeTheme.Ink,
                    letterSpacing = (-0.5).sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(AnimeTheme.Blue, AnimeTheme.Lavender, AnimeTheme.Pink),
                        ),
                    ),
            )
        }
        // 底部：元信息 + 就绪提示
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 18.dp, bottom = 18.dp),
        ) {
            Row {
                val meta = buildList {
                    if (info.publishedAt.isNotBlank()) add(info.publishedAt)
                    animeSizeText(info.sizeBytes)?.let { add(it) }
                    add("code ${info.versionCode}")
                }
                meta.forEach { line ->
                    Text(
                        text = line,
                        style = TextStyle(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = AnimeTheme.BlueDark,
                        ),
                        maxLines = 1,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AnimeTheme.Card.copy(alpha = 0.86f))
                            .border(1.dp, AnimeTheme.Line.copy(alpha = 0.8f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "新版本已就绪",
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AnimeTheme.InkSecondary,
                    ),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(AnimeTheme.Card.copy(alpha = 0.92f))
                        .border(1.dp, AnimeTheme.Line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = AnimeTheme.BlueDeep,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

/** 版本号越长字号越小，避免调试版 `2.2.0-test-19` 这类版本号在卡片上溢出。 */
private fun versionNameFontSize(versionName: String) =
    (50f - (versionName.length - 5).coerceAtLeast(0) * 3.2f).coerceAtLeast(20f).sp

private fun animeSizeText(bytes: Long): String? {
    if (bytes <= 0L) return null
    return String.format(Locale.US, "%.2f MB", bytes / 1048576.0)
}
