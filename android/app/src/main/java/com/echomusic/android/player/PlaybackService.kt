package com.echomusic.android.player

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.echomusic.android.EchoApp
import com.echomusic.android.MainActivity
import com.echomusic.android.data.Session
import com.echomusic.android.data.SongRegistry
import kotlinx.coroutines.runBlocking
import java.io.IOException

/**
 * 后台播放服务：持有 ExoPlayer + MediaSession。
 * 播放地址通过 [ResolvingDataSource] 在真正打开音频时按需解析（酷狗地址带时效签名）。
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as EchoApp

        val upstream = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) EchoMusicAndroid/1.0")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)

        // 2.1.1：上游用 DefaultDataSource —— 解析出的地址既可能是 http(s)（酷狗签名地址），
        // 也可能是本地歌曲的 content:// / file://，按 scheme 自动分派；ResolvingDataSource 只负责改 URI。
        val fileSource = DefaultDataSource.Factory(this, upstream)
        val resolver = ResolvingDataSource.Factory(fileSource) { dataSpec ->
            val id = dataSpec.uri.lastPathSegment
            val song = SongRegistry.get(id) ?: throw IOException("歌曲信息已失效，请重新选择播放")
            val url = if (song.isLocal) {
                // 本地导入的歌曲：直接用 SAF 授权的 content:// 地址，不走酷狗接口
                song.localUri
            } else {
                try {
                    runBlocking { app.container.repo.resolveUrl(song, Session.quality) }
                } catch (e: Exception) {
                    throw IOException(e.message ?: "无法获取播放地址", e)
                }
            }
            dataSpec.withUri(Uri.parse(url))
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(resolver))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.repeatMode = Player.REPEAT_MODE_ALL
        // 均衡器/低音/响度/频谱都绑定到固定的 audioSessionId，便于 AudioFx 统一管理
        val sessionId = runCatching {
            (getSystemService(AudioManager::class.java))?.generateAudioSessionId() ?: 0
        }.getOrDefault(0)
        if (sessionId > 0) {
            runCatching { player.setAudioSessionId(sessionId) }
            AudioFx.attach(sessionId)
        }

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AudioFx.detach()
        session?.let {
            it.player.release()
            it.release()
        }
        session = null
        super.onDestroy()
    }
}
