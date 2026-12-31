package com.echomusic.android.core

/**
 * 软件时间线的一条记录（关于 → 版本时间线）。
 *
 * [releaseTag] / [assetName] 非空表示该版本在 GitHub 上发过 Release（可从「体验此版本」下载）；
 * 为空的多是早期只在本机出的内部版本，只能看更新要点。[date] 为本地日期（yyyy-MM-dd），
 * 未发布过的版本没有公开时间，用 null 表示。
 */
data class TimelineEntry(
    val versionName: String,
    val versionCode: Int,
    val date: String?,
    val title: String,
    val highlights: List<String>,
    val releaseTag: String? = null,
    val assetName: String? = null,
) {
    /** 是否在 GitHub 发过 Release（有可下载的安装包）。 */
    val releasedOnGithub: Boolean get() = releaseTag != null && assetName != null

    /** GitHub Release 资产下载地址；未发布过为 null。 */
    val apkUrl: String?
        get() = if (releasedOnGithub) {
            "$RELEASES_BASE$releaseTag/$assetName"
        } else {
            null
        }

    companion object {
        const val RELEASES_BASE = "https://github.com/TARDIS-coder/Frostune/releases/download/"
    }
}

/**
 * Frostune（原 EchoMusic Android / EchoMusic-Android）历代版本的软件时间线，按版本从新到旧排列。
 *
 * 覆盖 1.0.0 → 2.1.1 共 29 个版本：既包含只在本地发布过、GitHub 上没有 Release 的内部版本
 * （1.0.0 ~ 1.17.0 之间的版本，只在本机 `dist/` 留存 debug 包），也包含 GitHub 上发布过的版本
 * （1.18.0 起，带 Release 资产，可在时间线里直接下载体验）。
 *
 * 纯数据 + 纯函数，方便单测校验收录完整性（见 `AppTimelineTest`）。
 */
object AppTimeline {

