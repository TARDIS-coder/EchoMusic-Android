package com.echomusic.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.EchoApp
import com.echomusic.android.data.AlbumInfo
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.AppStyle
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.MiniPlayer
import com.echomusic.android.ui.components.AnimeMiniPlayer
import com.echomusic.android.ui.components.AnimeNavBar
import com.echomusic.android.ui.components.WinterMiniPlayer
import com.echomusic.android.ui.components.WinterNavBar
import com.echomusic.android.ui.components.LocalBottomContentInset
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.GlassBackdrop
import com.echomusic.android.ui.theme.GlassTokens
import com.echomusic.android.ui.theme.LocalBackdrop
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalGlassStyle
import com.echomusic.android.ui.theme.glass
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.echomusic.android.ui.components.LiquidNavBar
import com.echomusic.android.ui.components.Snowfall
import com.echomusic.android.data.NavBarStyle
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import android.os.Build

enum class Tab(val label: String, val icon: ImageVector) {
    Home("首页", Icons.Rounded.Home),
    Rank("榜单", Icons.Rounded.Leaderboard),
    Search("搜索", Icons.Rounded.Search),
    Like("收藏", Icons.Rounded.FavoriteBorder),
    Mine("我的", Icons.Rounded.Person),
}

sealed interface Route {
    data object Main : Route
    data object RankList : Route
    data class Playlist(val source: PlaylistSource) : Route
    data object Player : Route
    data class Comments(val song: Song) : Route
    data class SongDetail(val song: Song) : Route
    data class Artist(val info: ArtistInfo) : Route
    data class Album(val info: AlbumInfo) : Route
    data object Fm : Route
    data object Cloud : Route
    data object RecentPlay : Route
    data object Account : Route
    data object Settings : Route
    data object About : Route
    data object Timeline : Route
    data object Update : Route
    data object Import : Route
    data object LocalSongs : Route
}

