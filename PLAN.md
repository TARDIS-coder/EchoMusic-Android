# EchoMusic Android 剩余适配计划（1.2.0 → 1.8.0）

基线：**1.1.0**（versionCode 2）已交付，含发现/搜索/榜单/歌单/播放器/后台播放/我的/扫码登录，以及 1.1.0 新增的歌曲评论、歌曲详情、KRC 逐字歌词、外部歌单导入（网易云/QQ/酷狗）、设置页、关于页。32 个单元测试通过。

本计划按「先纯客户端、再接口轻功能、后平台能力、最后重量级」排批，每批独立可交付、可验收、可回退。

---

## 一、桌面 25 项核心特性对照（当前 1.1.0 状态）

| 桌面特性 | 状态 | 说明 / 去向 |
| --- | --- | --- |
| 极致美学 | 部分 | 深浅色可切、设置页已做；缺主题色自定义 → **B5** |
| 数据路径透明 | 等效 | 客户端直连酷狗，无中转、无账号托管 |
| 音乐推荐 | 部分 | 有歌单/榜单/新歌/每日；缺歌手、专辑维度 → **B2** |
| 多维探索 | 部分 | 仅歌曲搜索 → **B2** |
| 外部歌单导入 | 部分 | 网易云/QQ/酷狗；酷我、汽水、Spotify、Apple 缺 → B6 可选 |
| 进阶播放 | 部分 | 有队列/模式/拖动/音质；缺音量、倍速、淡入淡出、续播 → **B1** |
| 私人 FM | 未适配 | 接口已验证免登录可用 → **B3** |
| 音乐云盘 | 未适配 | 需 AES+RSA 加密与分片上传 → **B6** |
| 听歌识曲 | 未适配 | 需麦克风 + 指纹接口，不确定性高 → **B6 可选** |
| 歌曲详情 | 已适配 | 1.1.0 |
| 分享 | 未适配 | 系统分享 → **B5** |
| 歌曲评论 | 部分 | 有列表；缺楼层回复、发表评论、点赞 → **B5** |
| 歌词显示 | 部分 | LRC + KRC 逐字；缺翻译、多版本/选择、正则过滤、全屏、写真、通知栏歌词 → **B3** |
| 音频增强 | 未适配 | Android AudioEffect（均衡器/低音/响度）→ **B4** |
| 实时频谱 | 未适配 | Visualizer，需 RECORD_AUDIO，实验性 → **B4** |
| 系统媒体控制 | 已适配 | MediaSession：通知栏/锁屏/线控/耳机拔出 |
| 网络投放 | 未适配 | DLNA/AirPlay 自研成本高 → **不做/延后** |
| 系统集成 | 部分 | 后台播放、通知已做；托盘/窗口类为桌面专属 |
| 键盘快捷键 | 不适用 | Android 无全局快捷键；外接键盘可在 B1 焦点适配里顺带支持 Space/方向键 |
| 音频设备 | 未适配 | 输出设备列表 + 跳系统设置；独占模式 Android 不支持 → **B4** |
| 插件扩展 | 未适配 | 动态加载代码/脚本，风险与成本高 → **不做** |
| 持久化 | 部分 | 设置/收藏/历史/本地歌单已存；缺队列、续播位置 → **B1** |
| 跨平台 | 不适用 | Android 应用 |
| 应用更新 | 未适配 | 远程版本 JSON 检查（需配置源）→ **B5** |
| 持续集成 | 未适配 | GitHub Actions 工作流 → **B7** |

补充：桌面端的桌面歌词 / 任务栏歌词 / 动态歌词壁纸 / 托盘 / mini 模式 / 开机自启动属桌面专属，Android 侧以「通知栏媒体控制（已做）」替代；通知栏歌词可作为 B4 的顺带项评估。

---

## 二、分批计划

> **进度（2026-12-30）**：B1–B7 全部完成，随 **1.8.0** 一起交付（versionCode 8）。
> 实施中的调整：
> - B1：歌曲列表中的歌手名暂未做成可点击（入口在歌曲详情页与搜索结果）。
> - B2：`/v3/search/mixed` 实测返回 `error_code=152 Parameter Error`，未采用；搜索类型为「歌曲 / 歌手 / 专辑 / 歌单」，不含 MV（本应用不能播放 MV）。
> - B3：歌词翻译接口不可用（krcs 候选 `transuid` 恒为 0），**翻译未实现**并写入已知限制；全屏歌词与「写真模式」合并为同一个沉浸歌词模式；「不感兴趣」仅本地屏蔽。
> - B4：media3 1.5.0 没有 `AudioListener`，改为 `ExoPlayer.setAudioSessionId(AudioManager.generateAudioSessionId())` 固定会话再绑定 Equalizer/BassBoost/LoudnessEnhancer/Visualizer；`Visualizer(sessionId)` 需要 `RECORD_AUDIO`。
> - B5：分享只做纯文字（酷狗分享链接格式未验证，不放进文案）；参考实现里没有评论「点赞」接口 → 未做点赞；更新源 `AppUpdate.UPDATE_URL` 默认留空。
> - B6：云盘只做**列表 / 播放 / 删除**，分片上传未做（步骤多、无法在无账号环境验证）；**听歌识曲未做**（需要酷狗私有音频指纹算法，参考实现也无该接口）；歌单管理做了新建 / 收藏到歌单 / 歌单内移除 / 删除歌单，全部需登录，未经真机验证。
> - B7：新增 Gradle wrapper 与 GitHub Actions 工作流（本地只做 YAML 语法检查，Actions 未实际运行）；通知栏歌词未做（MediaSession 通知栏文案随播放源刷新，工作量另算）。
> - **1.8.1 追加（计划外）**：按外部设计稿（磨砂玻璃 index.html）用 Compose 原生重绘主界面——新增 `ui/theme/Glass.kt`（玻璃配色令牌 / 渐变与柔光斑背景 / `Modifier.glass()`）、`ui/components/GlassKit.kt`（波形、播放三角、虚线分隔）；重写 `HomeScreen`（
> 顶栏、每日推荐舞台、新歌故事、双榜单、推荐歌单）、`MiniPlayer`（玻璃条 + 进度条 + 上/下一首）、`AppRoot` 的 MainScaffold（玻璃外壳 + 5 项底部导航：首页/榜单/搜索/喜欢/我的）；新增 `FavoritesScreen`「喜欢」页；`RankListScreen` 增加 `showBack` 以便作为导航页内嵌；`MusicRepository.mainFeed()` / `MainFeed` / `ChartBlock` 提供首页数据。榜单/搜索/我的仍沿用原 Material 样式。

> - **1.8.2 追加（计划外，原 B6c 识曲 + 主界面交互优化）**：
>   1) **听歌识曲**（原计划标为"可选/成功率不确定"的 B6c）：新增 `player/AudioCapture.kt`（`AudioRecord` 录 10 秒 8kHz/16bit/单声道 PCM + 实时电平，协程取消即释放麦克风）、`data/AudioMatchParser.kt`（响应深度遍历容错解析 hash+歌名，时长秒/毫秒归一）、`KugouSign.signature(params, ByteArray)` + `KugouClient.postSignedBytes`（二进制 body 原始字节参与 MD5，对齐上游 `signatureAndroidParams(params, Buffer)`）、`KugouApi.recognize()` / `MusicRepository.recognize()`；新增 `ui/RecognizeDialog.kt`（玻璃弹窗：麦克风脉冲 + 电平、倒计时、识别中/未识别/失败态、最多 3 个候选点选即播并跳播放页、再听一次/关闭，关闭即取消协程）；主界面右上角麦克风改为打开识曲弹窗（原来只是提示"语音搜索未实现"）。端点在 `ref/probe22.mjs` 验证可达（`status=1`、`data={}`、`pcm_second ≈ 字节数/16000` → 推断 8kHz），签名向量见 `ref/sign-binary-vector.mjs`。
>   2) **每日推荐「唱片机」交互**：布局由「方卡叠在唱片之上」改为 `Row(方卡 + LazyRow 唱片)`，唱片不再被遮挡、可整片点选；当前曲目加 2dp 描边 + 中心深色状态圆片（播放/暂停/缓冲），点当前唱片即暂停/继续；`LaunchedEffect(currentIndex)` 自动把当前唱片滚入视野；空态文案保留。
>   3) 单测 +9（`AudioMatchParserTest` 6、`KugouSignBinaryTest` 3，合计 72）。

