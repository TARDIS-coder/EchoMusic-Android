package com.echomusic.android.data

import android.content.Context
import android.content.SharedPreferences
import com.echomusic.android.core.FavoriteSort
import com.echomusic.android.core.PlaylistSongSort
import com.echomusic.android.core.PlaylistSort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

data class SessionInfo(
    val loggedIn: Boolean = false,
    val userid: String = "0",
    val nickname: String = "",
    val avatar: String = "",
    val vipType: Int = 0,
    /** 酷狗账号的背景图（我的页资料卡上半部分 / 账号页横幅），接口拿不到时为空。 */
    val background: String = "",
)

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * 应用主题：独立于普通「主题 / 主题色 / 界面质感 / 底栏风格」的整套外观。
 * - DEFAULT：使用普通主题、主题色、界面质感与底栏风格；
 * - WINTER：冬日，固定冰雪配色、飘雪与冰霜玻璃；
 * - ANIME：白猫日和，固定白色 + 雾蓝 + 淡紫的二次元插画界面。
 *
 * 选中 WINTER / ANIME 后，应用主题接管整套外观，上述普通外观设置不再生效。
 */
enum class AppTheme(val label: String, val desc: String) {
    DEFAULT("默认", "使用主题明暗、主题色、界面质感与底栏风格"),
    WINTER("冬日", "冰雪蓝白配色、飘雪与冰霜玻璃；接管整套外观"),
    ANIME("白猫日和", "奶白、雾蓝与淡紫的日系二次元界面；接管整套外观");

