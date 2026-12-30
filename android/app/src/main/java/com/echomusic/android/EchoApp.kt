package com.echomusic.android

import android.app.Application
import com.echomusic.android.data.KugouApi
import com.echomusic.android.data.KugouClient
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Session
import com.echomusic.android.player.AudioFx
import com.echomusic.android.player.PlaybackController

class AppContainer(app: Application) {
    val api: KugouApi = KugouApi(KugouClient())
    val repo: MusicRepository = MusicRepository(api)
    val playback: PlaybackController = PlaybackController(app)
}

class EchoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Session.init(this)
        AudioFx.init()
        container = AppContainer(this)
        container.playback.connect()
    }
}