/** 导航栈条目：每个条目带独立 id，页面被压栈后按 id 保存 / 恢复 rememberSaveable 状态。 */
private data class NavEntry(val id: Int, val route: Route)

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as EchoApp).container }
    val playback = container.playback
    val snackbarHostState = remember { SnackbarHostState() }

    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    // 底部 tab 离开组合后仍保留各自的 rememberSaveable 状态（滚动位置等）
    val tabStateHolder = rememberSaveableStateHolder()
    // 每一层页面同样保留自己的 rememberSaveable 状态（设置分类、收藏分段、搜索类型与结果页等）
    val routeStateHolder = rememberSaveableStateHolder()
    var navEntry by remember { mutableStateOf(NavEntry(0, Route.Main)) }
    val backStack = remember { mutableStateListOf<NavEntry>() }
    var nextEntryId by remember { mutableIntStateOf(1) }
    // 页面切换动画方向：push 往后（新页从右滑入），pop 往前（反向）
    var forward by remember { mutableStateOf(true) }

    fun push(r: Route) {
        forward = true
        backStack.add(navEntry)
        navEntry = NavEntry(nextEntryId, r)
        nextEntryId += 1
    }

    fun pop() {
        forward = false
        navEntry = if (backStack.isEmpty()) {
            NavEntry(nextEntryId, Route.Main).also { nextEntryId += 1 }
        } else {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    LaunchedEffect(Unit) {
        playback.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    BackHandler(enabled = backStack.isNotEmpty()) { pop() }

    val appStyle by Session.appStyleFlow.collectAsStateWithLifecycle()
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    val winter = appTheme == AppTheme.WINTER
    val anime = appTheme == AppTheme.ANIME
    val backdrop = rememberLayerBackdrop()
    val effectiveAppStyle = if (appTheme == AppTheme.DEFAULT) appStyle else AppStyle.GLASS

    // 登录后（含冷启动恢复登录态）补拉一次账号资料：扫码登录的返回常常缺头像 / 背景图 / 昵称
    val account by Session.info.collectAsStateWithLifecycle()
    var profileSynced by remember { mutableStateOf(false) }
    LaunchedEffect(account.loggedIn, account.userid) {
        if (account.loggedIn && !profileSynced) {
            profileSynced = true
            // 启动页可能已经在后台同步过资料；syncProfileOnce 会复用同一份结果，避免重复请求。
            container.repo.syncProfileOnce()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 全页面统一背景：渐变 + 三块柔光斑（主题色变化时随之变化）。
        // 这层始终录进 LayerBackdrop：界面质感选液态玻璃时卡片用它做折射源，
        // 底栏选液态玻璃时底栏也从这里取背景（所以两种质感下都要录）。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (anime) Modifier else Modifier.layerBackdrop(backdrop)),
        ) {
            GlassBackdrop(Modifier.fillMaxSize())
        }
        CompositionLocalProvider(
            LocalBackdrop provides if (anime) null else backdrop,
            LocalGlassStyle provides effectiveAppStyle,
        ) {
        AnimatedContent(
            targetState = navEntry,
            transitionSpec = {
                // 页面切换：push 新页从右滑入 + 淡入，旧页微微左移淡出；pop 反向
                val dir = if (forward) 1f else -1f
                (slideInHorizontally(tween(280)) { (it * 0.22f * dir).toInt() } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { (-it * 0.16f * dir).toInt() } + fadeOut(tween(180)))
            },
            label = "route",
        ) { entry ->
            // 压栈页面离开组合后，按条目 id 保存其中的 rememberSaveable 状态；返回时原样恢复
            routeStateHolder.SaveableStateProvider(entry.id) {
            when (val r = entry.route) {
                Route.Main -> MainScaffold(
                    tab = tab,
                    onTab = { tab = it },
                    tabStateHolder = tabStateHolder,
                    playback = playback,
                    onOpenPlaylist = { push(Route.Playlist(it)) },
                    onOpenPlayer = { push(Route.Player) },
                    onOpenSettings = { push(Route.Settings) },
                    onOpenImport = { push(Route.Import) },
                    onOpenLocal = { push(Route.LocalSongs) },
                    onOpenArtist = { push(Route.Artist(it)) },
                    onOpenAlbum = { push(Route.Album(it)) },
                    onOpenFm = { push(Route.Fm) },
                    onOpenCloud = { push(Route.Cloud) },
                    onOpenAbout = { push(Route.About) },
                    onOpenRecent = { push(Route.RecentPlay) },
                    onOpenAccount = { push(Route.Account) },
                    appTheme = appTheme,
                )
                Route.RankList -> RankListScreen(
                    onBack = { pop() },
                    onOpenRank = { push(Route.Playlist(it)) },
                )
                is Route.Playlist -> PlaylistScreen(
                    source = r.source,
                    playback = playback,
                    onBack = { pop() },
                )
                Route.Player -> PlayerScreen(
                    playback = playback,
                    onBack = { pop() },
                    onOpenComments = { push(Route.Comments(it)) },
                    onOpenDetail = { push(Route.SongDetail(it)) },
                    onOpenArtist = { push(Route.Artist(it)) },
                )
                is Route.Comments -> CommentsScreen(
                    song = r.song,
                    onBack = { pop() },
                )
                is Route.SongDetail -> SongDetailScreen(
                    song = r.song,
                    playback = playback,
                    onBack = { pop() },
                    onOpenComments = { push(Route.Comments(r.song)) },
                    onOpenArtist = { push(Route.Artist(it)) },
                    onOpenAlbum = { push(Route.Album(it)) },
                )
                is Route.Artist -> ArtistScreen(
                    artist = r.info,
                    playback = playback,
                    onBack = { pop() },
                    onOpenAlbum = { push(Route.Album(it)) },
                )
                is Route.Album -> AlbumScreen(
                    album = r.info,
                    playback = playback,
                    onBack = { pop() },
                )
                Route.Fm -> FmScreen(
                    playback = playback,
                    onBack = { pop() },
                    onOpenPlayer = { push(Route.Player) },
                )
                Route.Cloud -> CloudScreen(
                    playback = playback,
                    onBack = { pop() },
                )
                Route.RecentPlay -> RecentPlayScreen(
                    playback = playback,
                    onBack = { pop() },
                )
                Route.Account -> AccountScreen(
                    playback = playback,
                    repo = container.repo,
                    onBack = { pop() },
                )
                Route.Settings -> SettingsScreen(
                    playback = playback,
                    onBack = { pop() },
                    onOpenAbout = { push(Route.About) },
                    onOpenImport = { push(Route.Import) },
                    onOpenLocal = { push(Route.LocalSongs) },
                    onOpenUpdate = { push(Route.Update) },
                    onOpenTimeline = { push(Route.Timeline) },
                )
                Route.About -> AboutScreen(
                    onBack = { pop() },
                    onOpenUpdate = { push(Route.Update) },
                )
                Route.Timeline -> TimelineScreen(
                    playback = playback,
                    onBack = { pop() },
                )
                Route.Update -> UpdateScreen(
                    playback = playback,
                    repo = container.repo,
                    onBack = { pop() },
                )
                Route.LocalSongs -> LocalSongsScreen(
                    playback = playback,
                    onBack = { pop() },
                )
                Route.Import -> ImportScreen(
                    onBack = { pop() },
                    onImported = { lp ->
                        push(
                            Route.Playlist(
                                PlaylistSource.Local(lp.id, lp.name, lp.cover, lp.creator),
                            ),
                        )
                    },
                )
            }
            }
        }

        // 冬日主题：全屏飘雪 + 上下冰霜渐隐（只画不挡点击）
        if (winter) {
            Snowfall(Modifier.fillMaxSize())
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 176.dp),
        )
        }
    }
}

@Composable
private fun MainScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    tabStateHolder: SaveableStateHolder,
    playback: PlaybackController,
    onOpenPlaylist: (PlaylistSource) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenLocal: () -> Unit,
    onOpenArtist: (ArtistInfo) -> Unit,
    onOpenAlbum: (AlbumInfo) -> Unit,
    onOpenFm: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenAccount: () -> Unit,
    appTheme: AppTheme,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as EchoApp).container }
    val state by playback.state.collectAsStateWithLifecycle()
    val navBarStyle by Session.navBarStyleFlow.collectAsStateWithLifecycle()
    val backdrop = LocalBackdrop.current
    val anime = appTheme == AppTheme.ANIME
    val winter = appTheme == AppTheme.WINTER
    // 液态玻璃底栏需要背景层 + Android 12+（模糊），否则自动用原版玻璃导航条
    // 应用主题（冬日 / 白猫日和）完全接管底栏；只有普通主题才跟随「底栏风格」。
    val liquidNavBar = appTheme == AppTheme.DEFAULT &&
        navBarStyle == NavBarStyle.LIQUID &&
        backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // 底部悬浮栏采样源 = 全局渐变背景 + 当前 tab 的页面内容。
    // 页面内容铺到屏幕底部，滚动时会从迷你播放器 / 底栏下面经过，玻璃里透出的就是列表与封面。
    val pageScene = rememberLayerBackdrop()
    val bottomBackdrop = if (backdrop != null) rememberCombinedBackdrop(backdrop!!, pageScene) else null
    var bottomChromePx by remember { mutableIntStateOf(0) }
    val bottomInset = with(LocalDensity.current) { bottomChromePx.toDp() } + 8.dp

    Box(modifier = Modifier.fillMaxSize()) {
        // 渐变背景由 AppRoot 统一绘制（见上），这里不再重复铺一层
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(if (anime) Modifier else Modifier.layerBackdrop(pageScene)),
        ) {
            CompositionLocalProvider(LocalBottomContentInset provides bottomInset) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                        // 底部 tab 之间也加淡入 + 轻微横移（方向按 tab 顺序）
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                val dir = if (targetState.ordinal >= initialState.ordinal) 1f else -1f
                                (slideInHorizontally(tween(260)) { (it * 0.12f * dir).toInt() } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { (-it * 0.10f * dir).toInt() } + fadeOut(tween(160)))
                            },
                            label = "tab",
                        ) { t ->
                            tabStateHolder.SaveableStateProvider(t.name) {
                                when (t) {
                                    Tab.Home -> HomeScreen(
                                        playback = playback,
                                        repo = container.repo,
                                        onOpenSearch = { onTab(Tab.Search) },
                                        onOpenPlaylist = onOpenPlaylist,
                                        onOpenFm = onOpenFm,
                                        onOpenPlayer = onOpenPlayer,
                                    )
                                    Tab.Rank -> RankListScreen(
                                        onBack = {},
                                        onOpenRank = onOpenPlaylist,
                                        showBack = false,
                                    )
                                    Tab.Search -> SearchScreen(
                                        playback = playback,
                                        repo = container.repo,
                                        onOpenArtist = onOpenArtist,
                                        onOpenAlbum = onOpenAlbum,
                                        onOpenPlaylist = onOpenPlaylist,
                                    )
                                    Tab.Like -> FavoritesScreen(
                                        playback = playback,
                                        repo = container.repo,
                                        onOpenPlaylist = onOpenPlaylist,
                                        onOpenImport = onOpenImport,
                                        onOpenPlayer = onOpenPlayer,
                                    )
                                    Tab.Mine -> MineScreen(
                                        playback = playback,
                                        repo = container.repo,
                                        onOpenRecent = onOpenRecent,
                                        onOpenAccount = onOpenAccount,
                                        onOpenSettings = onOpenSettings,
                                        onOpenImport = onOpenImport,
                                        onOpenLocal = onOpenLocal,
                                        onOpenCloud = onOpenCloud,
                                        onOpenAbout = onOpenAbout,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 悬浮底座：迷你播放器 + 底栏，独立于录制的页面层，才能通过 CombinedBackdrop 采样页面内容
        CompositionLocalProvider(LocalBackdrop provides (bottomBackdrop ?: backdrop)) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { bottomChromePx = it.height }
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 液态底栏 / 迷你播放器共用一块更紧凑的悬浮底座，大屏上不横跨过宽
                Column(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                    if (anime) {
                        if (state.current != null) {
                            AnimeMiniPlayer(playback = playback, onOpen = onOpenPlayer)
                            Spacer(Modifier.height(8.dp))
                        }
                        AnimeNavBar(selected = tab, onSelect = onTab)
                    } else if (winter) {
                        // 冬日主题使用独立的结霜玻璃底栏与迷你播放器（顶部积雪 + 冰蓝胶囊）
                        if (state.current != null) {
                            WinterMiniPlayer(playback = playback, onOpen = onOpenPlayer)
                            Spacer(Modifier.height(8.dp))
                        }
                        WinterNavBar(selected = tab, onSelect = onTab)
                    } else {
                        if (state.current != null) {
                            MiniPlayer(playback = playback, onOpen = onOpenPlayer)
                            Spacer(Modifier.height(8.dp))
                        }
                        if (liquidNavBar) {
                            LiquidNavBar(
                                selected = tab,
                                onSelect = onTab,
                                backdrop = bottomBackdrop ?: backdrop!!,
                            )
                        } else {
                            GlassNavBar(selected = tab, onSelect = onTab)
                        }
                    }
                }
            }
        }
    }
}

/** 底部磨砂玻璃导航（对应参考设计的 .bottom-nav）。 */
@Composable
private fun GlassNavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .glass(shape = shape, strong = true, elevation = 14.dp)
            .clip(shape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab.entries.forEach { t ->
            val isSelected = t == selected
            Column(
                modifier = Modifier
                    .then(
                        if (isSelected) {
                            Modifier.background(g.glassBgLight, RoundedCornerShape(12.dp))
                        } else {
                            Modifier
                        },
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .focusRing(RoundedCornerShape(12.dp))
                    .clickable { onSelect(t) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = t.icon,
                    contentDescription = t.label,
                    tint = if (isSelected) g.ink else g.inkSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = t.label,
                    style = TextStyle(
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) g.ink else g.inkSecondary,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}