> - **1.8.3 追加（计划外，按真机反馈修正）**：
>   1) **唱片机改回设计稿的叠层样式**（方形唱片机卡片盖在横向唱片列表之上，首张缩进 44dp），交互改成「把唱片滑到唱片机口就播放」：用 `snapshotFlow { listState.isScrollInProgress }` 监听手势滚动「开始→结束」，松手时按 `visibleItemsInfo` 里离卡槽圆心（44dp + 43dp = 87dp）最近的唱片索引触发 `playAll(daily, idx)`；仅在手势滚动结束时触发（初始态与数据变更不触发），若对准的正是当前曲目只吸附不重播；外部切歌时 `animateScrollToItem(currentIndex)` 把对应唱片吸进唱片机；数据刷新时唱片归零。移除 1.8.2 加的描边/状态圆片。
>   2) **修「我的酷狗歌单」已登录却显示空**：线上实测症状为无报错但空列表（`status=1` 且 `data` 非空 → 旧解析只认 `data.info|list|data` 三个数组键 + `listname|specialname`，取不到就静默返回空）。新增 `data/UserPlaylistParser.kt`：从 `data` 起深度遍历，凡「有歌单 ID（listid/list_id/specialid/listId/global_collection_id 等）+ 名称（listname/listname/specialname/name/title…）」的对象都作为候选，兼容 `data` 直接是数组、`data.info` 是 `{id: {...}}` 映射、收藏歌单别名、去重；`KugouApi.userPlaylists()` 改为 status/error_code 判失败 → 解析 → 有数据但解析不出时抛「歌单数据无法识别：<data 前 180 字>」而非静默空；MineScreen「我的酷狗歌单」标题右侧加手动刷新按钮。
>   3) 单测 +8（`UserPlaylistParserTest`，合计 80）；`ref/probe23.mjs` / `probe24.mjs` 记录「无账号调 /v7/get_all_list 恒返回 error_code=20010」这一约束。

> - **1.9.0 追加（计划外，风格统一）**：
>   1) **主界面磨砂玻璃定为默认风格**：`ThemeColor` 新增首位 `FROST("极光")` 作为默认值（`fromName(null)` 也回落到极光）；`EchoTheme` 的默认 `color` 改为 FROST；`ThemeColor.glassSeed`（极光 = null → 用设计稿固定的粉蓝紫，其它 = 各自种子色）。
>   2) **配色方案本身玻璃化**（`Theme.kt`）：`background = Color.Transparent`，`surface/surfaceContainer*/surfaceVariant/surfaceBright/surfaceDim` 全部改成带 alpha 的白色（浅色 0x8A~0xD9FFFFFF，深色 0x14~0x3DFFFFFF），`onSurface/onBackground` 统一成玻璃墨色（#1F2330 / #EEF1FA），`outline*` 换成低透明度墨/白，`primaryContainer` 半透明。这样仍在用 `MaterialTheme.colorScheme.surface*` 的旧页面无需逐行改造就自动变成磨砂观感。
>   3) **背景全局常驻**：`AppRoot` 的根 `Box` 改为 `GlassBackdrop` + `AnimatedContent`，`MainScaffold` 也统一铺 `GlassBackdrop`（原来只有首页/喜欢有）；`LocalGlassColors` 改由 `EchoTheme` 统一 provide（跟随主题色与明暗），`AppRoot` 里旧的 `GlassTokens.of(dark)` 覆盖删除。
>   4) **主题色派生背景**：新增 `ui/theme/GlassPalette.kt`（纯 Kotlin HSL：`rgbToHsl` / `hsl` / `paletteForSeed`，种子色相 -26°/+14°/+58° 得三段渐变与三块柔光斑；浅色高亮低饱和、深色压亮度）；`GlassTokens.forTheme(seed, dark)` 只替换 gradient/aurora，玻璃面与墨色保持中性。
>   5) **共享组件玻璃化**：`Common.kt` 的 `SongRow`（玻璃行卡，播放中加重）、`PillText`、`EmptyBox` 图标圈；`SettingsCard`（设置/均衡器/主题等所有分组卡）、`AboutCard`、`SongDetailScreen.InfoCard`、`MineScreen.ProfileCard` 与云盘入口、`SearchScreen` 搜索框与类型条、`MineScreen` tab 条；`QueueSheet` 改用玻璃令牌（原来写死暖棕），`PlayerScreen` 的背景渐层/面板/文字换成中性深色玻璃同族色并把 `PlayerAccent` 20 处改成 `MaterialTheme.colorScheme.primary`（频谱柱在 Canvas 前取局部变量）。
>   6) 单测 +10（`ui/theme/GlassPaletteTest`，合计 90）。播放页保持沉浸暗色（歌词可读性），未做成半透明玻璃。

> - **1.10.0 追加（计划外，按新设计稿重绘「我的」页）**：
>   1) `MineScreen` 重写为单个 `LazyColumn`：玻璃顶栏（"我的" + 扳手=设置，`Icons.Rounded.Build`）→ `ProfileCard`（90dp 背景条 + 1.5dp 墨色分隔线 + 悬挂 72dp 头像 + 昵称/UID + 听歌时长 + VIP 徽标 + 登录行；整卡点击：未登录开扫码登录、已登录弹退出确认）→ `RecentPlayCard`（36% 宽，"最近/播放" + PlayTriangle，点击切到最近播放 tab 并滚到 tab 条）→ `StatusCard`（登录/会员状态 + 自绘 `TinySwitch` 控制听歌时长统计）→ `ListeningChartCard`（12 根柱 + 分钟标签 + 0:00..22:00 时间轴 + AM/PM 半日高亮 + 今日总分钟）→ `WideActionCard`（音乐云盘）→ 三张 `ThinListCard`（导入外部歌单 / 关于此软件 / 支持我们=系统分享）→ `MineTabStrip`（我的收藏 / 最近播放 / 我的歌单）+ 原有列表项（收藏行/历史行/本地歌单/酷狗歌单同步刷新删除/新建歌单/导入按钮）。
>   2) **新增本地听歌时长统计**：`data/ListeningStats.kt`（纯 JSON 运算：`bucketOf(hour)=hour/2`、`buckets/addSeconds/totalSeconds`、保留最近 14 天，可单测）+ `Session.listenStatsEnabled`（默认开）/`listenVersion` StateFlow/`todayBuckets()`/`addListening()`/`clearListeningStats()`；`PlaybackController` 的 250ms ticker 在播放中累计，每 4 秒落盘一次；关掉开关即停止统计。
>   3) 设计稿中「AI Harness / 接入 AI」卡在本应用没有对应能力，替换为同版式的「音乐云盘」入口（保留原有功能）；「签到」开关没有可用后端接口，替换为真实可用的「听歌时长统计」开关；「支持我们」接系统分享面板。
>   4) `AppRoot` 的 `MainScaffold` 增加 `onOpenAbout`（→ `Route.About`），`MineScreen` 多一个 `onOpenAbout` 参数。
>   5) 单测 +6（`ListeningStatsTest`，合计 96）。