    companion object {
        fun fromName(name: String?): AppTheme = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/** 主题色预设（实际配色在 ui/theme/Theme.kt 里按明暗派生）。 */
/**
 * 界面质感风格：磨砂玻璃（自绘，全版本可用）/ 液态玻璃（基于 io.github.kyant0:backdrop 的折射 + 高光）。
 * 液态玻璃的模糊需要 Android 12+、镜片折射需要 Android 13+，低版本自动退化为磨砂玻璃。
 */
enum class AppStyle(val label: String, val desc: String) {
    GLASS("磨砂玻璃", "自绘半透明白玻璃 + 顶部高光，所有系统版本一致"),
    LIQUID("液态玻璃", "背景折射 + 镜片高光（Android 12+ 模糊、13+ 折射，低版本自动退化）");

    companion object {
        fun fromName(name: String?): AppStyle = entries.firstOrNull { it.name == name } ?: GLASS
    }
}

/**
 * 底部导航栏风格：液态玻璃（基于 io.github.kyant0:backdrop 的折射底栏 + 滑动高亮胶囊）/
 * 原版（自绘磨砂玻璃条）。两条独立于「界面质感」，可以单独切回原版。
 */
enum class NavBarStyle(val label: String, val desc: String) {
    LIQUID("液态玻璃", "折射 + 镜片高光的玻璃条，选中项是滑动胶囊（Android 12+ 才有模糊、13+ 才有折射）"),
    CLASSIC("原版", "自绘磨砂玻璃导航条（1.8.1 起的原版）");

    companion object {
        fun fromName(name: String?): NavBarStyle = entries.firstOrNull { it.name == name } ?: LIQUID
    }
}

/** 主题色分组：现有的多色渐变主题，与新增的单一纯色主题分开设置。 */
enum class ThemeColorGroup(val label: String) {
    GRADIENT("渐变主题色"),
    SOLID("纯色主题色"),
}

enum class ThemeColor(val label: String, val group: ThemeColorGroup) {
    // ---------- 现有渐变主题色（多色相渐变 + 彩色柔光） ----------
    /** 主界面磨砂玻璃的原生「极光」配色（粉蓝紫渐变）。 */
    FROST("极光", ThemeColorGroup.GRADIENT),
    AMBER("暖橙", ThemeColorGroup.GRADIENT),
    CRIMSON("赤霞", ThemeColorGroup.GRADIENT),
    PEACH("蜜桃", ThemeColorGroup.GRADIENT),
    FOREST("森绿", ThemeColorGroup.GRADIENT),
    INDIGO("靛青", ThemeColorGroup.GRADIENT),
    VIOLET("紫罗兰", ThemeColorGroup.GRADIENT),
    SLATE("石墨", ThemeColorGroup.GRADIENT),

    // ---------- 纯色主题色（单一纯色；默认纯白） ----------
    PURE_WHITE("纯白", ThemeColorGroup.SOLID),
    PURE_BLACK("纯黑", ThemeColorGroup.SOLID),
    PURE_RED("纯红", ThemeColorGroup.SOLID),
    PURE_ORANGE("纯橙", ThemeColorGroup.SOLID),
    PURE_YELLOW("纯黄", ThemeColorGroup.SOLID),
    PURE_GREEN("纯绿", ThemeColorGroup.SOLID),
    PURE_CYAN("纯青", ThemeColorGroup.SOLID),
    PURE_BLUE("纯蓝", ThemeColorGroup.SOLID),
    PURE_PURPLE("纯紫", ThemeColorGroup.SOLID),
    PURE_PINK("纯粉", ThemeColorGroup.SOLID);

    companion object {
        /** 新安装 / 无历史记录时默认纯白；已保存的旧主题色（如 FROST）继续有效。 */
        fun fromName(name: String?): ThemeColor = entries.firstOrNull { it.name == name } ?: PURE_WHITE

        val gradientColors: List<ThemeColor> get() = entries.filter { it.group == ThemeColorGroup.GRADIENT }
        val solidColors: List<ThemeColor> get() = entries.filter { it.group == ThemeColorGroup.SOLID }
    }
}

/**
 * 本地会话与偏好存储：设备身份（guid / mid / dev / dfid）、登录态（token / userid）、
 * 音质偏好、收藏、播放历史与搜索历史。由 [com.echomusic.android.EchoApp] 在启动时初始化。
 */
object Session {
    private const val PREFS = "echo_session"
    private lateinit var prefs: SharedPreferences

    private val _info = MutableStateFlow(SessionInfo())
    val info: StateFlow<SessionInfo> = _info.asStateFlow()

    private val _quality = MutableStateFlow(Quality.STANDARD)
    val qualityFlow: StateFlow<Quality> = _quality.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeModeFlow: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appTheme = MutableStateFlow(AppTheme.DEFAULT)
    val appThemeFlow: StateFlow<AppTheme> = _appTheme.asStateFlow()

    private val _themeColor = MutableStateFlow(ThemeColor.PURE_WHITE)
    val themeColorFlow: StateFlow<ThemeColor> = _themeColor.asStateFlow()

    private val _appStyle = MutableStateFlow(AppStyle.GLASS)
    val appStyleFlow: StateFlow<AppStyle> = _appStyle.asStateFlow()

    private val _navBarStyle = MutableStateFlow(NavBarStyle.LIQUID)
    val navBarStyleFlow: StateFlow<NavBarStyle> = _navBarStyle.asStateFlow()

    /** 「我的收藏」展示顺序（默认 / 歌名 / 歌手 / 专辑 / 时长）。 */
    private val _favSort = MutableStateFlow(FavoriteSort.DEFAULT)
    val favSortFlow: StateFlow<FavoriteSort> = _favSort.asStateFlow()

    /** 「我的收藏」是否倒序排列。 */
    private val _favDesc = MutableStateFlow(false)
    val favDescFlow: StateFlow<Boolean> = _favDesc.asStateFlow()

    /** 「我的歌单」展示顺序（默认 / 歌单名 / 歌曲数 / 创建者）。 */
    private val _plSort = MutableStateFlow(PlaylistSort.DEFAULT)
    val plSortFlow: StateFlow<PlaylistSort> = _plSort.asStateFlow()

    /** 「我的歌单」是否倒序排列。 */
    private val _plDesc = MutableStateFlow(false)
    val plDescFlow: StateFlow<Boolean> = _plDesc.asStateFlow()

    /** 「歌单详情」里歌曲列表的展示顺序（默认 / 歌名 / 歌手 / 专辑 / 时长）。 */
    private val _plSongSort = MutableStateFlow(PlaylistSongSort.DEFAULT)
    val plSongSortFlow: StateFlow<PlaylistSongSort> = _plSongSort.asStateFlow()

    /** 「歌单详情」歌曲列表是否倒序排列。 */
    private val _plSongDesc = MutableStateFlow(false)
    val plSongDescFlow: StateFlow<Boolean> = _plSongDesc.asStateFlow()

    private val _speed = MutableStateFlow(1.0f)
    val speedFlow: StateFlow<Float> = _speed.asStateFlow()

    private val _fadeEnabled = MutableStateFlow(true)
    val fadeEnabledFlow: StateFlow<Boolean> = _fadeEnabled.asStateFlow()

    private val _resumeEnabled = MutableStateFlow(true)
    val resumeEnabledFlow: StateFlow<Boolean> = _resumeEnabled.asStateFlow()

    private val _volume = MutableStateFlow(1.0f)
    val volumeFlow: StateFlow<Float> = _volume.asStateFlow()

    var guid: String = ""
        private set
    var mid: String = ""
        private set
    var dev: String = ""
        private set

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        guid = prefs.getString("guid", null) ?: KugouSign.md5(UUID.randomUUID().toString()).also {
            prefs.edit().putString("guid", it).apply()
        }
        mid = prefs.getString("mid", null) ?: KugouSign.calcMid(guid).also {
            prefs.edit().putString("mid", it).apply()
        }
        dev = prefs.getString("dev", null) ?: randomDev().also {
            prefs.edit().putString("dev", it).apply()
        }

        _quality.value = Quality.fromName(prefs.getString("quality", null))
        val storedThemeMode = prefs.getString("theme_mode", null)
        val storedAppTheme = prefs.getString("app_theme", null)
        // 旧版本把「冬日」放在 theme_mode 里；读到时迁移到 app_theme，并把普通主题回退到跟随系统。
        val legacyWinter = storedAppTheme == null && storedThemeMode == "WINTER"
        _themeMode.value = ThemeMode.fromName(storedThemeMode)
        _appTheme.value = if (legacyWinter) AppTheme.WINTER else AppTheme.fromName(storedAppTheme)
        if (legacyWinter) {
            prefs.edit().putString("app_theme", AppTheme.WINTER.name).apply()
        }
        _themeColor.value = ThemeColor.fromName(prefs.getString("theme_color", null))
        _appStyle.value = AppStyle.fromName(prefs.getString("app_style", null))
        _navBarStyle.value = NavBarStyle.fromName(prefs.getString("nav_bar_style", null))
        _favSort.value = FavoriteSort.fromName(prefs.getString("fav_sort", null))
        _favDesc.value = prefs.getBoolean("fav_desc", false)
        _plSort.value = PlaylistSort.fromName(prefs.getString("pl_sort", null))
        _plDesc.value = prefs.getBoolean("pl_desc", false)
        _plSongSort.value = PlaylistSongSort.fromName(prefs.getString("pl_song_sort", null))
        _plSongDesc.value = prefs.getBoolean("pl_song_desc", false)
        _speed.value = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f)
        _fadeEnabled.value = prefs.getBoolean("fade_enabled", true)
        _resumeEnabled.value = prefs.getBoolean("resume_enabled", true)
        _volume.value = prefs.getFloat("app_volume", 1.0f).coerceIn(0f, 1f)

        val token = prefs.getString("token", "").orEmpty()
        val userid = prefs.getString("userid", "0").orEmpty().ifEmpty { "0" }
        _info.value = SessionInfo(
            loggedIn = token.isNotEmpty() && userid != "0",
            userid = userid,
            nickname = prefs.getString("nickname", "").orEmpty(),
            avatar = prefs.getString("avatar", "").orEmpty(),
            vipType = prefs.getInt("vip_type", 0),
            background = prefs.getString("background", "").orEmpty(),
        )
    }

