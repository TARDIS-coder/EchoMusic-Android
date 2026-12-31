package com.echomusic.android.player

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.echomusic.android.core.PlaybackRecovery
import com.echomusic.android.data.Quality
import com.echomusic.android.data.QueueState
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.data.SongRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val current: Song? = null,
    val durationMs: Long = 0L,
    val repeatMode: Int = Player.REPEAT_MODE_ALL,
    val shuffle: Boolean = false,
    val hasNext: Boolean = false,
    val queueSize: Int = 0,
    val currentIndex: Int = 0,
    val speed: Float = 1.0f,
    val error: String? = null,
)

/**
 * 应用级播放控制器：通过 MediaController 连接 [PlaybackService]，
 * 向 Compose 暴露可观察的播放状态与操作入口。
 *
 * 1.2.0 起增加：倍速、淡入淡出、应用内音量、队列/进度持久化与单曲续播。
 */
class PlaybackController(private val app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var ticker: Job? = null
    private var fadeJob: Job? = null

    /** 用户音量（0..1）与淡入淡出系数（0..1），实际输出 = 两者相乘。 */
    private var userVolume: Float = Session.appVolume
    private var fadeFactor: Float = 1f

    /** 最近一次 playAll 传入的歌单来源标识（用于歌单续播）。 */
    private var sourceKey: String = ""

    private var restored = false
    private var lastQueueSaveAt = 0L

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _favorites = MutableStateFlow(Session.favorites())
    val favorites: StateFlow<List<Song>> = _favorites.asStateFlow()

    private val _history = MutableStateFlow(Session.history())
    val history: StateFlow<List<Song>> = _history.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** 供设置页等界面复用全局 Snackbar 提示。 */
    fun notify(message: String) {
        _messages.tryEmit(message)
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncAll()
            if (events.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                )
            ) {
                // 从通知栏 / 锁屏 / 耳机恢复播放不会经过 togglePlayPause：
                // 淡出暂停后 fadeFactor 仍为 0，这里把音量淡入回来，避免“显示在播放但没有声音”。
                if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) &&
                    PlaybackRecovery.shouldFadeInOnPlayEvent(
                        isPlaying = player.isPlaying,
                        fadeFactor = fadeFactor,
                        fadeInActive = fadeJob?.isActive == true,
                    )
                ) {
                    fadeFrom0ToFull()
                }
                saveQueueState(force = true)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.mediaId?.let { id -> SongRegistry.get(id)?.let { rememberPlayed(it) } }
            // 切歌后从头淡入，避免爆音
            if (controller?.isPlaying == true) fadeFrom0ToFull()
            saveQueueState(force = true)
        }

        override fun onPlayerError(error: PlaybackException) {
            val detail = error.cause?.message?.takeIf { it.isNotBlank() } ?: error.message ?: "未知错误"
            _state.value = _state.value.copy(isPlaying = false, isBuffering = false, error = detail)
        }

        override fun onPlayerErrorChanged(error: PlaybackException?) {
            if (error == null) _state.value = _state.value.copy(error = null)
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                restoreIfNeeded(c)
                syncAll()
                startTicker()
            } catch (e: Exception) {
                _messages.tryEmit("播放服务连接失败，请重启应用")
            }
        }, ContextCompat.getMainExecutor(app))
    }

    /** 首次连接时应用持久化的播放偏好与队列（暂停态恢复，不自动出声）。 */
    private fun restoreIfNeeded(c: MediaController) {
        if (restored) return
        restored = true
        userVolume = Session.appVolume
        fadeFactor = 1f
        try {
            c.setPlaybackParameters(PlaybackParameters(Session.playbackSpeed))
        } catch (e: Exception) {
            // 忽略不支持的设备
        }
        c.volume = userVolume

        if (c.mediaItemCount > 0) {
            sourceKey = Session.queueState()?.sourceKey.orEmpty()
            return
        }
        val qs = Session.queueState() ?: return
        if (qs.songs.isEmpty()) return
        SongRegistry.putAll(qs.songs)
        sourceKey = qs.sourceKey
        c.setMediaItems(qs.songs.map { it.toMediaItem() }, qs.index, qs.positionMs)
        c.repeatMode = qs.repeatMode
        c.shuffleModeEnabled = qs.shuffle
        c.prepare()
        _positionMs.value = qs.positionMs
        c.pause()
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            var ticks = 0
            var listenMs = 0L
            while (isActive) {
                val c = controller
                if (c != null && c.isPlaying) {
                    _positionMs.value = c.currentPosition.coerceAtLeast(0L)
                    // 听歌时长统计（我的页柱状图）：每 4 秒落盘一次
                    if (Session.listenStatsEnabled) {
                        listenMs += 250
                        if (listenMs >= 4000) {
                            Session.addListening((listenMs / 1000).toInt())
                            listenMs = 0
                        }
                    }
                    ticks++
                    if (ticks >= 16) {
                        ticks = 0
                        saveQueueState()
                    }
                }
                delay(250)
            }
        }
    }

    private fun syncAll() {
        val c = controller ?: return
        val song = SongRegistry.get(c.currentMediaItem?.mediaId)
        val rawDuration = c.duration
        val duration = if (rawDuration > 0 && rawDuration != C.TIME_UNSET) rawDuration else (song?.durationMs ?: 0L)
        _state.value = PlayerUiState(
            connected = true,
            isPlaying = c.isPlaying,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            current = song,
            durationMs = duration,
            repeatMode = c.repeatMode,
            shuffle = c.shuffleModeEnabled,
            hasNext = c.hasNextMediaItem(),
            queueSize = c.mediaItemCount,
            currentIndex = c.currentMediaItemIndex,
            speed = try {
                c.playbackParameters.speed
            } catch (e: Exception) {
                1.0f
            },
            error = _state.value.error,
        )
        if (!c.isPlaying) _positionMs.value = c.currentPosition.coerceAtLeast(0L)
        _queue.value = (0 until c.mediaItemCount).mapNotNull { i -> SongRegistry.get(c.getMediaItemAt(i).mediaId) }
    }

    // ==================== 音量 / 淡入淡出 / 倍速 ====================

    private fun applyVolume() {
        controller?.volume = (userVolume * fadeFactor).coerceIn(0f, 1f)
    }

    /** 应用内音量（0..1），与系统媒体音量相乘生效。 */
    fun setVolume(value: Float) {
        userVolume = value.coerceIn(0f, 1f)
        Session.appVolume = userVolume
        applyVolume()
    }

    fun setSpeed(speed: Float) {
        val v = speed.coerceIn(0.5f, 2.0f)
        val c = controller ?: return
        try {
            c.setPlaybackParameters(PlaybackParameters(v))
        } catch (e: Exception) {
            _messages.tryEmit("当前设备不支持倍速播放")
            return
        }
        Session.playbackSpeed = v
        syncAll()
    }

    /** 淡入到满音量（从当前 fadeFactor 出发）。 */
    private fun fadeToFull(durationMs: Long = 220) {
        val c = controller ?: run { fadeFactor = 1f; return }
        fadeJob?.cancel()
        if (!Session.fadeEnabled) {
            fadeFactor = 1f
            applyVolume()
            return
        }
        fadeJob = scope.launch {
            val start = fadeFactor
            val steps = (durationMs / 20).toInt().coerceAtLeast(1)
            for (i in 1..steps) {
                fadeFactor = start + (1f - start) * i / steps
                c.volume = (userVolume * fadeFactor).coerceIn(0f, 1f)
                delay(20)
            }
            fadeFactor = 1f
            c.volume = userVolume
        }
    }

    /** 从头开始淡入（切歌/跳转/恢复播放时使用）。 */
    private fun fadeFrom0ToFull(durationMs: Long = 220) {
        fadeFactor = 0f
        val c = controller
        if (c == null || !Session.fadeEnabled) {
            fadeFactor = 1f
            applyVolume()
            return
        }
        c.volume = 0f
        fadeToFull(durationMs)
    }

    // ==================== 播放控制 ====================

    /**
     * 播放一个队列。
     * @param sourceKey 歌单来源标识（[com.echomusic.android.data.storageKey]），用于「歌单维度续播」展示。
     */
    fun playAll(songs: List<Song>, startIndex: Int = 0, sourceKey: String? = null) {
        val c = controller
        if (c == null) {
            _messages.tryEmit("播放器正在启动，请稍候再试")
            return
        }
        if (songs.isEmpty()) return
        SongRegistry.putAll(songs)
        this.sourceKey = sourceKey.orEmpty()
        val idx = startIndex.coerceIn(0, songs.lastIndex)
        val startPos = resumePositionFor(songs[idx])
        fadeFactor = if (Session.fadeEnabled) 0f else 1f
        c.volume = (userVolume * fadeFactor).coerceIn(0f, 1f)
        _state.value = _state.value.copy(error = null)
        c.setMediaItems(songs.map { it.toMediaItem() }, idx, startPos)
        c.prepare()
        c.play()
        _positionMs.value = startPos
        fadeToFull(240)
        saveQueueState(force = true)
    }

    private fun resumePositionFor(song: Song): Long {
        if (!Session.resumeEnabled) return 0L
        val pos = Session.resumePosition(song.id)
        if (pos <= 5_000L) return 0L
        if (song.durationMs > 0 && pos > song.durationMs - 10_000L) return 0L
        return pos
    }

    fun playNext(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        SongRegistry.putAll(songs)
        val insertAt = if (c.mediaItemCount == 0) 0 else c.currentMediaItemIndex + 1
        c.addMediaItems(insertAt, songs.map { it.toMediaItem() })
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        _messages.tryEmit("已添加 ${songs.size} 首到下一首播放")
        syncAll()
        saveQueueState(force = true)
    }

    /** 追加到队列末尾（私人 FM 续播用）。 */
    fun appendToQueue(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        SongRegistry.putAll(songs)
        c.addMediaItems(songs.map { it.toMediaItem() })
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        syncAll()
        saveQueueState(force = true)
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.playbackState == Player.STATE_IDLE) {
            if (c.mediaItemCount == 0) return
            _state.value = _state.value.copy(error = null)
            c.prepare()
        }
        if (c.isPlaying) {
            if (!Session.fadeEnabled) {
                c.pause()
                return
            }
            fadeJob?.cancel()
            fadeJob = scope.launch {
                val start = fadeFactor
                val steps = 8
                for (i in 1..steps) {
                    fadeFactor = start * (1f - i / steps.toFloat())
                    c.volume = (userVolume * fadeFactor).coerceIn(0f, 1f)
                    delay(18)
                }
                c.pause()
                fadeFactor = 0f
            }
        } else {
            fadeFrom0ToFull(220)
            c.play()
        }
    }

    fun next() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) {
            val recovering = PlaybackRecovery.shouldRecoverOnCommand(c.playbackState, c.mediaItemCount)
            c.seekToNextMediaItem()
            if (recovering) {
                recoverFromError(c)
            } else if (c.isPlaying) {
                fadeFrom0ToFull()
            }
        }
    }

    fun previous() {
        val c = controller ?: return
        val recovering = PlaybackRecovery.shouldRecoverOnCommand(c.playbackState, c.mediaItemCount)
        if (c.currentPosition > 3000L) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
            if (c.isPlaying) fadeFrom0ToFull()
        } else {
            c.seekTo(0L)
        }
        _positionMs.value = 0L
        if (recovering) recoverFromError(c)
    }

    fun seekTo(ms: Long) {
        val c = controller ?: return
        val recovering = PlaybackRecovery.shouldRecoverOnCommand(c.playbackState, c.mediaItemCount)
        val target = ms.coerceAtLeast(0L)
        c.seekTo(target)
        _positionMs.value = target
        if (recovering) recoverFromError(c)
    }

    fun jumpTo(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        _state.value = _state.value.copy(error = null)
        c.seekTo(index, 0L)
        c.prepare()
        c.play()
        fadeFrom0ToFull()
        saveQueueState(force = true)
    }

    fun removeAt(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.removeMediaItem(index)
            syncAll()
            saveQueueState(force = true)
        }
    }

    fun clearQueue() {
        val c = controller ?: return
        c.clearMediaItems()
        c.stop()
        Session.clearQueueState()
        syncAll()
    }

    /**
     * 清除落盘的断点位置与队列快照，不打断正在内存中播放的队列。
     * 之后的播放状态变化仍会按正常节流重新保存新的快照。
     */
    fun clearResumeRecords() {
        Session.clearResumePositions()
        Session.clearQueueState()
    }

    fun toggleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
            else -> Player.REPEAT_MODE_ALL
        }
        saveQueueState(force = true)
    }

    /**
     * 播放顺序四态循环（播放页「播放顺序」胶囊按钮用）：
     * 列表循环 → 单曲循环 → 顺序播放 → 随机播放 → 列表循环。
     */
    fun cyclePlayMode() {
        val c = controller ?: return
        val nextShuffle: Boolean
        val nextRepeat: Int
        when {
            c.shuffleModeEnabled -> {
                nextShuffle = false
                nextRepeat = Player.REPEAT_MODE_ALL
            }
            c.repeatMode == Player.REPEAT_MODE_ALL -> {
                nextShuffle = false
                nextRepeat = Player.REPEAT_MODE_ONE
            }
            c.repeatMode == Player.REPEAT_MODE_ONE -> {
                nextShuffle = false
                nextRepeat = Player.REPEAT_MODE_OFF
            }
            else -> {
                nextShuffle = true
                nextRepeat = Player.REPEAT_MODE_ALL
            }
        }
        c.shuffleModeEnabled = nextShuffle
        c.repeatMode = nextRepeat
        saveQueueState(force = true)
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        saveQueueState(force = true)
    }

    fun cycleQuality() {
        val next = when (Session.quality) {
            Quality.STANDARD -> Quality.HIGH
            Quality.HIGH -> Quality.LOSSLESS
            Quality.LOSSLESS -> Quality.HIRES
            Quality.HIRES -> Quality.STANDARD
        }
        Session.quality = next
        _messages.tryEmit("音质已切换为「${next.label}」，下一首生效")
    }

    // ==================== 持久化 ====================

    /** 保存当前队列、索引、进度与播放模式；[force] 为 false 时做节流。 */
    private fun saveQueueState(force: Boolean = false) {
        val c = controller ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastQueueSaveAt < 1500L) return
        if (c.mediaItemCount == 0) return
        val songs = (0 until c.mediaItemCount).mapNotNull { i -> SongRegistry.get(c.getMediaItemAt(i).mediaId) }
        if (songs.isEmpty()) return
        lastQueueSaveAt = now
        val pos = c.currentPosition.coerceAtLeast(0L)
        Session.saveQueueState(
            QueueState(
                songs = songs,
                index = c.currentMediaItemIndex.coerceIn(0, songs.lastIndex),
                positionMs = pos,
                sourceKey = sourceKey,
                repeatMode = c.repeatMode,
                shuffle = c.shuffleModeEnabled,
            ),
        )
        songs.getOrNull(c.currentMediaItemIndex)?.let { cur ->
            if (pos > 3000L) Session.saveResumePosition(cur.id, pos)
        }
    }

    /**
     * 上一首 / 下一首 / 拖动进度条落在 IDLE（例如上一首播放报错）时，
     * 先重新 prepare 再淡入并起播；正常情况下这些操作保持原有行为。
     */
    private fun recoverFromError(c: MediaController) {
        _state.value = _state.value.copy(error = null)
        c.prepare()
        fadeFrom0ToFull()
        c.play()
    }

    // ==================== 收藏 / 历史 ====================

    fun toggleFavorite(song: Song) {
        val current = _favorites.value
        val exists = current.any { it.id == song.id }
        val next = if (exists) current.filter { it.id != song.id } else listOf(song) + current
        _favorites.value = next
        Session.saveFavorites(next)
        _messages.tryEmit(if (exists) "已取消收藏" else "已加入我的收藏")
    }

    private fun rememberPlayed(song: Song) {
        val next = (listOf(song) + _history.value.filter { it.id != song.id }).take(100)
        _history.value = next
        Session.saveHistory(next)
    }

    fun removeHistory(song: Song) {
        val next = _history.value.filter { it.id != song.id }
        _history.value = next
        Session.saveHistory(next)
    }

    fun clearHistory() {
        _history.value = emptyList()
        Session.saveHistory(emptyList())
    }

    /**
     * 数据导入后同步控制器内存状态：
     * 收藏 / 历史立即替换，播放偏好重新应用；备份包含队列时按 Session 的队列快照重建并暂停。
     * 备份不含 queue 字段（旧备份 / 不完整备份）时传 `reloadQueue = false`，不打断当前播放。
     */
    fun applyImportedData(reloadQueue: Boolean = true) {
        _favorites.value = Session.favorites()
        _history.value = Session.history()
        userVolume = Session.appVolume.coerceIn(0f, 1f)
        fadeFactor = 1f
        val c = controller ?: return
        runCatching { c.setPlaybackParameters(PlaybackParameters(Session.playbackSpeed)) }
        c.volume = userVolume
        if (!reloadQueue) return

        val qs = Session.queueState()
        if (qs == null || qs.songs.isEmpty()) {
            runCatching { c.stop() }
            c.clearMediaItems()
            _positionMs.value = 0L
            syncAll()
            return
        }
        SongRegistry.putAll(qs.songs)
        sourceKey = qs.sourceKey
        c.setMediaItems(qs.songs.map { it.toMediaItem() }, qs.index, qs.positionMs)
        c.repeatMode = qs.repeatMode
        c.shuffleModeEnabled = qs.shuffle
        c.prepare()
        c.pause()
        _positionMs.value = qs.positionMs
        syncAll()
    }

    private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri("echomusic://song/$id")
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(name)
                .setArtist(singer)
                .setAlbumTitle(album.ifEmpty { null })
                .setArtworkUri(coverUrl.takeIf { it.isNotEmpty() }?.toUri())
                .build(),
        )
        .build()
}