> - **1.11.0 追加（计划外，修迷你播放器进度条 + 新增液态玻璃风格）**：
>   1) **迷你播放器进度条可拖动**：`ui/components/MiniPlayer.kt` 的进度条容器加高到 18dp 并接入手势——`detectTapGestures` 点击定位、`detectHorizontalDragGestures` 按住拖动；拖动期间用本地 `dragFraction` 覆盖显示位置（圆点放大到 14dp），松手才调用 `playback.seekTo()`，拖动取消则丢弃。进度条下方内容仍走整卡 `clickable` 打开播放页。
>   2) **工具链升级**（液态玻璃库的前置条件）：`org.jetbrains.kotlin.android` / `org.jetbrains.kotlin.plugin.compose` 2.0.21 → **2.2.21**，Compose BOM 2024.12.01 → **2025.11.00**（Compose 1.9.4），AGP 8.7.3 / compileSdk 35 / minSdk 24 不变（foundation 1.9.4 的 `minCompileSdk=35`、`minAndroidGradlePluginVersion=8.6.0` 都满足）。
>   3) **新增依赖** `io.github.kyant0:backdrop:1.0.0`（即 [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 的 Maven Central 坐标；GitHub 直连不可达，改用 jsdelivr 读源码 + Maven Central 取包，接口形态从 `backdrop-1.0.0-sources.jar` 核对，参考副本在 `ref/backdrop-1.0.0-src` 与 `ref/backdrop-catalog`）。
>   4) **新增风格**：`data/Session.kt` 增加 `enum class AppStyle { GLASS（磨砂玻璃，默认）, LIQUID（液态玻璃） }` + `appStyleFlow` + `appStyle`（prefs 键 `app_style`，空/未知回落 GLASS）；`ui/theme/Glass.kt` 增加 `LocalGlassStyle`、`LocalBackdrop: LayerBackdrop?` 两个 CompositionLocal；`Modifier.glass()` 在 `LIQUID && backdrop != null && SDK >= 31` 时改走私有 `liquidGlass()`：`drawBackdrop(backdrop, shape, effects = { vibrancy(); blur(6dp); lens(14dp, 26dp, depthEffect = true) }, highlight = Highlight.Default, shadow = Shadow(elevation + 4dp, g.shadow), onDrawSurface = 白 tint)`，否则保持原磨砂玻璃实现不变。
>   5) **背景层录制**：`AppRoot` 根 `Box` 用 `rememberLayerBackdrop()`，仅液态玻璃时给背景 `Box` 加 `layerBackdrop(backdrop)`，并用 `CompositionLocalProvider(LocalBackdrop provides backdrop, LocalGlassStyle provides appStyle)` 包住 `AnimatedContent` + `SnackbarHost`；`MainScaffold` 里重复的那层 `GlassBackdrop` 删除（改由根部统一铺，避免双层柔光斑）。独立 Window 的听歌识曲弹窗显式 `LocalBackdrop provides null` 退回磨砂玻璃。
>   6) **设置入口**：`SettingsSections.GlassStyleSettingRow()`（标题「界面质感」+ 说明式单选弹窗），挂在设置页「外观」分组主题色下面；`SettingsScreen` 调用处补一行。
>   7) 单测 +4（`AppStyleTest`，合计 100）。