    /** 版本号 → 记录（从新到旧）。 */
    val entries: List<TimelineEntry> = listOf(
        TimelineEntry(
            versionName = "2.1.1",
            versionCode = 33,
            date = "2026-12-31",
            title = "启动动画 + 本地歌曲 + 播放页重排",
            highlights = listOf(
                "全新启动动画：圆环收紧 → 立体轨道彗星弧 → 光点撞向中心 → 冲击波，配色跟随主题，收尾弹出圆形图标",
                "播放页重排：封面更大更靠上，歌名 / 歌手与迷你歌词上移，点歌手名进歌手主页，去掉底部提示行",
                "全屏歌词换行加入橡皮筋回弹动画",
                "搜索与歌单详情列表显示歌曲封面；关于页新增 GitHub 仓库链接",
                "新增「本地歌曲」：导入手机里的音频文件离线播放",
            ),
            releaseTag = "v2.1.1",
            assetName = "Frostune-2.1.1-release.apk",
        ),
        TimelineEntry(
            versionName = "2.1.0",
            versionCode = 32,
            date = "2026-12-31",
            title = "冬日主题 + 版本档案卡 + 更新取消修复",
            highlights = listOf(
                "新增「冬日」主题：独立的冰雪蓝白配色（不受主题色影响），全屏飘雪与雪花标记",
                "冬日主题下所有玻璃组件上沿积雪：起伏雪堆、冷蓝雪沿线、呼吸闪烁的冰晶",
                "检查更新页的当前版本卡片重做为版本档案卡，冬日主题下有专属的雪夜冰湖版本卡",
                "修复应用内更新下载取消不掉（点取消立刻中断请求并清理临时文件）",
                "「版本时间线」入口移到 设置 → 关于（检查更新下面）",
            ),
            releaseTag = "v2.1.0",
            assetName = "Frostune-2.1.0-release.apk",
        ),
        TimelineEntry(
            versionName = "2.0.4",
            versionCode = 31,
            date = "2026-12-31",
            title = "弹窗玻璃统一 + 玻璃质感优化 + 版本时间线",
            highlights = listOf(
                "所有弹窗统一成玻璃卡片，不再各自铺一套主题色背景（主题色渐变只留给主界面背景）",
                "磨砂玻璃改纵向渐变玻璃面 + 渐变亮边；液态玻璃的 tint 与亮边同步做渐变",
                "关于页新增「版本时间线」：1.0.0 到 2.0.4 共 27 个版本，含没在 GitHub 发布过的内部版本",
                "新增「体验过去版本」：下载 GitHub 上发布过的旧版本，本机改独立包名重签后安装，新旧共存",
            ),
            releaseTag = "v2.0.4",
            assetName = "Frostune-2.0.4-release.apk",
        ),
        TimelineEntry(
            versionName = "2.0.3",
            versionCode = 30,
            date = "2026-12-31",
            title = "应用内更新 + 歌单细节与玻璃面板统一",
            highlights = listOf(
                "检查更新改为应用内下载并调起系统安装器（带进度 / 可取消 / 失败重试）",
                "歌单详情内的歌曲可排序：默认 / 歌名 / 歌手 / 专辑 / 时长 + 倒序，选择会记住",
                "全屏歌词背景重做：更通透的毛玻璃 + 缓慢漂移的柔光",
                "播放队列、音频增强、音量、歌词选项面板统一为液态玻璃底部面板；全局液态玻璃向底栏看齐",
            ),
            releaseTag = "v2.0.3",
            assetName = "Frostune-2.0.3-release.apk",
        ),
        TimelineEntry(
            versionName = "2.0.2",
            versionCode = 29,
            date = "2026-12-31",
            title = "检查更新提速 + 播放顺序胶囊",
            highlights = listOf(
                "检查更新并发抢答：多源谁先返回可用新版本就采用，其余请求立刻取消",
                "「随机 / 循环」融合为一枚「播放顺序」胶囊，点按在 循环 → 单曲 → 顺序 → 随机 之间轮换",
                "收藏页与设置页顶部换液态玻璃滑动分段条（可拖动、带速度拉伸 / 压扁）",
                "我的歌单支持排序；版本卡片翻转动画放慢减速",
            ),
            releaseTag = "v2.0.2",
            assetName = "Frostune-2.0.2-release.apk",
        ),
        TimelineEntry(
            versionName = "2.0.1",
            versionCode = 28,
            date = "2026-12-30",
            title = "液态底栏拖拽重做",
            highlights = listOf(
                "底栏胶囊弹簧跟手、速度带出液体拉伸 / 压扁，松手按最近 tab 精确吸附",
                "底栏其它区域横滑切换相邻 tab；按压时胶囊放大、整条玻璃横向拉伸并浮现柔光",
                "版本卡片改为带透视的伪 3D 翻转",
            ),
            releaseTag = "v2.0.1",
            assetName = "Frostune-2.0.1-release.apk",
        ),
        TimelineEntry(
            versionName = "2.0.0",
            versionCode = 27,
            date = "2026-12-30",
            title = "全应用外观适配 + 全屏歌词重做 + 底栏重制",
            highlights = listOf(
                "播放页整套界面适配软件外观（磨砂 / 液态 / 深浅色 / 主题色自动适配）",
                "全屏歌词重做：当前行放大加粗带呼吸背光，逐字歌词主题色扫色，点行跳转 + 极简进度条",
                "液态玻璃底栏按 iOS 风格重制：64dp 圆形玻璃胶囊，跟手拖动与形变",
            ),
            releaseTag = "v2.0.0",
            assetName = "Frostune-2.0.0-release.apk",
        ),
        TimelineEntry(
            versionName = "1.20.0",
            versionCode = 26,
            date = "2026-12-30",
            title = "应用更名为 Frostune + 播放页重绘",
            highlights = listOf(
                "应用更名为 Frostune（桌面图标 / 关于页 / 字标 / 分享文案全部同步，包名与更新源不变）",
                "播放页优化重绘：流光背景、分区块交错入场、封面拖动轻抬与阈值触感",
                "检查更新页：检测到新版本 2 秒后自动翻页（取消手动撕页）",
            ),
            releaseTag = "v1.20.0",
            assetName = "EchoMusic-Android-1.20.0-release.apk",
        ),
        TimelineEntry(
            versionName = "1.19.0",
            versionCode = 25,
            date = "2026-12-30",
            title = "播放页按 HyperOS 风格重写",
            highlights = listOf(
                "播放页用 Compose 原生重写：流光背景、叠层封面滑动切歌、迷你歌词、全屏歌词层",
                "播放页控件重排：流光进度条、圆形渐变主按钮、倍速胶囊、音效 / 音量面板",
                "新增彩蛋：检查更新页连点版本卡片 10 次，卡片转 3 圈后「推送 9.9.9」",
            ),
            releaseTag = "v1.19.0",
            assetName = "EchoMusic-Android-1.19.0-release.apk",
        ),
        TimelineEntry(
            versionName = "1.18.3",
            versionCode = 24,
            date = "2026-12-30",
            title = "检查更新页卡片美化",
            highlights = listOf(
                "「我的」资料卡背景条加高到 136dp",
                "检查更新页卡片美化：新版本卡 / 海报卡 / 更新内容卡 / 亮点卡 / 渐变主按钮 / 对勾徽标",
            ),
            releaseTag = "v1.18.3",
            assetName = "EchoMusic-Android-1.18.3-release.apk",
        ),
        TimelineEntry(
            versionName = "1.18.2",
            versionCode = 23,
            date = "2026-12-30",
            title = "检查更新页交互打磨",
            highlights = listOf(
                "关于页「检查更新」胶囊：壳和文字一起淡入",
                "旧版本海报改为轻触才撕；海报卡面改为不透明；撕开后内容交错上滑淡入",
                "没有新版本时显示当前版本的海报卡",
            ),
            releaseTag = "v1.18.2",
            assetName = "EchoMusic-Android-1.18.2-release.apk",
        ),
        TimelineEntry(
            versionName = "1.18.1",
            versionCode = 22,
            date = "2026-12-30",
            title = "关于页启动动画修正",
            highlights = listOf(
                "等整页进场动画停稳后图标才从屏幕正中渐显，不再偏右",
                "「检查更新」胶囊补上交错入场",
                "更新检查取所有镜像里 versionCode 最大的清单，不再被 CDN 旧清单误报「已是最新」",
            ),
            releaseTag = "v1.18.1",
            assetName = "EchoMusic-Android-1.18.1-release.apk",
        ),
        TimelineEntry(
            versionName = "1.18.0",
            versionCode = 21,
            date = "2026-12-30",
            title = "新增检查更新页面",
            highlights = listOf(
                "检查更新页：检查中动画 → 旧版本海报斜向撕页 → 新版本介绍与更新内容",
                "接入 GitHub 更新检查：jsDelivr / raw.githubusercontent / GitHub Pages 三源兜底",
                "液态玻璃再调通透；修复关于页开启动画里图标起始位置偏下",
            ),
            releaseTag = "v1.18.0",
            assetName = "EchoMusic-Android-1.18.0-release.apk",
        ),
        TimelineEntry(
            versionName = "1.17.0",
            versionCode = 20,
            date = null,
            title = "液态玻璃「超光学」着色器",
            highlights = listOf(
                "新增 RuntimeShader 驱动的超光学材质：圆角 SDF 折射 + 边缘色散 + 自适应 tint + 轮廓高光",
                "按「芯片 / 卡片 / 胶囊」三档 × 深浅色给出一套可单测的配方",
            ),
        ),
        TimelineEntry(
            versionName = "1.16.0",
            versionCode = 19,
            date = null,
            title = "收藏排序与筛选",
            highlights = listOf(
                "我的收藏支持按歌名 / 歌手 / 专辑 / 时长 / 添加时间排序 + 倒序 + 关键词筛选，选择会记住",
                "酷狗会员信息解析容错与到期时间展示；头像 URL 规范化",
            ),
        ),
        TimelineEntry(
            versionName = "1.15.0",
            versionCode = 18,
            date = null,
            title = "账号页与关于页入场动画",
            highlights = listOf(
                "液态玻璃底栏拖动；账号页支持背景图与头像",
                "关于页图标入场动画；无填充 RSA 签名（云盘接口）",
            ),
        ),
        TimelineEntry(
            versionName = "1.14.0",
            versionCode = 17,
            date = null,
            title = "液态玻璃底栏 + 设置分类",
            highlights = listOf(
                "液态玻璃底栏；设置页分类；页面切换动画；换新应用图标",
            ),
        ),
        TimelineEntry(
            versionName = "1.13.0",
            versionCode = 16,
            date = null,
            title = "信息架构调整",
            highlights = listOf(
                "「收藏」页合并我的收藏 / 我的歌单两段；「最近播放」独立成二级页",
            ),
        ),
        TimelineEntry(
            versionName = "1.12.0",
            versionCode = 15,
            date = null,
            title = "页面顶栏统一",
            highlights = listOf(
                "所有二级页统一用 GlassPage / PageTopBar 顶栏；液态玻璃补齐到各弹窗与面板",
            ),
        ),
        TimelineEntry(
            versionName = "1.11.0",
            versionCode = 14,
            date = null,
            title = "接入液态玻璃",
            highlights = listOf(
                "引入 Kyant0/AndroidLiquidGlass（backdrop）：背景层模糊 / 折射 + 提饱和",
                "工具链升级到 Kotlin 2.2 + Compose BOM 2025.11.00；迷你播放器进度条可拖动",
            ),
        ),
        TimelineEntry(
            versionName = "1.10.0",
            versionCode = 13,
            date = null,
            title = "本地听歌时长统计",
            highlights = listOf(
                "「我的」页展示本地听歌时长（按天 / 小时桶累计，超 14 天自动裁剪）",
            ),
        ),
        TimelineEntry(
            versionName = "1.9.0",
            versionCode = 12,
            date = null,
            title = "磨砂玻璃全应用统一",
            highlights = listOf(
                "磨砂玻璃定为默认界面风格并在全应用统一（共享组件 glassBackground）",
                "主题色派生的 HSL 背景渐变与柔光斑；8 套主题色",
            ),
        ),
        TimelineEntry(
            versionName = "1.8.3",
            versionCode = 11,
            date = null,
            title = "酷狗歌单同步修复",
            highlights = listOf(
                "我的酷狗歌单同步改为深度遍历 + 多字段别名容错解析",
                "检查更新页与设置项细节修复",
            ),
        ),
        TimelineEntry(
            versionName = "1.8.2",
            versionCode = 10,
            date = null,
            title = "听歌识曲 + 唱片机滑入播放",
            highlights = listOf(
                "右上角麦克风接成听歌识曲：录 10 秒 PCM 上传识别",
                "每日推荐改回叠层唱片机：把唱片滑到唱片机口就播放",
            ),
        ),
        TimelineEntry(
            versionName = "1.8.1",
            versionCode = 9,
            date = null,
            title = "主界面按设计稿重绘",
            highlights = listOf(
                "首页 / 迷你播放器 / 底部导航 / 喜欢页按设计稿用 Compose 原生重绘为磨砂玻璃风格",
                "新增玻璃令牌、渐变柔光背景与 Modifier.glass()",
            ),
        ),
        TimelineEntry(
            versionName = "1.8.0",
            versionCode = 8,
            date = null,
            title = "音频增强 · 分享评论 · 云盘 + 工程化",
            highlights = listOf(
                "均衡器 / 低音增强 / 响度 / 实时频谱 / 输出设备",
                "分享、评论互动、主题色、应用更新检查",
                "音乐云盘与歌单管理；CI 与文档收尾",
            ),
        ),
        TimelineEntry(
            versionName = "1.4.0",
            versionCode = 4,
            date = null,
            title = "播放体验 · 搜索分类 · 私人 FM",
            highlights = listOf(
                "倍速 / 淡入淡出 / 续播持久化 / 遥控器适配",
                "分类搜索、歌手页、专辑页",
                "私人 FM 与歌词增强",
            ),
        ),
        TimelineEntry(
            versionName = "1.1.0",
            versionCode = 2,
            date = null,
            title = "评论 · 歌曲详情 · KRC 歌词 · 导入歌单",
            highlights = listOf(
                "歌曲评论、歌曲详情、KRC 逐字歌词",
                "外部歌单导入（网易云 / QQ / 酷狗）、设置页、关于页",
            ),
        ),
        TimelineEntry(
            versionName = "1.0.0",
            versionCode = 1,
            date = null,
            title = "首个版本",
            highlights = listOf(
                "发现 / 搜索 / 榜单 / 歌单 / 播放器 / 后台播放 / 我的 / 扫码登录",
            ),
        ),
    )

    /** 按 versionCode 找记录。 */
    fun byCode(versionCode: Int): TimelineEntry? = entries.firstOrNull { it.versionCode == versionCode }

    /** 该版本的「旧版共存」包名：com.echomusic.android.v<versionCode>。 */
    fun legacyPackageName(versionCode: Int): String = "com.echomusic.android.v$versionCode"

    /** 发布时写进 resources.arsc 的应用名（1.20.0 起叫 Frostune，之前叫 EchoMusic）。 */
    fun originalLabel(versionCode: Int): String = if (versionCode >= 26) "Frostune" else "EchoMusic"

    /** 旧版体验包桌面显示的应用名，例如「Frostune 2.0.2」「EchoMusic 1.19.0」。 */
    fun legacyLabel(entry: TimelineEntry): String =
        "${originalLabel(entry.versionCode)} ${entry.versionName}"
}