    private fun randomDev(): String {
        val chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        return (1..10).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    var dfid: String
        get() = prefs.getString("dfid", "-").orEmpty().ifEmpty { "-" }
        set(value) {
            prefs.edit().putString("dfid", value).apply()
        }

    val token: String get() = prefs.getString("token", "").orEmpty()
    val userid: String get() = prefs.getString("userid", "0").orEmpty().ifEmpty { "0" }
    val vipType: Int get() = prefs.getInt("vip_type", 0)

    // ---------- 听歌时长统计（纯本地，「我的」页柱状图） ----------

    private val _listenVersion = MutableStateFlow(0)

    /** 每次听歌时长落盘都会 +1，界面拿它当刷新信号。 */
    val listenVersion: StateFlow<Int> = _listenVersion.asStateFlow()

    /** 是否记录听歌时长（默认开）。 */
    var listenStatsEnabled: Boolean
        get() = prefs.getBoolean("listen_stats", true)
        set(value) {
            prefs.edit().putBoolean("listen_stats", value).apply()
        }

    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun dateKey(calendar: Calendar): String = dayFormat.format(Date(calendar.timeInMillis))

    /** 今天每个 2 小时桶里听了多少秒（12 个）。 */
    fun todayBuckets(): IntArray =
        ListeningStats.buckets(prefs.getString("listen_time", null), dateKey(Calendar.getInstance()))

    /** 记录一段听歌时长（秒）：记到当前时间所在的小时桶。 */
    fun addListening(seconds: Int) {
        if (seconds <= 0) return
        val cal = Calendar.getInstance()
        val key = dateKey(cal)
        val bucket = ListeningStats.bucketOf(cal.get(Calendar.HOUR_OF_DAY))
        val next = ListeningStats.addSeconds(prefs.getString("listen_time", null), key, bucket, seconds)
        prefs.edit().putString("listen_time", next).apply()
        _listenVersion.value = _listenVersion.value + 1
    }

    fun clearListeningStats() {
        prefs.edit().remove("listen_time").apply()
        _listenVersion.value = _listenVersion.value + 1
    }

    var quality: Quality
        get() = _quality.value
        set(value) {
            _quality.value = value
            prefs.edit().putString("quality", value.name).apply()
        }

    var themeMode: ThemeMode
        get() = _themeMode.value
        set(value) {
            _themeMode.value = value
            prefs.edit().putString("theme_mode", value.name).apply()
        }

    var appTheme: AppTheme
        get() = _appTheme.value
        set(value) {
            _appTheme.value = value
            prefs.edit().putString("app_theme", value.name).apply()
        }

    var themeColor: ThemeColor
        get() = _themeColor.value
        set(value) {
            _themeColor.value = value
            prefs.edit().putString("theme_color", value.name).apply()
        }

    var appStyle: AppStyle
        get() = _appStyle.value
        set(value) {
            _appStyle.value = value
            prefs.edit().putString("app_style", value.name).apply()
        }

    var navBarStyle: NavBarStyle
        get() = _navBarStyle.value
        set(value) {
            _navBarStyle.value = value
            prefs.edit().putString("nav_bar_style", value.name).apply()
        }

    var favSort: FavoriteSort
        get() = _favSort.value
        set(value) {
            _favSort.value = value
            prefs.edit().putString("fav_sort", value.name).apply()
        }

    var favDesc: Boolean
        get() = _favDesc.value
        set(value) {
            _favDesc.value = value
            prefs.edit().putBoolean("fav_desc", value).apply()
        }

    var plSort: PlaylistSort
        get() = _plSort.value
        set(value) {
            _plSort.value = value
            prefs.edit().putString("pl_sort", value.name).apply()
        }

    var plDesc: Boolean
        get() = _plDesc.value
        set(value) {
            _plDesc.value = value
            prefs.edit().putBoolean("pl_desc", value).apply()
        }

    var plSongSort: PlaylistSongSort
        get() = _plSongSort.value
        set(value) {
            _plSongSort.value = value
            prefs.edit().putString("pl_song_sort", value.name).apply()
        }

    var plSongDesc: Boolean
        get() = _plSongDesc.value
        set(value) {
            _plSongDesc.value = value
            prefs.edit().putBoolean("pl_song_desc", value).apply()
        }

    var playbackSpeed: Float
        get() = _speed.value
        set(value) {
            val v = value.coerceIn(0.5f, 2.0f)
            _speed.value = v
            prefs.edit().putFloat("playback_speed", v).apply()
        }

    var fadeEnabled: Boolean
        get() = _fadeEnabled.value
        set(value) {
            _fadeEnabled.value = value
            prefs.edit().putBoolean("fade_enabled", value).apply()
        }

    var resumeEnabled: Boolean
        get() = _resumeEnabled.value
        set(value) {
            _resumeEnabled.value = value
            prefs.edit().putBoolean("resume_enabled", value).apply()
        }

    var appVolume: Float
        get() = _volume.value
        set(value) {
            val v = value.coerceIn(0f, 1f)
            _volume.value = v
            prefs.edit().putFloat("app_volume", v).apply()
        }

    /** 歌词过滤规则（每行一条 `正则=>替换`，替换可省略表示删除该行）。 */
    var lyricFilter: String
        get() = prefs.getString("lyric_filter", "").orEmpty()
        set(value) {
            prefs.edit().putString("lyric_filter", value).apply()
        }

    // ---------- 音频增强 ----------

    var audioFxEnabled: Boolean
        get() = prefs.getBoolean("fx_enabled", false)
        set(value) {
            prefs.edit().putBoolean("fx_enabled", value).apply()
        }

    var audioFxPreset: String
        get() = prefs.getString("fx_preset", "FLAT").orEmpty()
        set(value) {
            prefs.edit().putString("fx_preset", value).apply()
        }

    var audioFxBass: Float
        get() = prefs.getFloat("fx_bass", 0f).coerceIn(0f, 1f)
        set(value) {
            prefs.edit().putFloat("fx_bass", value.coerceIn(0f, 1f)).apply()
        }

    var audioFxLoudness: Float
        get() = prefs.getFloat("fx_loudness", 0f).coerceIn(0f, 1f)
        set(value) {
            prefs.edit().putFloat("fx_loudness", value.coerceIn(0f, 1f)).apply()
        }

    var audioFxSpectrum: Boolean
        get() = prefs.getBoolean("fx_spectrum", false)
        set(value) {
            prefs.edit().putBoolean("fx_spectrum", value).apply()
        }

    /** 自定义均衡器的各频段增益（dB），按频段顺序存储。 */
    fun audioFxBands(): List<Float> {
        val raw = prefs.getString("fx_bands", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optDouble(it, 0.0).toFloat() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveAudioFxBands(levels: List<Float>) {
        val arr = JSONArray()
        levels.forEach { arr.put(it.toDouble()) }
        prefs.edit().putString("fx_bands", arr.toString()).apply()
    }

    fun login(token: String, userid: String, vipType: Int, nickname: String = "", avatar: String = "") {
        prefs.edit()
            .putString("token", token)
            .putString("userid", userid)
            .putInt("vip_type", vipType)
            .putString("nickname", nickname)
            .putString("avatar", avatar)
            .apply()
        _info.value = SessionInfo(loggedIn = true, userid = userid, nickname = nickname, avatar = avatar, vipType = vipType)
    }

    fun logout() {
        prefs.edit().remove("token").remove("userid").remove("vip_type").remove("nickname").remove("avatar")
            .remove("background").apply()
        _info.value = SessionInfo()
    }

    /**
     * 用接口返回的资料更新昵称 / 头像 / 背景图 / 会员状态（空字段保留旧值）。
     * 扫码登录返回的资料字段经常不全（尤其头像、背景图），登录后与冷启动时再补一次。
     *
     * [vipType]：null = 本次没拿到结论，保留旧值；0 = 明确判定为未开通（会员过期后要能清掉）；>0 = 已开通。
     */
    fun updateProfile(nickname: String? = null, avatar: String? = null, background: String? = null, vipType: Int? = null) {
        val cur = _info.value
        if (!cur.loggedIn) return
        val next = cur.copy(
            nickname = nickname?.takeIf { it.isNotBlank() } ?: cur.nickname,
            avatar = avatar?.takeIf { it.isNotBlank() } ?: cur.avatar,
            background = background?.takeIf { it.isNotBlank() } ?: cur.background,
            vipType = vipType ?: cur.vipType,
        )
        if (next == cur) return
        prefs.edit()
            .putString("nickname", next.nickname)
            .putString("avatar", next.avatar)
            .putString("background", next.background)
            .putInt("vip_type", next.vipType)
            .apply()
        _info.value = next
    }

    // ---------- 收藏 / 历史 ----------

    fun favorites(): List<Song> = Song.listFromJson(prefs.getString("favorites", null))

    fun saveFavorites(list: List<Song>) {
        prefs.edit().putString("favorites", Song.listToJson(list)).apply()
    }

    fun history(): List<Song> = Song.listFromJson(prefs.getString("history", null))

    fun saveHistory(list: List<Song>) {
        prefs.edit().putString("history", Song.listToJson(list)).apply()
    }

    // ---------- 搜索历史 ----------

    fun searchHistory(): List<String> {
        val raw = prefs.getString("search_history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addSearchHistory(keyword: String) {
        val k = keyword.trim()
        if (k.isEmpty()) return
        val list = (listOf(k) + searchHistory().filter { it != k }).take(12)
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString("search_history", arr.toString()).apply()
    }

    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }

    /** 数据导入：整体替换搜索历史（去重、去空并保留最近 12 条）。 */
    fun replaceSearchHistory(list: List<String>) {
        val clean = list.mapNotNull { it.trim().takeIf { s -> s.isNotEmpty() } }.distinct().take(12)
        val arr = JSONArray()
        clean.forEach { arr.put(it) }
        prefs.edit().putString("search_history", arr.toString()).apply()
    }

    // ---------- 本地 / 导入歌单 ----------

    fun localPlaylists(): List<LocalPlaylist> = LocalPlaylist.listFromJson(prefs.getString("local_playlists", null))

    fun saveLocalPlaylists(list: List<LocalPlaylist>) {
        prefs.edit().putString("local_playlists", LocalPlaylist.listToJson(list)).apply()
    }

    fun addLocalPlaylist(playlist: LocalPlaylist) {
        saveLocalPlaylists(listOf(playlist) + localPlaylists().filter { it.id != playlist.id })
    }

    fun removeLocalPlaylist(id: String) {
        saveLocalPlaylists(localPlaylists().filter { it.id != id })
    }

    // ---------- 播放队列 / 续播位置 ----------

    fun queueState(): QueueState? = QueueState.fromJson(prefs.getString("queue_state", null))

    fun saveQueueState(state: QueueState) {
        prefs.edit().putString("queue_state", state.toJson()).apply()
    }

    fun clearQueueState() {
        prefs.edit().remove("queue_state").apply()
    }

    private fun resumeMap(): LinkedHashMap<String, Long> {
        val out = LinkedHashMap<String, Long>()
        val raw = prefs.getString("resume_positions", null) ?: return out
        try {
            val o = JSONObject(raw)
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = o.optLong(k)
            }
        } catch (e: Exception) {
            // 忽略损坏数据
        }
        return out
    }

    fun resumePosition(songId: String): Long = resumeMap()[songId] ?: 0L

    /** 导出备用：全部单曲续播位置（只读副本，不含设备 / 登录凭证）。 */
    fun resumePositions(): Map<String, Long> = resumeMap().toMap()

    /** 导出备用：听歌时长的原始 JSON（按天 12 个 2 小时桶）。 */
    fun listeningStatsRaw(): String = prefs.getString("listen_time", null).orEmpty()

    /** 记录单曲续播位置（最多保留 200 首，超出淘汰最久未更新的）。 */
    fun saveResumePosition(songId: String, ms: Long) {
        if (songId.isEmpty()) return
        val map = resumeMap()
        map.remove(songId)
        map[songId] = ms.coerceAtLeast(0L)
        while (map.size > 200) {
            val first = map.keys.first()
            map.remove(first)
        }
        val o = JSONObject()
        for ((k, v) in map) o.put(k, v)
        prefs.edit().putString("resume_positions", o.toString()).apply()
    }

    fun clearResumePositions() {
        prefs.edit().remove("resume_positions").apply()
    }

    /** 数据导入：整体替换单曲续播位置（保留非负值，最多 200 条）。 */
    fun replaceResumePositions(positions: Map<String, Long>) {
        val clean = positions.entries
            .filter { it.key.isNotBlank() }
            .takeLast(200)
            .associate { it.key to it.value.coerceAtLeast(0L) }
        val o = JSONObject()
        for ((k, v) in clean) o.put(k, v)
        prefs.edit().putString("resume_positions", o.toString()).apply()
    }

    // ---------- 私人 FM 不喜欢 ----------

    fun fmDisliked(): Set<String> {
        val raw = prefs.getString("fm_disliked", null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    fun addFmDislike(songId: String) {
        val next = (listOf(songId) + fmDisliked()).take(200)
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        prefs.edit().putString("fm_disliked", arr.toString()).apply()
    }

    /** 数据导入：整体替换私人 FM 的不喜欢歌曲列表（最多 200 条）。 */
    fun replaceFmDisliked(ids: Set<String>) {
        val clean = ids.filter { it.isNotBlank() }.distinct().take(200)
        val arr = JSONArray()
        clean.forEach { arr.put(it) }
        prefs.edit().putString("fm_disliked", arr.toString()).apply()
    }

    /** 数据导入：整体替换听歌时长原始 JSON，并通知「我的」页刷新。 */
    fun replaceListeningStats(raw: String?) {
        if (raw.isNullOrBlank()) {
            prefs.edit().remove("listen_time").apply()
        } else {
            prefs.edit().putString("listen_time", raw).apply()
        }
        _listenVersion.value = _listenVersion.value + 1
    }
}