> - **1.12.0 追加（计划外，整理前端 + 补齐液态玻璃）**：
>   1) **新组件 `ui/components/PageKit.kt`**：`PAGE_MAX_WIDTH`、`PageTopBar(title, onBack?, subtitle?, backIcon, trailing)`（56dp、4dp 内边距、返回键带 `focusRing(CircleShape)`；`onBack = null` 时留 16dp 占位，给榜单 tab 用）、`GlassPage(...)`（居中 + 最大宽度 + `statusBarsPadding` + 顶栏）、`GlassPanel(...)`（`glassBackground` + 内边距的统一玻璃卡片）、`GlassSegmentedTabs(labels, selected, onSelect)`（胶囊玻璃底 + 选中项实心）。
>   2) **页面迁移**：About / Album / Artist / Cloud / Comments / Fm / Import / Settings / SongDetail 的 `Box + Column + Row` 顶栏外壳改用 `GlassPage`；Playlist、RankList 改用 `PageTopBar`（保留 ChevronLeft 返回图标）；`AboutCard` / `InfoCard` / `SettingsCard` 与导入结果卡改为 `GlassPanel`；SearchScreen 类型条、ArtistScreen tab 条改为 `GlassSegmentedTabs`；CommentsScreen 输入条与 QrLoginDialog 面板从 Material `Surface` 换成玻璃。
>   3) **清理**：删除死代码 `ui/components/Cards.kt`（`PlaylistCard` / `RankCard` 自 1.8.1 改版后已无调用）；把上述文件里不再使用的 70 行 import 去掉。
>   4) **液态玻璃显示效果**：`liquidGlass()` 改为「`shadow(clip = false)` → 外层 `clip(shape)` → `drawBackdrop(shape, effects = vibrancy + blur(6/8dp) + lens(14dp, 24/30dp, depthEffect, chromaticAberration = strong；light 小胶囊跳过 lens 省一次着色器), highlight = Highlight(alpha 随明暗), shadow = null, onDrawSurface = 白 tint（strong 0.34 / 普通 0.22 / light 0.12，深色主题 ×0.5）, onDrawFront = 1.2dp 亮边（自写 `drawShapeBorder`，DrawScope 没有 drawOutline）)」。`GlassBackdrop` 在液态玻璃下把三块柔光斑放大 1.32 倍、浓度 ×1.35（磨砂玻璃不变），折射才有明暗色差。
>   5) **全局普及**：`LocalBackdrop` 类型放宽为 `Backdrop?`；新增 `rememberCanvasGlassBackdrop()`（按当前色板现画渐变 + 三块柔光斑）与 `GlassWindow { }`（给 Dialog / ModalBottomSheet 的独立窗口提供背景层）——用于扫码登录弹窗、听歌识曲弹窗（原先是 `LocalBackdrop provides null`）、播放队列（队列行顺带改玻璃 + 焦点环）；`PlayerScreen` 把封面模糊 + 渐层录进自己的 `LayerBackdrop`，液态玻璃下底部进度/主控件/底部工具包进一块 `glass(RoundedCornerShape(24.dp))` 面板（磨砂玻璃下仍保持原来的平铺）。
>   6) 无新增单测（改动全在 Compose 层，纯函数逻辑未变），合计仍 100；版本 1.12.0 / versionCode 15。

> - **1.13.0 追加（计划外，信息架构调整：收藏页收纳我的收藏+我的歌单，最近播放改二级页）**：
>   1) **收藏页（原「喜欢」）**：`AppRoot` 的 `Tab.Like` 文案「喜欢」→「收藏」（图标 `FavoriteBorder` 不变）；`FavoritesScreen` 重写为「头部（标题收藏 + 计数/副标题 + 我的收藏时的「播放全部」）→ `GlassSegmentedTabs(我的收藏 / 我的歌单)` → 内容」，收藏列表抽为私有 `FavoritesList`/`FavoriteRow`（逻辑与 `FAVORITES_SOURCE` 不变），签名增加 `repo`、`onOpenPlaylist`、`onOpenImport`。
>   2) **我的歌单整体搬迁**：新建 `ui/MyPlaylistsPane.kt`，把 `MineScreen` 里「我的歌单」tab 的状态机（`repo.userPlaylists()` 加载 / `localPlaylists` / 新建歌单 / 删除歌单 / 删除本地歌单 / 刷新重试 / 空态）与 `PlaylistRow`、`GroupLabel`、`EmptyHint` 原样搬入，改为独立 `LazyColumn`（`LaunchedEffect(session.loggedIn, session.userid, reload)` 同时刷新本地歌单），`playback` 由参数传入不再回查 `EchoApp.container`。
>   3) **最近播放改二级页**：`AppRoot` 新增 `Route.RecentPlay`，`MainScaffold` 增加 `onOpenRecent` 并传给 `MineScreen`；新建 `ui/RecentPlayScreen.kt`（`GlassPage` 顶栏「最近播放」+ 共 N 首 → 清空 / 播放全部 → `SongRow` 列表 / 空态），内容来自 `playback.history`，与原 tab 内完全一致。
>   4) **我的页瘦身**：`MineScreen` 删掉 `MineTab` 枚举、`MINE_HEADER_ITEMS`、tab 状态与三个列表、`MineTabStrip`/`ListHeader`/`EmptyHint`/`GroupLabel`/`PlaylistRow`、新建/删除歌单对话框及 20 行无用 import；`RecentPlayCard` 改为 `onClick = onOpenRecent`；参数 `onOpenPlaylist` 去掉、新增 `onOpenRecent`。
>   5) 无新增单测（纯 Compose 层重排），合计仍 100；版本 1.13.0 / versionCode 16。

> - **1.14.0 追加（计划外，液态玻璃底栏 + 设置分类 + 页面切换动画 + 换应用图标）**：
>   1) **液态玻璃底栏**：`data/Session.kt` 新增 `enum class NavBarStyle { LIQUID（默认）, CLASSIC }` + `navBarStyleFlow` + `navBarStyle`（prefs `nav_bar_style`）；新文件 `ui/components/LiquidNavBar.kt`——参考库里的 `LiquidBottomTabs`，整条用 `drawBackdrop(barShape, effects = vibrancy + blur(10dp) + lens(18dp, 22dp), highlight, shadow, onDrawSurface = 薄白 tint)`，选中项是另一块 `drawBackdrop(pillShape, lens(12dp, 18dp, chromaticAberration = true), highlight, shadow, innerShadow, tint)` 的滑动胶囊，位置由 `Animatable` + `spring(0.7, 380)` 驱动；只做点击不做拖动（避免与遥控器焦点冲突）。
>   2) **录制与切换**：`AppRoot` 的背景层改为始终 `layerBackdrop(backdrop)`（原来只在液态玻璃质感下录，现在底栏独立于质感，两种质感下都能给底栏供背景）；`MainScaffold` 读 `navBarStyleFlow`，`LIQUID && backdrop != null && SDK >= 31` 用 `LiquidNavBar`，否则（含用户切回原版）用原 `GlassNavBar`。设置 → 外观 → 「底栏风格」`NavBarStyleSettingRow()`（`SettingsSections.kt`）。
>   3) **设置页分类**：`SettingsScreen` 顶部加 `GlassSegmentedTabs(播放 / 外观 / 内容 / 账号 / 关于)`（`SettingsCategory` 枚举），内容按类拆到 `AnimatedContent` 里各自 `verticalScroll`；「播放」含音频增强与输出设备，「外观」多一行底栏风格；原 5 个 `GroupTitle` 去掉（分类本身就是标题），`AudioFxSettingsSection` 自带的「音频增强 / 输出设备」组标题保留。
>   4) **页面切换动画**：`AppRoot` 加 `forward` 标志（`push()` 置 true、`pop()` 置 false），路由 `AnimatedContent` 由纯淡入淡出改为 push 从右滑入 22% + 淡入 / 旧页左移 16% 淡出，pop 反向（220–280ms）；`MainScaffold` 的 tab 内容包一层 `AnimatedContent`，按 `Tab.ordinal` 比较方向做 12%/10% 横移 + 淡入淡出；设置分类切换同理（14%/10%）。
>   5) **应用图标**：`ref/make-icons.ps1` 从 `ref/icon-source.png`（1254×1254）生成 `mipmap-{mdpi..xxxhdpi}/ic_launcher.png`（圆角 22%）与 `ic_launcher_round.png`（圆形）、`ic_launcher_foreground.png`（108dp 画布满幅，供自适应图标）、`drawable-nodpi/ic_launcher_full.png`（512px，关于页展示）；`mipmap-anydpi-v26/ic_launcher.xml` 改为 `@color/ic_launcher_background`（采样四角均色 `#CFD4F4`）+ `@mipmap/ic_launcher_foreground`；`AndroidManifest` 增加 `android:roundIcon`；删除旧的 `mipmap/ic_launcher.xml` 向量与 `drawable/ic_launcher_foreground.xml`/`ic_launcher_background.xml`；`AboutScreen` 图标换成 `ic_launcher_full` + `clip(RoundedCornerShape(28.dp))`。
>   6) 无新增单测（全是 Compose 层与资源），合计仍 100；版本 1.14.0 / versionCode 17。

> - **1.15.0 追加（计划外，液态底栏可拖动 + 账号背景图/头像修复 + 账号二级页 + 关于页入场动画）**：
>   1) **底栏拖动**：`LiquidNavBar` 加 `pointerInput { detectHorizontalDragGestures(...) }`——按下时胶囊落到按下位置对应的 tab（`dragIndex`），拖动时胶囊按 `dragIndex` 跟手（偏移在 layout 阶段读状态，不触发重组），松手 `roundToInt()` 吸附到最近 tab 并 `onSelect`，先 `anim.snapTo(from)` 再交给 `LaunchedEffect(index)` 的 spring 弹到目标；目标与当前相同则自己再 animateTo 回来。点按仍然走各 item 的 `clickable`。
>   2) **账号资料补全（修头像）**：`KugouApi.userDetail()` 调 `/v3/get_my_info`（gateway + `x-router: usercenter.kugou.com`，query `plat=1`，body `{visit_time, usertype:1, p, userid}`，`p = KugouCrypto.rsaRawEncrypt("{\"token\":…,\"clienttime\":…}")`——教材式 RSA 无填充、左补 0 到 128 字节、大写 hex，对应上游 `cryptoRSAEncrypt`）；`MusicRepository.userDetail()` 透传；`Models.kt` 新增 `UserProfile` 与 `normalizeImageUrl()`（`//` 补 https、`{size}`→480、trim）；`Session` 增加 `SessionInfo.background` + `updateProfile(...)`（空字段保留旧值、立刻落 prefs）。触发点：扫码登录成功（「正在同步资料…」）、`AppRoot` 冷启动恢复登录态后一次、`AccountScreen` 进入时一次。
>   3) **「我的」资料卡**：上半部分 `ProfileCover` 优先 `AsyncImage(session.background)` + 底部暗角，无图回退原渐变与提示文案；点击资料卡改为 `onOpenAccount`（原登录/退出弹窗从 `MineScreen` 删除）。
>   4) **账号二级页**：`Route.Account` + `ui/AccountScreen.kt`：`AccountBanner`（背景图/渐变 + 头像 + 昵称 + UID + VIP + 右上角刷新按钮）、`GlassPanel` 里的昵称 / UID / 会员 / 刷新账号资料 / 退出登录（未登录则扫码登录），`QrLoginDialog` 与退出确认弹窗搬到这里。
>   5) **关于页入场动画**：`AboutScreen` 加 `Modifier.enterAnimation(index, distanceDp, scaleFrom)`，图标（0 号，26dp 上滑 + 0.86→1 放大）与 7 个文字/卡片按 `index * 70ms` 延迟、420ms `FastOutSlowInEasing` 淡入上滑，只改 `graphicsLayer`。
>   6) 新增单测 10（合计 110）：`KugouRsaRawTest`×4（`ref/rsa-raw-vector.mjs` 生成的两个向量 + 输出形态 + 输入敏感性）、`ProfileModelTest`×6（`normalizeImageUrl` 4 + `NavBarStyle` 2）；版本 1.15.0 / versionCode 18。

