package com.echomusic.android.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.data.Comment
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.ui.components.EmptyBox
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.LoadingBox
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.GlassTextField
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.LocalAnime

/** 某条评论展开后的楼中楼状态。 */
private data class ReplyState(
    val items: List<Comment> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val expanded: Boolean = false,
    val error: String? = null,
)

/** 歌曲评论页：分页读取评论、展开楼中楼回复、发表评论/回复、图片大图预览。 */
@Composable
fun CommentsScreen(song: Song, onBack: () -> Unit) {
    val context = LocalContext.current
    val anime = LocalAnime.current
    val repo = (context.applicationContext as EchoApp).container.repo
    val session by Session.info.collectAsStateWithLifecycle()
    var comments by remember { mutableStateOf(listOf<Comment>()) }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    var resourceId by remember { mutableStateOf("") }
    var resourceName by remember { mutableStateOf("") }
    var replies by remember { mutableStateOf(mapOf<String, ReplyState>()) }
    var input by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<Comment?>(null) }
    var sending by remember { mutableStateOf(false) }
    var previewUrl by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    LaunchedEffect(song.id, attempt) {
        loading = true
        error = null
        comments = emptyList()
        replies = emptyMap()
        total = 0
        page = 0
        hasMore = false
        runCatching { repo.comments(song, 1) }
            .onSuccess {
                comments = it.comments
                total = it.total
                page = it.page
                hasMore = it.hasMore
                resourceId = it.resourceId
                resourceName = it.resourceName
            }
            .onFailure { error = Format.friendlyMessage(it) }
        loading = false
    }

    val loadMore: () -> Unit = {
        if (!loading && !loadingMore && hasMore) {
            loadingMore = true
            scope.launch {
                runCatching { repo.comments(song, page + 1) }
                    .onSuccess { res ->
                        comments = (comments + res.comments).distinctBy { it.id }
                        total = res.total
                        page = res.page
                        hasMore = res.hasMore
                        if (resourceId.isEmpty()) resourceId = res.resourceId
                        if (resourceName.isEmpty()) resourceName = res.resourceName
                    }
                loadingMore = false
            }
        }
    }

    fun loadReplies(comment: Comment, nextPage: Int) {
        val current = replies[comment.id] ?: ReplyState()
        if (current.loading) return
        replies = replies + (comment.id to current.copy(loading = true, error = null, expanded = true))
        scope.launch {
            runCatching { repo.commentReplies(song, comment, nextPage) }
                .onSuccess { res ->
                    val cur = replies[comment.id] ?: ReplyState()
                    replies = replies + (
                        comment.id to cur.copy(
                            items = (cur.items + res.comments).distinctBy { it.id },
                            page = res.page,
                            hasMore = res.hasMore,
                            loading = false,
                        )
                        )
                }
                .onFailure { e ->
                    val cur = replies[comment.id] ?: ReplyState()
                    replies = replies + (comment.id to cur.copy(loading = false, error = Format.friendlyMessage(e)))
                }
        }
    }

    fun toggleReplies(comment: Comment) {
        val current = replies[comment.id]
        if (current?.expanded == true) {
            replies = replies + (comment.id to current.copy(expanded = false))
        } else {
            loadReplies(comment, nextPage = (current?.page ?: 0) + 1)
        }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        if (!session.loggedIn) {
            toast("请先登录酷狗账号（「我的」→ 扫码登录）")
            return
        }
        if (resourceId.isEmpty()) {
            toast("评论资源还没加载好，稍后再试")
            return
        }
        sending = true
        val target = replyTarget
        scope.launch {
            runCatching {
                if (target == null) {
                    repo.sendComment(song, resourceId, resourceName, text)
                } else {
                    repo.sendReply(song, resourceId, resourceName, target, text)
                }
            }.onSuccess {
                toast(if (target == null) "评论已发送" else "回复已发送")
                input = ""
                replyTarget = null
                runCatching { repo.comments(song, 1) }.onSuccess { p ->
                    comments = p.comments
                    total = p.total
                    page = p.page
                    hasMore = p.hasMore
                    if (p.resourceId.isNotEmpty()) resourceId = p.resourceId
                    if (p.resourceName.isNotEmpty()) resourceName = p.resourceName
                }
                if (target != null) {
                    replies = replies - target.id
                }
            }.onFailure { toast(Format.friendlyMessage(it)) }
            sending = false
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(listState, hasMore, loadingMore, loading) {
        if (!hasMore || loading) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last ->
                if (last >= comments.size - 3) loadMore()
            }
    }

    GlassPage(
        title = "评论${if (total > 0) " · $total" else ""}",
        subtitle = "${song.name} · ${song.singer}",
        onBack = onBack,
        modifier = Modifier.imePadding(),
    ) {
            when {
                loading -> LoadingBox("正在加载评论…", modifier = Modifier.weight(1f))
                error != null && comments.isEmpty() -> ErrorBox(
                    message = error.orEmpty(),
                    modifier = Modifier.weight(1f),
                ) { attempt++ }
                comments.isEmpty() -> EmptyBox("这首歌还没有评论", modifier = Modifier.weight(1f))
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        top = LocalPageTopInset.current + 4.dp,
                        bottom = 16.dp,
                    ),
                ) {
                    if (anime) {
                        item(key = "anime-comments-quote") {
                            AnimeQuoteCard(
                                art = R.drawable.anime_grey_bow,
                                quote = "把想说的话写在这里，也许下一个人也在听同一首歌。",
                                speaker = "白猫日和 · 评论小站",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    items(comments, key = { it.id }) { comment ->
                        val state = replies[comment.id]
                        if (LocalAnime.current) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .glassBackground(RoundedCornerShape(20.dp), light = true, elevation = 4.dp),
                            ) {
                                CommentItem(
                                    comment = comment,
                                    replyState = state,
                                    onToggleReplies = { toggleReplies(comment) },
                                    onReply = { replyTarget = comment },
                                    onOpenImage = { previewUrl = it },
                                    onLoadMoreReplies = {
                                        loadReplies(comment, (state?.page ?: 0) + 1)
                                    },
                                )
                            }
                        } else {
                            CommentItem(
                                comment = comment,
                                replyState = state,
                                onToggleReplies = { toggleReplies(comment) },
                                onReply = { replyTarget = comment },
                                onOpenImage = { previewUrl = it },
                                onLoadMoreReplies = {
                                    loadReplies(comment, (state?.page ?: 0) + 1)
                                },
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                loadingMore -> CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                hasMore -> TextButton(onClick = loadMore) { Text("加载更多评论") }
                                else -> Text(
                                    text = "已经到底啦",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            CommentInputBar(
                text = input,
                onText = { input = it },
                replyTarget = replyTarget,
                onCancelReply = { replyTarget = null },
                sending = sending,
                loggedIn = session.loggedIn,
                onSend = { send() },
            )
    }

    previewUrl?.let { url ->
        Dialog(onDismissRequest = { previewUrl = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { previewUrl = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "评论图片",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBackground(RoundedCornerShape(14.dp), strong = true),
                )
            }
        }
    }
}

@Composable
private fun CommentInputBar(
    text: String,
    onText: (String) -> Unit,
    replyTarget: Comment?,
    onCancelReply: () -> Unit,
    sending: Boolean,
    loggedIn: Boolean,
    onSend: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassBackground(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), elevation = 10.dp)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
            if (replyTarget != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "回复 @${replyTarget.userName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onCancelReply) { Text("取消") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
            GlassTextField(
                value = text,
                onValueChange = onText,
                modifier = Modifier.weight(1f),
                useGlass = false,
                    placeholder = {
                        Text(
                            text = if (loggedIn) "说点什么…" else "登录后可发表评论",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                )
                IconButton(onClick = onSend, enabled = text.isNotBlank() && !sending) {
                    if (sending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "发送",
                            tint = if (text.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
}

@Composable
private fun CommentItem(
    comment: Comment,
    replyState: ReplyState?,
    onToggleReplies: () -> Unit,
    onReply: () -> Unit,
    onOpenImage: (String) -> Unit,
    onLoadMoreReplies: () -> Unit,
    isReply: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        AsyncImage(
            model = comment.userPic,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(if (isReply) 28.dp else 36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.userName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = comment.time.take(10),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            if (comment.replyTo.isNotBlank()) {
                Text(
                    text = "回复 @${comment.replyTo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                )
            }
            if (comment.content.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = comment.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (comment.images.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    comment.images.take(3).forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onOpenImage(url) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (comment.location.isNotBlank()) {
                    Text(
                        text = comment.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!isReply) {
                    Text(
                        text = "回复",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onReply() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                if (comment.replyCount > 0 && !isReply) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleReplies() }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (replyState?.expanded == true) "收起回复" else "${comment.replyCount} 条回复",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                if (comment.likeCount > 0) {
                    Icon(
                        Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = Format.count(comment.likeCount.toLong()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (replyState?.expanded == true) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBackground(RoundedCornerShape(12.dp), light = true, elevation = 4.dp)
                        .padding(vertical = 2.dp),
                ) {
                    replyState.items.forEach { reply ->
                        CommentItem(
                            comment = reply,
                            replyState = null,
                            onToggleReplies = {},
                            onReply = { onReply() },
                            onOpenImage = onOpenImage,
                            onLoadMoreReplies = {},
                            isReply = true,
                        )
                    }
                    when {
                        replyState.loading -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        replyState.error != null -> Text(
                            text = "回复加载失败：${replyState.error}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp),
                        )
                        replyState.hasMore -> TextButton(
                            onClick = onLoadMoreReplies,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        ) { Text("查看更多回复") }
                        replyState.items.isEmpty() -> Text(
                            text = "暂无回复",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}
