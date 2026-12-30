package com.echomusic.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.echomusic.android.EchoApp
import com.echomusic.android.core.AsyncState
import com.echomusic.android.core.Format
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.RankBoard
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.PageTopBar

@Composable
fun RankListScreen(
    onBack: () -> Unit,
    onOpenRank: (PlaylistSource) -> Unit,
    showBack: Boolean = true,
) {
    val repo = (androidx.compose.ui.platform.LocalContext.current.applicationContext as EchoApp).container.repo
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PageTopBar(
            title = "排行榜",
            onBack = if (showBack) onBack else null,
            backIcon = Icons.Rounded.ChevronLeft,
        )

        when (val s = state) {
            AsyncState.Loading -> LoadingBox("正在获取榜单…")
            is AsyncState.Failed -> ErrorBox(s.message) { attempt++ }
            is AsyncState.Ready -> {
                if (s.data.isEmpty()) {
                    LoadingBox("暂无榜单")
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(s.data, key = { it.rankId }) { rank ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenRank(PlaylistSource.Rank(rank.rankId, rank.name, rank.cover, rank.update)) },
                                ) {
                                    CoverImage(
                                        url = rank.coverUrl,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                        shape = RoundedCornerShape(18.dp),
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
    }
}