> - **1.16.0 追加（计划外，收藏搜索与排序 + 唱片机对齐 + 概念版 VIP + 关于页新动画）**：
>   1) **收藏列表搜索与展示顺序**：新增 `core/FavoritesQuery.kt`（`FavoriteSort`：默认 / 歌名 / 歌手 / 专辑 / 时长，`applyFavorites(list, query, sort, descending)` 纯函数；中文用 `Collator(Locale.CHINA)`，空歌手/空专辑恒排最后，稳定排序）；`FavoritesScreen` 在「我的收藏」分段加玻璃搜索框（实时过滤歌名/歌手/专辑，忽略大小写，带清除按钮）与排序胶囊 + 玻璃单选弹窗（含倒序 `Switch`，选完不关闭、点「完成」关）；筛选与排序状态提升到 `FavoritesScreen`，副标题、「播放全部」、点行播放共用同一份过滤 + 排序后的列表；`Session` 新增 `favSortFlow` / `favDescFlow`（prefs 键 `fav_sort` / `fav_desc`）；行 key 改为 `"fav-${song.id}"`。
>   2) **唱片机对齐**：`HomeScreen` 的 `DailySection` 用 `derivedStateOf` 取离槽位圆心（87dp）最近的可见唱片作为 `stageSong`（方形卡片改为显示唱片机口对准的那张唱片，而不是 `playerState.current`），卡片波形/暂停/缓冲只在「对准的唱片就是当前曲目」时镜像播放状态；卡片播放键在对准时是暂停/继续、否则起播对准的那张；手势松手时对准别的歌就起播、对准当前曲目则超过 2dp 时 `animateScrollToItem` 精确回吸（不重播）；数据刷新与外部切歌吸附合并为一个 `LaunchedEffect(dailyIds, currentIndex)`（数据变了瞬时定位到当前曲目或 0，否则吸附到当前曲目）。
>   3) **概念版 VIP**：新增 `data/VipParser.kt`（`VipStatus(isVip, label, isPaid, expireAtMs, resolved)`；递归容错解析 `busi_vip` 对象/数组/v2 实测的 `{userid:[…]}` map、`busi_vip_list`、`main_vip`、`vipinfo`、`vip_type` / `user_type ∈ {5,13,21,64,149}`，多块取最好；到期时间支持秒/毫秒/北京时间日期串）；`KugouApi.vipStatus()` 走 `kugouvip.kugou.com/v1/get_union_vip?busi_type=concept`，拿不到结论时回退 `POST v2/batch_union_vipinfo`，全过程不抛；`KugouApi.userDetail()` 用 `VipParser` 翻整包并输出 `UserProfile.vipType: Int?`（`null` = 没结论，`0` = 明确非会员，`>0` = 已开通）；`MusicRepository.userDetail()` 合并 `vipStatus()`（明确非会员才置 0，查询失败保留旧值）；`Session.updateProfile` 的 `vipType` 改为 `vipType ?: cur.vipType`（0 可以清空已开通状态）。`ref/probe25.mjs` 记录匿名形态。
>   4) **关于页动画**：`AboutScreen` 改为「等根容器与图标的布局坐标都测到 → 图标在内容区正中央 380ms 渐显（0.92→1）→ 500ms 平移到自己的位置（只改 graphicsLayer 的 translation）→ 到位后其余 7 个元素按原 `index*70ms` 交错淡入上滑」；`enterAnimation` 增加 `ready` 门控（未到位不启动、保持 alpha 0）。
>   5) 顺手修 `normalizeImageUrl`：先 `replace("{size}", "480")` 再补 `https:`，`//host/{size}/…` 不再残留占位符。
>   6) 单测 +35（合计 145）：`FavoritesQueryTest` 19、`VipParserTest` 15、`ProfileModelTest` +1；版本 1.16.0 / versionCode 19，构建日志 `ref/build25.log`。

> - **1.17.0 追加（按 CurrentMusicX 的「超光学」材质升级液态玻璃）**：
>   1) **新组件 `ui/theme/LiquidGlassShader.kt`**：照搬参考项目 [bileizhen/CurrentMusicX](https://github.com/bileizhen/CurrentMusicX) 的 `liquid_glass.agsl`（chen08209 上游 `liquid_glass.frag` @ `7fd417f`，GPL-3.0-only），通过 Kyant backdrop 的 `effect(RenderEffect)` 接到「饱和度 → 模糊」之后；`applyEchoUltraGlass` 按 Kyant 的坐标约定设 uniform（`uFrame/uSample = (-P/d,-P/d,1/d,1/d)`、`uPane` 中心/半宽高、`uGeometry.w = 1/d`、`uBounds = (W+2P,H+2P)` 等）；**唯一改动**：面板 SDF 从单一半径改为逐角半径（`uRadii` + `roundedBoxDistance4/roundedBoxNormal4`），因为 Compose 形状可能只圆上面两角（评论输入条）。`EchoUltraGlass.isAvailable()` 在 API 33+ 用 `RuntimeShader(着色器)` 试编译一次并缓存。
>   2) **配方 `echoUltraGlassSpec(strong, light, dark)`**（纯函数、可单测）：三档 × 深浅色共 6 组。saturation 1.40/1.60/1.80（浅）与 1.80/2.10/2.30（深）、tintAlpha 0.14/0.26/0.38 与 0.07/0.12/0.17、refraction 26/48/60dp、bevel 12/18/20dp、dispersion 0/2.5/4.5、rimFrost 0.4/0.8/1.0、rim 0.45/0.42/0.40（浅）与 0.28/0.26/0.24（深）、rimWidth 1.1/1.2/1.2、rimTail 0.17、rimAdded 0.38、hairline 0.25（深 0.14）、sideHairline 0.75（深 0.40）、adaptiveTint ±0.40、frostSigma 1.2/2.5/3.5dp、tint = White、brightness = 1；所有数值在 `sanitized()` 里 clamp。
>   3) **`Glass.kt` 的 `liquidGlass()`**：`EchoUltraGlass.isAvailable()` 为真时走超光学（`padding = max(2σ)` → `colorControls(saturation)` → `blur(σ)` → `applyEchoUltraGlass`，`highlight/onDrawSurface/onDrawFront/shadow` 全为 null，tint / 描边 / 轮廓高光都由着色器完成）；否则完全保留 1.16 的实现。效果链内 `applyEchoUltraGlass` 抛异常时退到 Kyant `lens(14dp, 24/30dp, depthEffect, chromaticAberration=strong)`。
>   4) **`LiquidNavBar.kt`**：整条底栏 = 普通卡片档、选中胶囊 = strong 档，同样改走超光学（保留胶囊的 `Shadow` 与 `InnerShadow`）；非超光学（Android 12–12L / 探测失败）保留原来的 `vibrancy + blur + lens + Highlight + barTint/pillTint`。
>   5) 单测 +11（合计 156，`UltraGlassSpecTest`）；版本 1.17.0 / versionCode 20，构建日志 `ref/build27.log`（实现阶段 `ref/build26.log`）。

