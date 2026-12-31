package com.echomusic.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.AsyncState
import com.echomusic.android.core.Format
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.RankBoard
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassSceneScaffold
import com.echomusic.android.ui.components.LocalBottomContentInset
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.PageTopBar
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.LocalAnime

@Composable
fun RankListScreen(
    onBack: () -> Unit,
    onOpenRank: (PlaylistSource) -> Unit,
    showBack: Boolean = true,
) {
    val repo = (androidx.compose.ui.platform.LocalContext.current.applicationContext as EchoApp).container.repo
    val anime = LocalAnime.current
    var state by remember { mutableStateOf<AsyncState<List<RankBoard>>>(AsyncState.Loading) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        state = AsyncState.Loading
        state = try {
            AsyncState.Ready(repo.rankBoards())
        } catch (e: Exception) {
            AsyncState.Failed(Format.friendlyMessage(e))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (showBack) Modifier.statusBarsPadding() else Modifier),
    ) {
        // 榜单卡片铺到顶栏下面，顶栏玻璃直接采样封面列表
        GlassSceneScaffold(
            overlay = {
                PageTopBar(
                    title = "排行榜",
                    onBack = if (showBack) onBack else null,
                    backIcon = Icons.Rounded.ChevronLeft,
                )
            },
            content = {
                when (val s = state) {
                    AsyncState.Loading -> LoadingBox("正在获取榜单…")
                    is AsyncState.Failed -> ErrorBox(s.message) { attempt++ }
                    is AsyncState.Ready -> {
                        if (s.data.isEmpty()) {
                            LoadingBox("暂无榜单")
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                LazyVerticalGrid(
                            columns = GridCells.Fixed(if (anime) 2 else 3),
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = LocalPageTopInset.current + 6.dp,
                                bottom = 28.dp + LocalBottomContentInset.current,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(if (anime) 14.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (anime) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    AnimeRankBanner()
                                }
                            }
                            items(s.data, key = { it.rankId }) { rank ->
                                val cardShape = RoundedCornerShape(if (anime) 24.dp else 18.dp)
                                Column(
                                    modifier = Modifier
                                        .clip(cardShape)
                                        .clickable { onOpenRank(PlaylistSource.Rank(rank.rankId, rank.name, rank.cover, rank.update)) },
                                ) {
                                    CoverImage(
                                        url = rank.coverUrl,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                        shape = cardShape,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = rank.name,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (rank.update.isNotBlank()) {
                                        Text(
                                            text = rank.update,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun AnimeRankBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(AnimeTheme.BluePale, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                ),
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(start = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "今天也来听榜",
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.Ink,
                    ),
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "白猫日和 · 跟着榜单一起听",
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 11.sp,
                        color = AnimeTheme.InkSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Image(
                painter = painterResource(R.drawable.anime_blonde_cat),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(112.dp)
                    .fillMaxHeight()
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
        }
    }
}