> - **1.18.0 追加（GitHub 更新检查 + 新「检查更新」页 + 液态玻璃更透明 + 关于页起始居中）**：
>   1) **更新检查**：`core/AppUpdate.kt` 改为多源 —— `UPDATE_URLS` = 公开仓库 `TARDIS-coder/EchoMusic-Android` 根目录 `update.json` 的 8 个镜像（fastly/gcore/cdn.jsdelivr.net、jsd.onmicrosoft.cn、gh-proxy.com / ghproxy.net 代理、raw.githubusercontent、GitHub Pages）；`UpdateInfo` 增加 `sizeBytes` / `publishedAt`（旧清单缺省兼容）与 `highlights`（`splitNotes` 按行拆要点，去 `-`/`*`/`•`/`·` 与空行）；`UpdateCheckResult = Available | UpToDate | Failed`；纯函数 `decide(raw, currentCode)`（单源：失败/不可解析返回 null，能解析则比 versionCode）与 `decideAll(responses, currentCode)`（取所有可解析源里 versionCode 最大的那份，相同时靠前源优先——避免 CDN 缓存旧清单时误报「已是最新」）；`MusicRepository.checkUpdate()` 并发取 8 源（单源 `withTimeoutOrNull(8s)`）后 `decideAll`。
>   2) **新页面 `ui/UpdateScreen.kt` + `Route.Update`**（参考 OriginOS 升级动画的版式/节奏，Compose 原生重画，非 WebView）：进入即检查（spinner 至少 900ms）→ 有新版本时旧版本海报卡（主题色渐变 + EchoMusic + 当前版本）按二次贝塞尔折线被斜向撕页卷起（`drawWithContent` 里 `clipPath` 折线裁剪 + 卷边白纸带 + 左上投影 + 折痕阴影，`peel` 2.4s `CubicBezierEasing(0.4,0,0.2,1)`）→ 露出下面的新版本主视觉块（「发现新版本」+ 大号版本号 + 日期 / 包大小 / versionCode + chevron）→ 「更新内容」要点卡、「亮点抢先看」两张预览卡、「下载并安装」/「复制下载链接」/「稍后再说」/「重新检查」交错入场；已是最新 / 失败各有状态卡 + 重试。入口：`SettingsSections.UpdateCheckRow` 改为进入页面，关于页新增「检查更新」玻璃胶囊。
>   3) **液态玻璃更透明**：`LiquidGlassShader.kt` 的 `TintAlphaLight` 0.14/0.26/0.38 → 0.08/0.16/0.26、`TintAlphaDark` 0.07/0.12/0.17 → 0.04/0.07/0.11、`RimLight` 0.45/0.42/0.40 → 0.40/0.36/0.34、`RimDark` 0.28/0.26/0.24 → 0.24/0.22/0.20。
>   4) **关于页起始居中**：`AboutScreen` 的 `stageCenter` 由「内容区（顶栏以下）中心」改为「root（整屏）中心」（`coords.findRootCoordinates()` 的尺寸），图标起始不再偏下约 28dp。
>   5) 单测：`AppUpdateTest` 重写为 12 条（合计 164）；版本 1.18.0 / versionCode 21，构建日志 `ref/build30.log`。**GitHub 已接入**：仓库 <https://github.com/TARDIS-coder/EchoMusic-Android>（public，默认分支 `main`）已推送源码 + `.github/workflows` + `.gitignore` + `update.json`；release `v1.18.0` 已上传 `EchoMusic-Android-1.18.0-release.apk`（release 资源即 `update.json` 的 `apkUrl`）；GitHub Pages 已开启，`https://tardis-coder.github.io/EchoMusic-Android/update.json` 可读（兜底源）；本机 `curl` 实测：fastly/gcore/testingcf.jsdelivr.net、jsd.onmicrosoft.cn、gh-proxy.com、ghproxy.net、GitHub Pages 均 200，cdn.jsdelivr.net 与 raw.githubusercontent 连接被重置（故排在同组镜像之后）；Actions 前两次运行在 `android-actions/setup-android@v3` 装包步骤失败（默认包 `tools` 已被移除、`packages` 多行输入被当成一个包名），已改为直接用 runner 自带 `sdkmanager` 显式装 `platform-tools / platforms;android-35 / build-tools;35.0.0`，run 52712319702 全绿（success）；`decideAll` 改为「取 versionCode 最大的可解析清单」（CDN 缓存旧清单时不误报已是最新）。

>   6) **1.18.1 补丁（关于页两处小修）**：`AboutScreen` 图标动画加 `PAGE_ENTER_SETTLE_MS = 320ms` 延迟——`AnimatedContent` 的 push 进场（280ms 从右滑入 22% 宽 + 220ms 淡入）是整页 `graphicsLayer` 位移，图标按 root 坐标算的「屏幕正中」会被整页一起带走，之前一进页面图标偏右；现在等整页停稳、图标才在屏幕正中渐显。「检查更新」玻璃胶囊补 `enterAnimation(3, ready = arrived)`，后续元素序号顺延到 8（描述 4、三张卡 5/6/7、页脚 8）。版本 1.18.1 / versionCode 22，构建日志 `ref/build32.log`。

>   7) **1.18.2 补丁（关于页胶囊 + 检查更新页）**：`AboutScreen` 的「检查更新」Row 把 `.enterAnimation(3, ready = arrived)` 移到修饰符链**链首**——放链尾时 `graphicsLayer` 只罩住 Row 自己的文字，外层 `glassBackground` 画的胶囊底不在该图层内，所以「文字淡入了、壳提前显示」；`UpdateScreen`：(a) 撕页从自动改**手动**：新增 `peelRequested`，`LaunchedEffect(ui, peelRequested)` 只在点了海报后才 `peel.animateTo(1f)`，`OldPoster` 加 `clickable(onClick = onPeel)`；(b) `if (posterVisible)` 用 `derivedStateOf { peel.value < 1f }` 替代每帧读 `peel.value`；(c) 更新内容 / 亮点 / 按钮不再 `if (revealed)` 条件渲染，改为常驻 + 新 `Modifier.updateEnter(index, ready)`（70ms 交错、420ms 上滑淡入）；(d) 抽出 `PosterFace` + `posterColors`（aurora 与深色 `0xFF161A2E` 按 0.52 插值、alpha=1）给旧海报和「已是最新」共用，卡面不再半透；(e) 新增 `UpToDateView`（当前版本海报卡 + 「已是最新版本」+ 重新检查），`StatusView` 只剩失败态。版本 1.18.2 / versionCode 23，构建日志 `ref/build34.log`。

>   8) **1.18.3（我的页背景条 + 检查更新页卡片美化）**：`MineScreen.kt` 新增 `COVER_HEIGHT = 136.dp`（原 90dp），`ProfileCover` 改用它、`ContentScale.Crop` 加 `alignment = TopCenter`、暗角改成四段（顶部轻/中部透明/下部重），悬挂头像 `padding(top = 100.dp)`（= COVER_HEIGHT − 36dp）；`UpdateScreen.kt` 视觉重排：新增 `ctaColors()`（aurora 压暗 0.38–0.44）供渐变主按钮 / NEW 徽标 / 版本号渐变字 / 序号 / 对勾徽标共用；`HeroBlock` 加两团主题色柔光、NEW 徽标、渐变版本号、把三行元信息改成三枚磨砂小标签、箭头圆钮加细边；`PosterFace` 加同心圆环 + 左上斜向高光（Canvas）；`NotesCard` 加圆形图标 + 「N 项更新」胶囊 + 序号 + `HorizontalDivider` 分隔线；`HighlightsRow` 抽出 `HighlightCard`（大号水印序号 + 角上柔光 + 底部渐变短线，高 122dp）并为标题加竖条；`PillButton` 的 filled 版改成深渐变 + 1dp 白高光边（去掉 `luminance()` 判断）；`UpToDateView` 的标题加圆形对勾徽标。版本 1.18.3 / versionCode 24，构建日志 `ref/build36.log`。

每批交付物固定为：更新的 `README.md`、`dist/EchoMusic-Android-<版本>-{release,debug,source.zip}`，以及一句话「已验证 / 待你真机验证」。

### B1 · v1.2.0「播放体验 + 续播持久化 + 遥控器适配」 ✅ 已完成（1.4.0）

**目标**：补齐「进阶播放」「持久化」两块缺口，并解决设备为 Android TV 盒子（无触摸、只有遥控）的可操作性。

范围：
1. **倍速播放**：0.5 / 0.75 / 1.0 / 1.25 / 1.5 / 2.0，`ExoPlayer.setPlaybackParameters`，播放页入口 + 持久化最后选择。
2. **淡入淡出**：播放/暂停/切歌/跳转时对 `player.volume` 做 150–250ms 渐变（控制器内部维护 `userVolume × fadeFactor`，避免和用户音量打架），设置里可开关。
3. **应用内音量**：0–100% 滑杆（`player.volume`），与系统媒体音量独立。
4. **队列与播放状态持久化**：Session 保存 `queue(JSON) / index / positionMs / repeatMode / shuffle / quality`，每 5 秒或切歌/退后台时写；冷启动恢复为**暂停态**（不自动出声），迷你播放条显示上次歌曲。
5. **单曲续播位置**：`resume:{songId}`（LRU 200 条）；开启续播时，若上次位置 > 5s 且距结尾 > 10s 则自动 seek；设置里可关。
6. **歌单维度续播**：记录最近打开的 `PlaylistSource` 及其歌与位置，歌单页顶部出现「继续播放」。
7. **大屏/遥控器适配**：`SongRow`、`PlaylistCard`、`RankCard`、底部导航、播放页主控件统一加焦点态（`focusable` + `onFocusChanged` 边框/放大），保证 D-pad 能走完「发现 → 歌单 → 播放」；`Slider` 在无触摸设备上支持左右键微调。
8. 设置页新增「播放」分组：倍速、淡入淡出、续播开关、音量。

涉及文件：`PlaybackController`、`Session`、`Models`、`PlayerScreen`、`SettingsScreen`、`PlaylistScreen`、`MiniPlayer`、`ui/components/Common.kt`、`AppRoot`。

验收：
- 杀进程重开，队列与进度恢复且不自动播放；再次点播放从断点继续。
- 切歌/暂停无爆音；倍速、应用内音量生效；设置项重启后保留。
- 用遥控器能完整走完主要流程，焦点可见。

单测：续播阈值判断、队列/续播 JSON 往返、淡入音量曲线、设置项默认值。
接口风险：无（纯本地）。

---

### B2 · v1.3.0「分类搜索 + 歌手页 + 专辑页」 ✅ 已完成（1.4.0）

**目标**：补齐「多维探索」与「音乐推荐」里缺的歌手/专辑维度。

已完成实测（Node 探针）：
- `/kmr/v3/author`（x-router openapi.kugou.com, kg-tid 36）→ 歌手档案（头像、简介、歌曲/专辑/MV 数、粉丝数）
- `/kmr/v1/audio_group/author` → 歌手歌曲列表（含 hash_320/flac、trans_param、album_audio_id）
- `/kmr/v2/albums`（kg-tid 255）→ 专辑档案
- `/v1/album_audio/lite` → 专辑曲目

需先探针：`/v3/search/mixed`（lite 参数）、`/v1/search/{album,author,special,mv}`、`/kmr/v1/author/albums`。

范围：
1. 搜索页增加类型 tabs（综合 / 歌曲 / 歌手 / 专辑 / 歌单 / MV），综合页用 `/v3/search/mixed`，其余类型分页加载。
2. **歌手页**（`Route.Artist`）：头部（头像/简介/粉丝数/歌曲数）+ tabs（热门歌曲 / 专辑 / 简介）；入口：`SongRow` 歌手名、歌曲详情页、搜索结果。
3. **专辑页**（`Route.Album`）：封面、发行日期、语言、简介、曲目列表、播放全部；入口：歌曲详情页「专辑」、歌手页专辑 tab、搜索结果。
4. 相关解析模型：`ArtistInfo`、`AlbumInfo`、搜索多类型结果。

验收：搜索结果各类型可切换；从歌曲能跑到歌手/专辑并播放其中歌曲。
单测：mixed 解析、歌手/专辑 JSON 样本解析。

---

### B3 · v1.4.0「私人 FM + 歌词增强」 ✅ 已完成（1.4.0）

**目标**：补齐「私人 FM」与「歌词显示」的剩余项。

已完成实测：`/v2/personal_recommend`（POST，x-router `persnfm.service.kugou.com`，可免登录，返回 `data.song_list`）；`/v1/rcmd_list` 返回 error_code 20006，**不用**。

范围：
1. **私人 FM**：发现页「私人 FM」卡片 → 进入 FM 播放（队列来源标记 FM）；播到队尾自动再拉一批（`remain_songcnt` / `song_pool_id` 按响应回填）；操作：喜欢=收藏、不感兴趣=移出并本地记录。
   - 需先确认：`song_list` 里可用字段与 `/v5/url` 的 `album_audio_id`（FM 返回 `album_id=0`，要验证播放地址解析）。
2. **歌词增强**：
   - 多候选切换（保留 `krcs.kugou.com/search` 的 candidates 列表供手动选）
   - 歌词搜索（`lyrics.kugou.com/v1/search`，按歌曲输入）
   - **正则过滤**：逐行删除/替换规则（设置里编辑，非法正则保护）
   - **全屏歌词页** + 写真模式（纯 UI）
   - **翻译**：先探针 `candidates` 的 `transuid/transkey` 或翻译接口；不可用则明确写进限制，不硬做。
3. 单测：候选合并/选择、正则过滤、翻译行对齐。

验收：FM 能连播多首；歌词可切换候选与过滤；全屏歌词可进入/退出。
接口风险：中（FM 字段与播放地址参数、翻译接口）——每项先 Node 探针再写代码。

---

### B4 · v1.5.0「音频增强 + 输出设备 + 实时频谱（实验）」 ✅ 已完成（1.8.0）

**目标**：补齐「音频增强」「音频设备」「实时频谱」。

范围：
1. **均衡器**：绑定 ExoPlayer 的 `audioSessionId`（`AudioListener.onAudioSessionIdChanged`），`android.media.audiofx.Equalizer`（实际频段数以设备为准，常见 5 段）+ 预设（默认/流行/摇滚/爵士/古典/自定义）+ 每段 dB 滑杆；`BassBoost`、`LoudnessEnhancer` 强度；状态持久化；设备不支持时隐藏入口。
2. **输出设备**：`AudioManager.getDevices(GET_DEVICES_OUTPUTS)` 列表展示（内置/蓝牙/HDMI/USB）+ 当前媒体输出；提供跳系统蓝牙/音频设置；「独占模式」Android 无法位完美输出，只做说明。
3. **实时频谱（实验开关，默认关）**：`Visualizer` 绑定 session，播放页角落绘制柱状；首次开启时申请 `RECORD_AUDIO` 权限；兼容性差则自动关闭并提示。
4. 顺带评估：通知栏播放器歌词/封面（若工作量小则放本批，否则放 B7 收尾）。

验收（需真机）：开关均衡器有可听差异；频谱有响应；输出设备列表正确。
单测：均衡器预设映射、开关持久化、不支持的降级路径。
风险：中高（ROM 差异）——所有 AudioEffect 调用 try/catch，失败静默降级。

---

### B5 · v1.6.0「分享 + 评论互动 + 主题色 + 应用更新」 ✅ 已完成（1.8.0）

范围：
1. **分享**：播放页、歌曲详情页、歌单、专辑、歌手 → 系统分享面板（`Intent.ACTION_SEND`），文案含名称/歌手/链接；支持复制链接。需要为各类型确定可用的酷狗分享链接格式（探针确认）。
2. **评论互动**：楼层回复列表（`/mcomment/v1/hot_replylist`，`childrenid`=评论 id）、发表评论（`_comment.js` 的 send 配置，需登录）、点赞（若接口允许）、评论图片大图预览。
3. **主题色**：6 套预设（暖橙 / 赤霞 / 蜜桃 / 森绿 / 靛青 / 紫罗兰），`lightColorScheme/darkColorScheme` 派生，设置页选择并持久化，立即生效。
4. **应用更新**：设置里「检查更新」读取一个远程 JSON（`versionCode/newVersion/notes/apkUrl`）；URL 常量默认留空 → 显示「暂未配置更新源」；发现新版弹出更新说明，点「下载」跳浏览器（不做应用内安装，避免 `REQUEST_INSTALL_PACKAGES` 权限）。

验收：分享文案正确、评论可发、主题色即时切换、更新检查能给出正确版本比较。
单测：分享文案格式、版本号比较、主题色映射。

---

### B6 · v1.7.0「音乐云盘 + 歌单管理（+ 识曲可选）」 ✅ 已完成（1.8.0，云盘不含上传、识曲未做）

**成本最高，建议拆成三个子项，按序做，允许只做其中一项。**

- **B6a 音乐云盘（需登录）**
  - 列表：`mcloudservice.kugou.com/v1/get_list`——请求体需 AES-CBC 加密 + RSA(uid/token) 包装（KuGouMusicApi 的 `playlistAesEncrypt` / `rsaEncrypt2`），先用 Node 用上游 util 复现并拿到真实响应，再移植 Kotlin。
  - 播放：`user_cloud_url`（`signCloudKey`）。
  - 上传：SAF 选文件 → 授权 → 初始化分片 → 上传分片 → 完成 → `add_files`；带进度与失败重试。
  - 删除：`user_cloud_del`。
  - 入口：我的 → 音乐云盘。
- **B6b 歌单管理（需登录）**：新建歌单 / 收藏歌曲到歌单 / 歌单内删歌 / 删除歌单（`playlist_add`、`playlist_tracks_add`、`playlist_tracks_del`、`playlist_del`）；歌曲「…」菜单。
- **B6c 听歌识曲（可选/实验）**：麦克风采集 → PCM 分帧 → `fingerprint.service/v1/music_trackid_mulit`（`audio_match.js`）；请求体格式需抓包/探针确认，成功率不确定；若探针不通过就只保留入口说明，不做半成品。

验收：云盘列表/播放/小文件上传、歌单增删改、识曲 5 秒片段匹配（若做）。
单测：云盘加解密往返（可用 Node 产出的向量）、歌单操作状态。
风险：高（加密细节、上传分片、登录态）。

---

### B7 · v1.8.0「工程化与收尾」 ✅ 已完成（1.8.0）

1. **持续集成**：`.github/workflows/android.yml`（JDK 17 + Android SDK + `testDebugUnitTest lintVitalRelease assembleRelease`，上传 APK artifact）；本地只做 YAML 语法检查，Actions 实际运行需推到 GitHub 后验证。
2. 文档收尾：README 功能矩阵与「25 项对照」更新；`PLAN.md` 归档为已完成清单；已知限制重写。
3. 质量清理：移除无用代码/重复方法、统一错误文案、评估依赖小版本升级（保守，不轻易动 Media3 大版本）。
4. 可选：通知栏歌词、大屏最终验收清单、外接键盘 Space 播放。

验收：工作流文件入库；本地全量构建 + 单测 + lint 通过。

---

## 三、每批固定流程（DoD）

1. 需要接口的批次：先写 Node 探针（`ref/probe*.mjs`）验证字段 → 再写 Kotlin。
2. 实现 + 补单测（每个新纯函数/解析/持久化至少 1 条用例）。
3. 跑 `:app:testDebugUnitTest :app:lintVitalRelease :app:assembleDebug :app:assembleRelease`，记录结果。
4. 更新 `README.md`（功能、验收、未验证项、已知限制）→ 重打 `source.zip`。
5. 交付 release/debug APK + source.zip；**不代你安装/不代你真机测试**（除非你明确要求安装）。
6. 版本规则：每批 `versionName +0.1.0`、`versionCode +1`；产物名 `EchoMusic-Android-<版本>-*.apk`。

---

## 四、明确不做 / 延后

| 项 | 处理 | 原因 |
| --- | --- | --- |
| 网络投放（DLNA / AirPlay） | 延后，暂不做 | 需 SSDP 发现 + AVTransport 控制 + 各家鉴权，自研成本高、真机验证设备不全；Android 系统 MediaRouter 对 DLNA 支持依赖厂商 |
| 插件扩展 | 不做 | 需动态加载 DEX/脚本引擎，安全与审核风险大，无插件生态 |
| 独占模式音频输出 | 不做 | Android 无位完美独占输出；仅提供输出设备信息与系统设置跳转 |
| 键盘快捷键 / 桌面歌词 / 任务栏歌词 / 托盘 / mini 模式 / 开机自启动 | 不适用 | 桌面专属；Android 用媒体按键、通知栏媒体控制替代 |
| 跨平台 | 不适用 | 本项目就是 Android 客户端 |
| 汽水 / Spotify / Apple Music 导入 | 不做 | 需要官方或第三方授权，无公开免鉴权接口 |
| 酷我歌单导入 | 待探针（B6 可选） | `nplserver.kuwo.cn` 与 `www.kuwo.cn/api/www` 两种接口实测均失败（PARAM_ERROR / illegal request） |
| 听书（longaudio）等扩展内容 | 不做 | 超出 25 项核心范围 |

---

## 五、需要你拍板的点

1. **顺序**：按 B1 → B7 推进（推荐；B1 解决你设备是 TV 盒子的遥控操作问题）。
2. **重量级取舍**：B6 的云盘 / 歌单管理 / 识曲，做哪些？（云盘成本最高，识曲成功率不确定）
3. **应用更新源**：B5 的「检查更新」需要一个 JSON 地址；没有就给空常量，只显示当前版本。
4. **大屏/遥控器适配**放在 B1（推荐）还是 B7？
5. 是否需要我初始化 git 仓库，便于每批打 tag 回滚？（当前目录没有 git）

---

## 六、建议节奏

- 每批 1 轮实现 + 1 轮按你真机反馈修正，共 7 批。
- 若想更快见效：**B1（播放/续播/遥控）+ B2（分类搜索/歌手/专辑）** 价值最高、风险最低；B4/B6 受真机与账号影响，建议放在用户可配合测试时再做。
