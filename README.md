# Frostune

**Frostune** 是一个简约的第三方**酷狗概念版**音乐客户端（非官方），用 Kotlin + Jetpack Compose 原生实现。

- 设计灵感与界面风格参考桌面端 [hoowhoami/EchoMusic](https://github.com/hoowhoami/EchoMusic)（Electron + Vue，GPL-3.0）
- 酷狗接口协议参照 [MakcRe/KuGouMusicApi](https://github.com/MakcRe/KuGouMusicApi)（MIT）的 `lite`（概念版）模式，用 Kotlin 重新实现请求签名与接口调用
- 技术栈：Kotlin 2.2 + Jetpack Compose（Material 3，Compose BOM 2025.11.00）+ Media3（ExoPlayer / MediaSessionService）+ OkHttp + Coil
- 液态玻璃质感来自 [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（Maven Central：`io.github.kyant0:backdrop:1.0.0`）

当前开发版本：**2.2.0**（versionCode 35，尚未发布）；当前已发布版本为 **2.1.2-bridge**（versionCode 34，桥接版）。1.4.0 完成了 B1–B3（播放体验/续播/遥控器、分类搜索+歌手/专辑、私人 FM+歌词增强），1.8.0 完成 B4–B7（音频增强+输出设备+频谱、分享+评论互动+主题色+更新检查、音乐云盘+歌单管理、工程化收尾）。1.8.1 把主界面（首页 / 迷你播放器 / 底部导航 / 喜欢页）按设计稿重绘为磨砂玻璃风格，全部用 Compose 原生实现（无 WebView 套壳）。1.8.2 把右上角麦克风接成听歌识曲（录 10 秒 PCM 上传识别 → 候选歌曲可直接播放）。1.8.3 把每日推荐「唱片机」按设计稿改回叠层样式，交互改为「把唱片滑到唱片机口就播这首」；修复「我的酷狗歌单」已登录却显示空的问题。**1.9.0 把磨砂玻璃定为主界面的默认风格并推广到全应用：背景渐变 + 柔光斑在所有页面常驻，Material 色板本身改成半透明玻璃（透明页面底 + 白色半透明 surface 系列 + 深墨色文字），共享组件（歌曲行 / 胶囊标签 / 空态 / 设置卡 / 关于卡 / 详情信息卡 / 云盘卡 / 我的歌单行 / 搜索框与类型条 / 我的 tab 条）改用玻璃 + 顶部高光 + 白描边 + 投影；主题色扩为 8 套（新增默认「极光」= 设计稿粉蓝紫），换色时背景渐变、柔光斑、强调色、焦点描边一起联动，播放页与队列也换成中性深色玻璃同族配色。**1.10.0 按新设计稿（我的页面.html）用 Compose 原生重绘「我的」页：玻璃顶栏 + 资料卡（背景条/悬挂头像/听歌时长/VIP 徽标）+ 最近播放卡与状态卡（含「听歌时长统计」开关）+ 听歌时长柱状图（新增本地听歌时长统计，按天 12 个 2 小时桶）+ 音乐云盘横条卡 + 细条列表（导入外部歌单 / 关于此软件 / 支持我们）+ 玻璃分段 tab，我的收藏 / 最近播放 / 我的歌单及其全部操作保持不变。**1.11.0 新增「界面质感」开关（设置 → 外观 → 界面质感）：除原有磨砂玻璃（自绘，默认）外新增液态玻璃——接入 `io.github.kyant0:backdrop`，把所有玻璃卡片的背景改为「录制背景层 → 提饱和 → 模糊 → 镜片折射」，叠加镜片高光和投影；磨砂玻璃保持原样不变，两套可随时切换。同时修掉迷你播放器进度条只能看不能拖的问题：进度条现在支持点击定位与按住拖动（拖动时圆点放大跟着走，松手才 seek）。**1.12.0 整理前端并补全液态玻璃：新增 `ui/components/PageKit.kt`（统一 `PageTopBar` 顶栏 / `GlassPage` 页面外壳 / `GlassPanel` 玻璃卡片 / `GlassSegmentedTabs` 分段切换条），把 11 个页面里各自复制的顶栏与 3 处重复的玻璃卡片写法收敛掉，清掉 70 行无用 import 与死代码 `Cards.kt`；液态玻璃补齐到独立窗口（扫码登录弹窗、听歌识曲弹窗、播放队列、评论输入条改用玻璃 + `GlassWindow` 自绘背景层）与播放页（封面模糊背景录成 `LayerBackdrop`，底部进度/控制/工具合成一块折射玻璃面板），并重做液态玻璃本体：外层强制按形状圆角裁剪、白 tint 随明暗减半、1.2dp 亮边、大卡片启用边角色散、小胶囊只做模糊省一次着色器。**1.13.0 调整信息架构：底部导航「喜欢」改名「收藏」，页面分「我的收藏 / 我的歌单」两段，把「我的」页里的本地歌单 + 酷狗歌单整体搬进「我的歌单」分段（新建/删除/移除本地歌单/同步刷新/导入全部保留）；「我的」页去掉分段 tab，「最近播放」卡片改为进入新二级页「最近播放」（`Route.RecentPlay` / `RecentPlayScreen`，列表、清空、播放全部照旧）。**1.14.0 交互与观感升级：底部导航新增「液态玻璃底栏」（参考 Kyant0/AndroidLiquidGlass 的 LiquidBottomTabs：整条做折射 + 模糊 + 高光，选中项是一枚带色散与内阴影的滑动玻璃胶囊，spring 过冲），设置 → 外观 → 底栏风格可随时切回原版磨砂玻璃导航条（缺省液态玻璃，Android 12 以下或无背景层自动用原版）；设置页顶部分类为「播放 / 外观 / 内容 / 账号 / 关于」五段（原本的一条长列表按类拆分，切换带淡入横移），「播放」合并音频增强与输出设备，「外观」新增底栏风格；应用图标换成提供的插画（自适应图标 108dp 前景 + `#CFD4F4` 背景、各密度 legacy 圆角与圆形图标、关于页用 512px 图）；页面切换加动画——路由 push 新页从右滑入 + 淡入、pop 反向，底部 tab 之间按顺序方向横移 + 淡入，设置分类切换同样处理。**1.15.0 液态底栏支持横向拖动（胶囊跟手、松手回弹吸附到最近 tab 并选中）；「我的」页资料卡上半部分改为展示酷狗账号背景图（拿不到则主题色渐变兜底），头像 / 昵称 / 背景图改由 `/v3/get_my_info`（usercenter 路由，`p` = 教材式 RSA）补拉——扫码登录后、冷启动恢复登录态时、进入账号页时各补一次，修复扫码登录拿不到头像的问题；点资料卡进入新的二级「账号」页（`Route.Account` / `AccountScreen`：横幅、头像、昵称、UID、VIP、刷新资料、扫码登录与退出登录，原来「我的」页里的登录/退出弹窗搬到这里）；关于页新增入场动画（图标缩放淡入 + 各文字与卡片按 70ms 间隔依次上滑淡入）。**1.16.0 收藏列表（我的收藏）新增搜索与展示顺序：搜索框实时过滤歌名 / 歌手 / 专辑，排序可选「默认（收藏顺序）/ 歌名 / 歌手 / 专辑 / 时长」并带倒序开关、选择持久化，「播放全部」与点行播放都按当前显示顺序（过滤 + 排序后）播放；修复每日推荐「唱片机」错位——方形卡片改为显示「唱片机口对准的那张唱片」（播放别的歌单 / 新歌故事 / FM 时不再出现卡片显示当前曲目而唱片是另一首的情况），手动滑到当前曲目时只回吸对齐不重播；修复酷狗概念版 VIP 状态获取：新增 `VipParser` 容错解析 + `KugouApi.vipStatus()`（`kugouvip.kugou.com/v1/get_union_vip?busi_type=concept`，拿不到结论时回退 `v2/batch_union_vipinfo`），账号资料同步时并入 `vipType`，`Session.updateProfile` 允许把已过期会员清回未开通（查询失败则保留旧状态）；关于页启动动画改为「图标先在内容区正中渐显 → 移动到当前位置 → 其余元素照旧按 70ms 交错入场」；`normalizeImageUrl` 修正 `//host/{size}/…` 只补协议不替换占位符。**1.17.0 液态玻璃按 [CurrentMusicX](https://github.com/bileizhen/CurrentMusicX) 的「超光学」材质升级：接入它的 AGSL 着色器（chen08209 上游 `liquid_glass.frag`，统一走 `RuntimeShader`），一次光学处理完成「圆角 SDF（逐角半径）→ 边缘斜面折射（bevel/rise，普通卡片 48dp、强卡片 60dp）→ 边缘色散 → 自适应 tint（按背景亮度决定白/黑覆盖）→ 定向轮廓高光（rim，朝下法线）→ 描边细线（hairline，侧边更重）→ 内发光」，饱和度提高到 1.40–1.80（浅色）/ 1.80–2.30（深色），模糊降到 1.2/2.5/3.5dp，不再叠加 `Highlight`、白 tint 与 1.2dp 边框（都交给着色器）；覆盖所有 `Modifier.glass()` 卡片/胶囊/弹窗与液态底栏的整条 + 选中胶囊。Android 13 以下或着色器编译失败时自动回退到 1.16 的 Kyant 配方，效果链中途异常则在链内回退到 Kyant `lens()` 折射。**1.18.0 接入 GitHub 更新检查：项目源码与 `update.json` 托管到公开仓库 [TARDIS-coder/Frostune](https://github.com/TARDIS-coder/Frostune)（release `v1.18.0` 附 release APK），`AppUpdate.UPDATE_URLS` 指向仓库根目录清单的 8 个镜像（fastly/gcore/cdn.jsdelivr.net、jsd.onmicrosoft.cn、gh-proxy/ghproxy.net 代理、raw.githubusercontent、GitHub Pages），`MusicRepository.checkUpdate()` 并发拉取 8 个源、在所有能解析的清单里取 versionCode 最大的那份定结论（CDN 会缓存旧清单，不能拿第一个可解析的就算数）；「检查更新」改为独立的 `UpdateScreen`（参考 OriginOS 升级动画的版式与节奏、Compose 原生重画：检查中 spinner → 旧版本海报卡斜向撕页/卷起转场 → 新版本区「发现新版本」+ 更新内容 + 亮点抢先看 + 下载并安装）；液态玻璃再调透明（超光学 tintAlpha 浅 0.08/0.16/0.26、深 0.04/0.07/0.11，rim 略降）；关于页启动动画的起始点由内容区中心改为整屏（root）中心，图标不再偏下。**1.18.1 修两个关于页的毛病：启动动画的图标要等页面 push 进场（280ms 横移 + 220ms 淡入）走完才启动（之前整页还在右移，图标跟着偏右，看起来没落在屏幕正中）；「检查更新」胶囊补上交错入场（之前漏了 `enterAnimation`，一打开关于页它就杵在那里）。**1.18.2 再修四处：**关于页胶囊的 `enterAnimation` 移到修饰符链首（放链尾时它的 `graphicsLayer` 只罩住文字，外层 `glassBackground` 的壳不受 alpha 影响，于是「字没了、壳先出来」）；「检查更新」页的旧版本海报由「进页面自动撕」改成**轻触海报才撕**（提示语「轻触撕开，看看新版」照旧），撕完后下面的更新内容 / 亮点 / 按钮按 70ms 交错上滑淡入（之前是 `if (revealed)` 直接出现）；海报卡面改用不透明的主题色深渐变（之前 `aurora.copy(alpha=0.85/0.80/0.78)` 会透出下面的新版本卡）；没有新版本时不再用对勾状态页，改成一张**当前版本的海报卡** + 「已是最新版本」+ 「重新检查」。**1.18.3：**「我的」资料卡上半部分的酷狗账号背景条由 90dp 加高到 **136dp**（`MineScreen.kt` 的 `COVER_HEIGHT`），`ContentScale.Crop` 对齐顶部并重排暗角，背景图能多露出近一半，悬挂头像位置随之下移到 100dp；「检查更新」页卡片整体美化——新版本卡加主题色柔光斑 / NEW 徽标 / 渐变字版本号 / 三枚磨砂元信息标签、海报卡加同心圆环与斜向高光、更新内容卡加图标 + 条数胶囊 + 序号 + 分隔线、亮点卡加大号水印序号与渐变短线、主按钮改主题色深渐变胶囊（白字 + 细高光边）、已是最新加对勾徽标。**1.19.0 按 HyperOS / MIUI 风格用 Compose 原生重写播放页（`ui/PlayerScreen.kt`，不是 WebView 套壳，全部功能保留）：**流光背景（竖向渐变 + 四块缓慢漂浮的柔光斑 + 一道循环扫过的斜向光带，动画值都在绘制阶段读取，不触发重组）；顶栏「收起 / 正在播放 · 歌名 / 歌曲详情ⓘ」；**叠层封面**（四张圆角封面卡叠放，后三张取队列里接下来的歌，前卡点按切下一首，横向拖动跟手位移 + 轻微倾斜，松手超过 50dp 判上一首 / 下一首，换歌 pop 回弹，斜向玻璃高光）；左对齐歌名 / 歌手 + 右侧音质胶囊（点击切音质）；**迷你歌词单行**（当前行主题色高亮、KRC 逐字行按进度扫色、换行上下滑动，点击展开全屏歌词，无歌词时点击打开歌词选项）；**自绘进度条**（4dp 轨道 + 主题色渐变已播条 + 流光扫过 + 白色圆点，拖动放大，支持点按 / 拖动定位并可显示拖动时间）；**工具行**（收藏 / 评论 / 音效 / 音量 / 分享 / 队列，音效与音量是新的底部面板，音效复用设置页 `AudioFxSettingsSection`）；**控制行**（随机 + 循环模式 / 上一首 / 圆形渐变主按钮（播放时外圈涟漪）/ 下一首 / 倍速胶囊（点击在 `SPEEDS` 里循环切换））+ 底部提示；**全屏歌词层**（半透明磨砂底 + 居中歌词列表，当前行墨色加粗放大 1.04、相邻行半透明，KRC 逐字扫色 50ms 本地插值，当前行停在 40% 高度，顶栏带「歌词选项」与收起，返回键先退出全屏歌词）；配色全部由主题玻璃令牌 + 主题色派生，深浅色与 8 套主题色自适应。**彩蛋：**「检查更新」页的「已是最新」版本卡片（海报卡）**连续点击 10 次**（间隔 ≤1.5s，`core/EasterEgg.kt` 的 `nextTap` 计数）→ 卡片原地旋转 3 圈（0→1080°，中段 1.05 倍放大）→ 自动切到「发现新版本 **9.9.9**（code 999）」——实际上就是当前版本（更新说明写明什么新东西都没有，下载地址指向当前版本的 release APK，`EasterEgg.pushInfo` 生成）。**1.20.0 应用更名 Frostune 并优化播放页与更新页：**应用显示名改为 **Frostune**（`strings.xml` 的 `app_name`、关于页 / 首页字标 / 设置 / 分享文案 / 更新页字标 / 分享页脚；包名与更新源地址不变，可直接覆盖升级）；播放页优化重绘（顶部径向高光、进入页面各区块 55ms 交错淡入上浮、封面细描边 + 底部暗角 + 拖动轻抬与阈值触感、切歌歌名歌手滑动替换、进度圆点平滑放大 + 拖动光晕、播放按钮按压缩放与图标缩放切换、倍速胶囊切换动画、工具图标按压与收藏弹跳、全屏歌词缩放与颜色平滑）；检查更新页改为检测到新版本 **2 秒后自动撕页**（`AUTO_PEEL_MS = 2000`，删除手动点击翻页，等待时海报轻微呼吸），更新内容逐条级联入场（上浮 + 淡入 + 轻微缩放、分隔线从左生长），亮点抢先看标题与两张卡依次级联，主视觉卡在翻页后回落定格。
**2.0.0 播放页 UI 适配软件外观、全屏歌词重做、液态玻璃底栏按 CurrentMusicX 重制：**播放页背景改为半透明蒙层透出 AppRoot 统一背景，顶栏/歌词圆钮、工具按钮、音质/倍速胶囊、空态图标全部改用统一 `glass()`（磨砂玻璃 / 液态玻璃、深浅色与 8 套主题色自适应）；全屏歌词改为模糊磨砂底，当前行放大加粗 + 主题色下划短条 + 呼吸背光，相邻行逐级变淡、上下边缘渐隐，KRC 逐字主题色渐变扫色，点行可跳转时间，底部新增可点按/拖动的极简进度条（并修正旧版当前行偏低到约 80% 高度的问题，现锚定在 40%）；液态玻璃底栏按 bileizhen/CurrentMusicX 的外观与交互重写（64dp 圆形玻璃条、主题色选中玻璃胶囊、按住拖动跟手可跨多 tab、松手吸附最近 tab、越界 4dp 橡皮筋回弹、跨 tab 触感、按压拉伸 16dp 与图标放大 1.18 倍 + 按压柔光）。同时工程层面：GitHub 仓库更名为 **TARDIS-coder/Frostune**（旧链接由 GitHub 重定向），安装包命名改为 `Frostune-<版本>-release.apk`（1.x 的旧命名停用），更新源 `AppUpdate.UPDATE_URLS` 与彩蛋下载地址同步指向新仓库；版本号跳到 2.0.0（versionCode 27）。

- 液态玻璃底栏的外观与交互参考 [bileizhen/CurrentMusicX](https://github.com/bileizhen/CurrentMusicX)（GPL-3.0），按本项目技术栈独立重写（Compose + kyant backdrop），未复制其源码

- **2.2.0（开发中，未发布）**：已合入桥接版的双通道更新、独立重大更新卡片（内联 / 远程 `cardUrl`）与数据导出；稳定性修复（清除续播记录同时清队列、淡出暂停后外部恢复音量、播放报错后上一首/下一首/拖动进度恢复、歌词失败可重试、首页缓存与 tab 状态保留）；播放页全面重构（当前封面模糊氛围背景、页面级 LayerBackdrop、扇页封面舞台、信息区快速收藏/音质、玻璃迷你歌词卡、底部一体化玻璃控制台、全屏歌词封面与播放控制、横屏双栏）；全项目液态玻璃重构（主题色自适应 tint/rim/glow、AGSL 主题化高光与内发光、底栏/分段条超光学升级、统一按压反馈与触感）；底栏 / 顶栏 / 搜索框接入页面内容采样（底栏与迷你播放器透过列表与封面，顶栏、搜索框与分段条悬浮在滚动内容之上并实时折射）；玻璃模糊再降一档（全局 1.8 / 2.4 / 3.0dp，底栏与分段条 3dp，Android 12 兜底 4 / 6dp），并扩大玻璃使用范围（主题主操作按钮 / 次操作按钮 / 轻量按钮、全部 Material 表单输入框、播放页歌词搜索与正则过滤框、识曲麦克风按钮、FM 播放按钮、评论回复面板、识曲 / 更新页玻璃胶囊等）；主题色新增 10 套纯色主题（纯白为默认，另有纯黑、纯红、纯橙、纯黄、纯绿、纯青、纯蓝、纯紫、纯粉），纯色主题现在只铺一块平涂底色（无背景渐变、无极光光斑，强调色也收敛为单一颜色，播放页不再混入紫 / 粉装饰色），原有 8 套渐变主题色独立分组，设置页拆成「渐变主题色 / 纯色主题色」两行分别选择，渐变主题的渐变与柔光同步增强；更新页修复部分文字与主题色对比度（版本号渐变字与更新条目的序号在深色模式自动提亮，主按钮 / 徽标 / 海报底色统一做白字对比度兜底，海报柔光斑也改用压暗后的颜色）；修复更新页推送 / 彩蛋时海报卡片位置错位（旧海报补上悬浮顶栏让位、与新主视觉同位置同尺寸，撕页结束前锁定滚动），并让更新内容在撕页末段提前入场、与卡片撕页交叠过渡，去掉旧海报到新卡片之间的缩放 / 透明度跳变；首页每日推荐的播放歌曲方格改为采样下方唱片的轻玻璃（不再只是采样全局背景），播放键、章节入口和听歌识曲按钮也改为玻璃；唱片列改为双向无限循环、改用更清透的轻玻璃圆片，不再能滑到尽头；页面导航栈按条目保存状态，设置分类、收藏分段、搜索类型 / 搜索词、歌手页分段在跳转返回后保持原样，不再回到第一组；纯白主题下为底栏 / 分段条的玻璃滑钮补上中性墨色 tint、描边与更强投影（仅纯白生效），避免白色玻璃胶囊在纯白背景上不可见；纯黑主题现在自动强制使用深色界面并同步系统栏图标，不会因系统 / 用户当前是浅色模式而只变成黑色强调色 + 近白背景。**2.2.0 全屏歌词与菜单动画（参考只音 4.7.0，独立重写）：**全屏歌词背景改为「流体封面」——当前封面大半径模糊后以 ±12° 缓慢摇摆、并随 18 秒呼吸周期缩放，换歌 900 / 700ms 交叉淡化，叠加四团不同周期漂移的主题色柔光、斜向流光与顶部光晕（对应只音 AGSL 网格渐变的 Compose 移植版；纯色主题下光斑保持单一主题色，封面之上先压主题蒙层保证白字可读）；逐行歌词改为更适合长时间观看的显示：20sp / 36sp 行高（原 18sp / 32sp，当前行 SemiBold、其余 Medium）；模糊保持 230ms（Android 12+ 使用真实 `BlurEffect`，半径量化 0.25dp）、透明度 520ms、错峰 0–140ms，但层级更克制：当前行 1.06 倍 / 零模糊 / 全不透明，相邻行约 0.97 倍 / 1dp 模糊 / 0.78 透明度，第三行约 0.93 倍 / 4.6dp / 0.69，五条以外收缩到 0.90 倍、最多约 7dp 模糊、0.62 透明度；当前行按 TextMeasurer 预量实际折行高度后对准 40% 锚点；缩放改为进入 / 离开分层弹簧：新当前行用 damping 0.58 / stiffness 280（保留克制过冲），离开当前行和周围行用 damping 0.9 / stiffness 240（稳定落位），仍按距离错峰，不再所有行一起做同一种低阻尼回弹；去掉原先整列 22dp 的橡皮筋位移，改为仅当前行文本的 5dp 局部回稳弹簧（只在播放中相邻单步换行触发；连续快速切行按 0.35 / 0.65 / 1 幅度衰减，回退为前进的 0.7 倍，大跨度 seek 不弹跳）；当前行 KRC 逐字扫光改为 18dp 渐变边缘的柔和遮罩（替换硬 clipRect），未唱部分底墨色从 32% 提亮到 42%，柔和扫光与全文暗部同时存在；当前行指示条弹簧改为 damping 0.68 / stiffness 280；全屏歌词层进入改为 320ms 淡入 + 更明显的弹簧缩放入场（0.92→1）、退出 200ms 淡出缩小。新增可复用锚点玻璃菜单 `GlassAnchoredMenu`：全屏透明 Dialog 承载（不压暗、无系统遮罩、点外部 / 返回关闭），面板从触发胶囊的真实矩形同时缩放 + 平移 + 圆角形变展开（p=0 与胶囊重合，圆角由半高过渡到 32dp），沿用 Mochi Ios27Menu 的开合弹簧节奏（参考 response 0.3s → stiffness 438.65，打开 damping 0.8 / 关闭 damping 0.9，阈值 0.0005）；Frostune 适配为 stiffness 260、打开 damping 0.72 / 关闭 damping 0.9，并把起跳时机改到面板首帧真正绘制完成之后（drawWithContent 的一次性回调，而不是固定等帧）：即使独立 Dialog 首次建窗再慢，也会先把 p=0（与触发胶囊重合）画上屏再开始形变；排序胶囊在菜单渲染期间保持占位但隐藏（alpha=0），面板从它的矩形长出来，收起动画结束后胶囊才重新出现；形状展开到约 14% 后内容才淡入 + 0.94→1 缩放 + 去模糊；面板 250dp 宽、32dp 圆角、强玻璃 + 20dp 投影，优先在触发胶囊下方展开并在空间不足时翻到上方，水平按左右半区对齐并夹回安全区，内容超高时面板内滚动；「收藏 / 我的歌单 / 歌单内歌曲」三处排序菜单全部改用该弹出方式，选中项高亮 + 对勾且点选后立即生效并收起，倒序开关留在菜单内即时生效，原居中排序对话框保留为无锚点时的兜底。
- **2.1.2-bridge（2026-12-31，桥接版）**：更新页升级为双通道协议：旧通道 `update.json` 最高只到本桥接版，桥接版额外读取新通道 `update-next.json`，后续 2.2.0 只向桥接版及更高版本推送；`update-next.json` / `updateCard` 支持内联或远程 `cardUrl` 下发独立重大更新卡片（`core/UpdateCard.kt` + `ui/UpdateMajorCard.kt`，仅白名单字段与原生渲染，失败回退普通卡片）；设置 → 内容 新增「导出数据」，可把收藏、本地歌单、历史、本地歌曲元数据、队列 / 续播、听歌时长、音效与偏好设置导出为 JSON 备份（不包含 token 与设备标识）；更新检查在多个缓存源抢先返回旧版本时会继续等待最新清单。
- **2.1.1（补充三）**：新增启动动画（`ui/SplashScreen.kt`，挂到 `MainActivity`）：按参考稿「Logo 轨道动效还原.html」用 Compose Canvas 原生重画（3.30 秒，全部动画值只在绘制阶段读取）：0–0.34s 粗白环淡入 → 0.34–1.62s 收紧成粗环 → 0.36–1.78s 立体倾斜椭圆轨道上的彗星弧（主弧 + 淡色幽灵弧 + 两颗火花点，绕 4.45 圈并收紧）→ 1.66–1.98s 青色光点蓄力后拉伸撞向中心（带拖影）→ 1.98s 撞击（圆环后坐 / 弹性放大 / 闪光、双冲击波 + 9 颗放射火花、光点挤压回弹）→ 1.74–2.90s 圆环开缺口、收成右半圆并顺时针转到 12 点→6 点后淡出，两道同心扫光弧收尾 → 2.02–2.52s 中心弹出圆形应用图标（ic_launcher_full 裁圆，easeOutBack 回弹过冲 + 主题色柔光）→ 2.92–3.30s 整屏淡出。配色全部跟随当前主题：背景用玻璃渐变 + 三团 aurora，圆环用 ink，轨道颜色从「主题色偏紫 → 主题色 → 偏靛 → 偏青」渐变（冬日主题下自然变成冰雪蓝）；进程级只播一次（旋转屏幕 / Activity 重建不重播）。新增单测 `ui/SplashTimelineTest.kt` 4 个（淡出、图标出现时机、回弹过冲、总时长），共 206 个单测。
- **2.1.1（补充二）**：新增「本地歌曲」功能（导入手机里的音频离线播放）：新增 `data/LocalLibrary.kt`（独立 SharedPreferences `echo_local` 存歌曲列表；`import(context, uris)` 用 MediaMetadataRetriever 读标题 / 歌手 / 专辑 / 时长与内嵌封面 → 480px JPEG 存 `filesDir/local_covers/<md5>.jpg`，读不到标题退回文件名，重复项按 `local:` + md5(uri) 跳过；`remove` 同时删封面文件；`LocalImportResult.message` 给 Snackbar）；`Song` 新增 `localUri` 与 `isLocal`（toJson/fromJson 同步）；PlaybackService 上游改 `DefaultDataSource.Factory`（http 与 content:// 按 scheme 分派），解析器遇到本地歌曲直接用 `localUri`，不走酷狗接口；新增 `ui/LocalSongsScreen.kt`（GlassPage「本地歌曲」：右上「导入」走 OpenMultipleDocuments(audio/*) + takePersistableUriPermission，空态有「选择音频文件」，列表 SongRow showCover 可播放 / 收藏 / 移除，头部「导入」「播放全部」，来源标识 local）；入口：我的页细条列表「本地歌曲（导入手机里的音频）」、设置 → 内容 → 本地歌曲，路由 `Route.LocalSongs`；播放页对本地歌曲跳过在线歌词请求。
- **2.1.1（补充一）**：搜索结果的歌曲列表与歌单详情列表每行左侧显示 44dp 歌曲封面（SongRow(showCover = true)，正在播放时封面上叠暗色 + 白色频谱图标；其它列表仍显示序号）；关于页新增「项目地址」卡片：GitHub 仓库 TARDIS-coder/Frostune（点击用系统浏览器打开 https://github.com/TARDIS-coder/Frostune，右侧主题色值 + 箭头）与开源协议 GPL-3.0；全屏歌词加橡皮筋切换动画：换行时整列歌词先沿滚动方向被拽出 26dp 再由低阻尼弹簧（damping 0.24 / stiffness 240）弹回并反向过冲，当前行放大弹簧 0.8→0.42 阻尼、刚度 260→320（冲过头更明显）。
- **2.1.1**：播放页：叠层封面明显放大（边长上限 232dp → 300dp）并整体偏上（容器底部留 40dp，封面区上/下留白基本对称）；迷你歌词下方加 22dp 间隔，歌名 / 歌手与迷你歌词整体上移 22dp；点歌手名可进歌手主页（有 singerId 才可点，走 Route.Artist）；去掉底部「滑动封面切歌 · 点小歌词看全屏」提示行。
- **2.1.0**：① 修复应用内更新「下载中 · 点击取消」取消不掉（`ApkDownloader.cancel()` 之前只取消协程，阻塞在 `input.read()` 的 OkHttp 请求没被 `call.cancel()`，进度还被循环写回「下载中」；现在取消时直接 `call.cancel()` + 循环内协作检查 + 状态归属校验，临时文件由 `cancel()` 清理，`LegacyInstaller` 同步加固）；② 「版本时间线」入口从关于页移到 设置 → 关于 分区（检查更新下面）；③ 新增 **冬日主题**（设置 → 外观 → 主题 → 冬日）：独立的冰雪配色（冰蓝渐变 + 冰白柔光 + 更霜的玻璃面与雪白亮边 + 冰蓝主色），**不受主题色影响**（选冬日时主题色设置行显示「冬日冰蓝（固定）」），全应用飘雪 + 上下冰霜渐隐覆层，顶栏 / 弹窗标题 / 底部面板拖拽条 / 首页字标 / 设置分组标题都带雪花标；每个玻璃组件（卡片 / 胶囊 / 按钮 / 弹窗 / 底部面板 / 底栏条与选中胶囊 / 分段指示器）上沿都盖一层**有起伏的积雪**（白→冰蓝渐变雪体、三条正弦叠加的雪堆轮廓、冷蓝雪沿落影线、会呼吸闪烁的冰晶星芒，厚度随组件高度与种类错开）。
- **2.1.0（补充）**：检查更新页的「当前版本」海报卡重做为「版本档案卡」——深色主题色渐变底 + 三团柔光 + 同心细环 + 斜向高光 + 星芒点缀，左上 Frostune 字标（VERSION CARD）、右上「当前版本」玻璃小标、中间超大版本号（v2.0.4）+ 签名弧线 + versionCode、底部提示胶囊（版本号带后缀时自动缩小避免溢出；撕页/彩蛋翻转交互不变）；冬日主题下自动切换为专属的「雪夜冰湖」版本卡：深蓝到冰蓝夜空渐变、冰月光晕、落雪与闪烁冰晶、低透明大雪花底纹、底部三层起伏雪丘、上沿不规则积雪，左上雪花标 + WINTER EDITION、右上「❄ 冬日限定」小标，底部提示胶囊落在雪地上用深冰蓝文字。
- **2.0.4**：弹窗不再各自铺一套主题色背景 —— `GlassWindow` 改用灰阶中性背景层（主题色渐变 + 彩色柔光斑只属于主界面 `GlassBackdrop`），Material3 `AlertDialog` 全部换成统一的 `GlassDialog`（磨砂 / 液态同源的玻璃卡片 + 玻璃按钮）；磨砂玻璃面改为「顶高光 → 中部通透 → 底部微暗」纵向渐变 + 上亮下暗的渐变亮边，液态玻璃兜底路径的薄白 tint 与亮边同步改渐变；关于页新增「版本时间线」入口（1.0.0 → 2.0.3 共 26 个版本，含没在 GitHub 发布过的内部版本），GitHub 发布过的版本可「体验此版本」：下载旧版 APK → 本机改包名 `com.echomusic.android.v<versionCode>` + 内置密钥重签 → 系统安装器，新旧共存。
- 2.0.0 与 2.0.1：播放页全套 UI 适配软件外观（背景改为半透明蒙层透出 AppRoot 统一背景；顶栏/歌词圆钮、工具按钮、音质/倍速胶囊全部改用统一的 `glass()`，磨砂玻璃 / 液态玻璃与深浅色、8 套主题色自适应）；全屏歌词显示区域与动效重做（见下「播放器」）；液态玻璃底栏按 CurrentMusicX 重制（见下「底栏风格」）。**2.0.1** 修复液态玻璃底栏的拖拽形变与松手定位（按 CurrentMusicX 的 `DampedDragAnimation` 重写：弹簧跟手、速度液体形变、松手精确吸附最近 tab，非胶囊区域横滑 ≥40dp 切相邻 tab），版本卡片的翻转动画改为绕 Y 轴伪 3D（带透视与侧面压暗），彩蛋推送的更新说明改为普通更新日志。**2.0.2** 检查更新改为并发抢答（先返回可用新版本立即采用，单源 3/4/5s 短超时可取消，已是最新最多再等 1s）；播放页「随机 + 循环」融为播放顺序胶囊；分段切换条升级为液态玻璃滑动指示器（收藏页、设置页顶栏等共用）；彩蛋卡片旋转放慢到 2.6s 并缓慢减速停住；我的歌单新增展示顺序排序胶囊（默认 / 歌单名 / 歌曲数 / 创建者 + 倒序，与我的收藏同一套交互并持久化）。**2.0.3** 检查更新的「下载并安装」改为应用内流式下载 APK（进度条 / 百分比 / 取消 / 失败重试 / 大小校验）并自动调起系统安装器（FileProvider + 安装未知应用权限）；歌单详情页里也能给歌单内的歌曲排序（默认 / 歌名 / 歌手 / 专辑 / 时长 + 倒序，持久化）；全屏歌词背景改为更通透的毛玻璃 + 两团缓慢漂移的主题色柔光 + 上下渐隐；音频增强 / 播放队列 / 音量 / 歌词选项面板改用统一的玻璃底部面板 `GlassSheet`（透明 sheet + 自绘玻璃底板），队列行换成与「我的收藏」一致的玻璃行卡；全局液态玻璃参数向底栏靠拢（更通透、折射与色散更强、霜化更薄、略提亮；Android 12 兜底路径也改走底栏同款「提饱和 → 模糊 → 镜片折射（景深 + 色散）→ 高光 → 内阴影 → 薄白 tint → 亮边」）。

## 功能

| 模块 | 内容 |
| --- | --- |
| 主界面（磨砂玻璃） | 粉蓝紫渐变 + 三块柔光色斑背景；顶栏（Frostune 字标 + 搜索胶囊 + 麦克风 = 听歌识曲）；**每日推荐舞台**（左侧方形播放卡 + 下层横向滑动的圆形唱片，首张唱片缩进 44dp 被方卡压住大半：**把唱片滑到唱片机口松手即播放对准的那张**；点唱片也能播；外部切歌时对应唱片自动吸附进唱片机；方形卡片显示的是**唱片机口当前对准的那张唱片**，与槽位唱片始终一致，播放别的歌单 / 新歌故事 / FM 时不会被当前曲目顶替）；**新歌故事**（横向卡片：歌名/歌手/时长 + 封面 + 虚线分隔 + 专辑，首张为私人 FM 入口）；**双榜单**（两列各 3 首玻璃行卡，当前播放显示波形，点标题进榜单）；推荐歌单横滑；玻璃迷你播放器与 5 项玻璃底部导航（首页 / 榜单 / 搜索 / 收藏 / 我的）；深色模式下自动切换深色玻璃与深色渐变 |
| 听歌识曲 | 主界面右上角麦克风：录 10 秒 8kHz 单声道 PCM（`AudioRecord`，首次需授予录音权限）→ 上传 `/fingerprint.service/v1/music_trackid_mulit`（二进制 body 参与签名）→ 展示最多 3 个候选（封面/歌名/歌手），点一首即播放并跳到播放页；失败/未识别可「再听一次」，中途关闭立即释放麦克风 |
| 收藏（原「喜欢」页） | 底部导航「收藏」页分两段（液态玻璃滑动分段切换条：选中胶囊 spring 滑过去，可按住拖动并随速度拉伸 / 压扁，松手吸附最近一段）：**我的收藏**（玻璃行卡、序号/播放中波形、播放全部、取消收藏；**玻璃搜索框**实时过滤歌名 / 歌手 / 专辑，**排序胶囊**可切「默认（收藏顺序）/ 歌名 / 歌手 / 专辑 / 时长」+ 倒序开关，选择持久化；「播放全部」与点行播放都按当前显示的过滤 + 排序结果；搜索时副标题显示「匹配 M / 共 N 首」）与**我的歌单**（本地歌单 + 我的酷狗歌单，含新建 / 删除 / 移除本地歌单 / 同步刷新 / 导入外部歌单；顶部与收藏一致的**排序胶囊**可切「默认（新建/导入在前）/ 歌单名 / 歌曲数 / 创建者」+ 倒序开关，两段共用并持久化）——歌单部分从「我的」页整体搬来 |
| 我的酷狗歌单 | 收藏 → 我的歌单：登录后同步酷狗自建 + 收藏歌单（`/v7/get_all_list`），深度遍历容错解析（`data.info` 数组 / `data` 直接是数组 / 映射对象都支持，多字段别名），组标题右侧可手动刷新；解析不出但响应有数据时给出「歌单数据无法识别：…」片段而非静默空列表 |
| 发现 | 每日推荐、新歌速递、双榜单、推荐歌单、私人 FM 入口（均已并入上面的主界面） |
| 排行榜 | 全部榜单（3 列网格）→ 榜单歌曲列表，支持分页加载 |
| 搜索 | 酷狗热搜、联想词（防抖）、歌曲 / 歌手 / 专辑 / 歌单 四类结果切换、本地搜索历史 |
| 歌手页 | 头像、歌曲/专辑/粉丝数、播放热门歌曲；热门歌曲分页加载、专辑列表、简介；可分享 |
| 专辑页 | 封面、歌手、发行日期、语言、简介、曲目列表、播放全部；可分享 |
| 歌单 | 歌单/榜单详情：封面、创建者、简介、播放量、播放全部、继续播放（按歌单记住位置）、触底加载更多、**分享**、**收藏歌单内可移除歌曲**；**歌单内歌曲排序**（2.0.3）：列表上方右侧有与「我的收藏」一致的排序胶囊，可切「默认（歌单原有顺序）/ 歌名 / 歌手 / 专辑 / 时长」+ 倒序，选择持久化（`pl_song_sort` / `pl_song_desc`），排序作用于已加载的歌曲，「播放全部 / 点行播放 / 继续播放」都按当前显示顺序 |
| 播放器（1.19.0 HyperOS 风格重写，2.0.0 全套 UI 适配软件外观） | 全屏播放页（Compose 原生，非 WebView）：**流光背景**（2.0.0 起不再自铺不透明底，改为半透明蒙层透出 AppRoot 的统一背景 + 四块漂浮柔光斑 + 斜向光带）；顶栏 收起 / 正在播放 · 歌名 / 歌曲详情ⓘ（玻璃圆钮）；音质胶囊、倍速胶囊、工具行 6 个按钮、空态图标全部改用统一的 `glass()`（磨砂玻璃 / 液态玻璃、深浅色、8 套主题色自适应）；**叠层封面**（后三张=队列接下来的歌；点前卡切下一首，横拖跟手位移 + 倾斜，超 50dp 判上一首/下一首，换歌 pop 回弹；2.1.1 起封面放大到最大 300dp 并整体偏上，歌名 / 歌手与迷你歌词整体上移、点歌手名进歌手主页、底部提示行去掉）；左对齐歌名/歌手 + 音质胶囊（点击切音质）；**迷你歌词单行**（当前行主题色高亮、KRC 逐字扫色、换行上下滑动，点击进全屏歌词，无歌词时点开歌词选项）；**自绘进度条**（主题色渐变已播条 + 流光 + 圆点，点按/拖动定位，拖动放大并显示目标时间）；**工具行** 收藏/评论/音效/音量/分享/队列（音效面板复用设置页 `AudioFxSettingsSection`，音量面板=应用内音量）；**控制行** 播放顺序胶囊（2.0.2 起把「随机」与「循环模式」融合成一枚玻璃胶囊：循环 / 单曲 / 顺序 / 随机 四态轮换，图标 + 文字一起切换）/ 上一首 / 圆形渐变主按钮（播放时外圈涟漪、缓冲转圈）/ 下一首 / 倍速胶囊（点击在 0.5x–2.0x 循环）；底部提示；**全屏歌词层**（1.21.0 重做、2.0.3 优化背景：对全局背景提饱和 + 36dp 大半径模糊的毛玻璃，叠更通透的竖向渐变 + 顶部主题色光晕 + 两团缓慢漂移的紫 / 粉柔光 + 上下渐隐（动画值只在绘制阶段读取）；居中歌词列表当前行放大 1.24 倍并加粗、带主题色下划短条与呼吸背光，相邻行 0.62 / 隔行 0.36 / 更远 0.20 逐级变淡，上下边缘渐隐；KRC 逐字行用主题色**渐变**从左扫到右；点任意一行跳到该行时间；顶栏=歌名/歌手+歌词选项/收起玻璃圆钮；底部极简进度条可点按/拖动定位；返回键先退出）；保留 KRC/LRC 歌词、歌词版本切换/手动搜索/正则过滤、播放队列、淡入淡出、应用内音量、分享、**实时频谱柱（可选）** |
| 歌词选项 | 右上角歌词按钮：当前版本（KRC/LRC）、多候选切换、手动搜索歌词、正则过滤（`正则=>替换` 或仅匹配即删除行） |
| 私人 FM | 免登录可用的个性化电台：自动连播、快播完自动补下一批推荐、喜欢（收藏）、换一首、不感兴趣（本地屏蔽） |
| 断点续播 | 单曲记住上次进度（>5s 且未到结尾 10s 内才续播）、队列/进度/播放模式/来源歌单持久化，冷启动恢复为暂停态不自动出声 |
| 音频增强 | 面板外壳统一：播放页的音效 / 音量 / 播放队列 / 歌词选项面板都走 `components/GlassSheet.kt`（系统 sheet 透明 + 30dp 圆角玻璃底板 + 玻璃化拖拽条，与全局玻璃卡片同源），均衡器滑块改用主题色轨道与 `g.track`；**均衡器**（按设备实际频段数，预设：默认/流行/摇滚/爵士/古典/人声/自定义，拖动频段自动切自定义，dB 增益持久化）、**低音增强**、**响度增强**、**实时频谱（实验，需录音权限）**；设备不支持时静默忽略 |
| 输出设备 | 列表展示系统音频输出（内置扬声器/听筒/有线耳机/蓝牙/HDMI/USB…）并标出当前路由，可刷新、可跳系统声音设置；Android 无法位完美独占输出（已在页内说明） |
| 评论 | 评论总数、头像/昵称/内容/图片/时间/地区/点赞数/回复数；**展开楼中楼回复（可翻页）**、**发表评论与回复（需登录）**、图片大图预览 |
| 歌曲详情 | 播放页 ⓘ 入口：歌曲档案（专辑、发行时间、语言、时长、ID 等，专辑与歌手可点进详情页）、各音质文件情况、**分享**、**收藏到歌单（含新建并收藏）** |
| 音乐云盘 | 我的 → 音乐云盘：登录后查看云盘歌曲（分页）、播放（走云盘地址接口，失败回退曲库地址）、删除文件 |
| 歌单管理 | 我的歌单：**新建歌单**、**删除歌单 / 取消收藏**；播放器/详情页**收藏到歌单**；收藏歌单内**移除单曲**（均需登录） |
| 分享 | 歌曲、歌单、专辑、歌手：系统分享面板（纯文字文案，不含链接）；也可通过系统分享复制 |
| 外观 | 主题（跟随系统 / 浅色 / 深色 / **冬日**）+ **主题色分组**：**渐变主题色 8 套**（极光/暖橙/赤霞/蜜桃/森绿/靛青/紫罗兰/石墨，多色相渐变 + 彩色柔光）与 **纯色主题色 10 套**（**纯白（默认）**/纯黑/纯红/纯橙/纯黄/纯绿/纯青/纯蓝/纯紫/纯粉，整个背景只铺一块平涂纯色、无渐变与光斑，强调色也只用同一颜色），两类在设置页分两行独立选择、选中立即生效、明暗自适应；纯白等极亮颜色在浅色页面会自动校正 Material 强调色可读性，背景与玻璃仍使用原始纯色；换色时**背景渐变、柔光斑、强调色、焦点描边**整套联动（`GlassPalette.kt` 由种子色派生三段渐变与三块柔光斑，纯色主题则改为单色平涂）；**冬日主题**（`ui/theme/WinterTheme.kt` + `ui/components/Winter.kt`）是一套独立冰雪配色：冰蓝三段渐变 + 三块冰白 / 淡蓝柔光、更白更霜的玻璃令牌（雪白亮边 + 冷蓝投影 + 顶部雪霜高光）、冰蓝主色的 Material 配色，**全局飘雪与上下冰霜渐隐**，顶栏 / 弹窗标题 / 底部面板拖拽条 / 首页字标 / 设置分组标题都加雪花标；每个玻璃组件上沿都盖一层有起伏的积雪（ui/components/SnowCap.kt 的 Modifier.snowCap，雪沿由三条不同频率正弦叠加，随组件尺寸与种类变化，带冷蓝雪沿与闪烁冰晶）；冬日下**不受主题色影响**（主题色行显示「冬日冰蓝（固定）」），切回浅色 / 深色 / 跟随系统后恢复所选主题色；全应用统一为磨砂玻璃：所有页面共用同一渐变背景，Material 色板为透明底 + 半透明白 surface + 深墨色文字 |
| 界面质感 | 设置 → 外观 → 界面质感：**磨砂玻璃**（默认，自绘）/ **液态玻璃**（`io.github.kyant0:backdrop`）。液态玻璃把背景渐变录进 `LayerBackdrop`，所有玻璃卡片（迷你播放器、底部导航、首页卡片、歌曲行、我的页各卡、设置卡、搜索框、播放队列行、评论输入条、扫码登录面板…）改由 `drawBackdrop` 绘制：先在外层按形状圆角裁剪，再「提饱和 → 模糊 → 镜片折射（大卡片带边角色散）→ 薄白 tint → 镜片高光 → 1.2dp 亮边」，阴影画在裁剪层之外。覆盖范围：主界面与所有详情页共用同一背景层；独立窗口（扫码登录 / 听歌识曲弹窗 / 播放队列）用 `GlassWindow` 现画一张背景层；播放页把封面模糊背景单独录成背景层，底部进度/控制/工具在液态玻璃下合成一块折射面板（磨砂玻璃下保持原样）。模糊需 Android 12+、折射需 Android 13+，低于 Android 12 时自动退回自绘磨砂玻璃。**1.17.0 起（Android 13+）改为「超光学」单着色器一次完成**（见 [LiquidGlassShader.kt](android/app/src/main/java/com/echomusic/android/ui/theme/LiquidGlassShader.kt)：`ECHO_ULTRA_GLASS_SHADER` + `applyEchoUltraGlass`）：饱和度 → 模糊 → 着色器（逐角圆角的 SDF、边缘斜面折射、边缘色散、按背景亮度自适应的 tint、定向轮廓高光 rim、描边细线 hairline、内发光），不再叠 `Highlight`/白 tint/边框；**2.0.3 起整套配方向液态玻璃底栏靠拢**：三档强度（小胶囊 / 卡片 / 强卡片）的 tint 覆盖率 0.06/0.11/0.18（深色 0.03/0.05/0.08）、折射 30/52/64dp、斜面 13/19/22dp、三档都带边角色散 1/3/5、霜化更薄 1.0/1.9/2.8dp、轮廓高光更亮更宽（浅 0.46/0.42/0.40、深 0.30/0.28/0.26）、整体亮度 1.03；Android 12–12L 或着色器不可用时走底栏同款兜底链（`vibrancy` → 模糊 5/7dp → `lens` 景深 + 边角色散 → `Highlight` → `InnerShadow` → 薄白 tint → 1.2dp 亮边）；**2.0.4**：弹窗不再自带主题色底（`GlassWindow` 现画的是灰阶中性背景层，主界面仍用 `GlassBackdrop` 的主题色渐变 + 彩色柔光斑），`AlertDialog` 统一换成 `GlassDialog`；磨砂玻璃面改成「顶高光 → 中部通透 → 底部微暗」三段纵向渐变 + 上亮下暗渐变亮边（1.2dp），液态兜底路径的 tint 与亮边同样做渐变 |
| 应用更新 | 设置 → 关于 → 检查更新（或关于页「检查更新」按钮）进入独立页面（`Route.Update` / `ui/UpdateScreen.kt`，1.18.0）：先转圈「正在检查更新…」≥500ms，同时并发拉取 `core/AppUpdate.kt` 的 `UPDATE_URLS`（GitHub 仓库根目录 `update.json` 的 8 个镜像（jsDelivr fastly / gcore / cdn、jsd.onmicrosoft.cn、gh-proxy.com / ghproxy.net 代理、raw.githubusercontent、GitHub Pages），单源短超时 3/4/5s 且可取消）：**谁先返回可用的新版本清单就立刻采用**并取消其余请求；只收到「已是最新 / 旧清单」时最多再等 1s（或已有 3 个源都说可用时直接收尾），避免 CDN 缓存旧清单误报「已是最新」；**有新版本**时播放「撕页」转场（旧版本海报卡按二次贝塞尔折线被斜向卷起、卷边白纸带 + 投影 + 折痕阴影，露出下面的新版本区：大字版本号 / 发布日期 / 包大小 / versionCode），随后「更新内容」「亮点抢先看」与「下载并安装」+「复制下载链接」「稍后再说」「重新检查」交错入场；**应用内下载（2.0.3）**：点「下载并安装」不再跳浏览器，改成应用内直接下载 APK（`data/ApkDownloader.kt`，独立 OkHttp 通道流式写盘到 `filesDir/updates/Frostune-<版本>-release.apk`，先写 `.download` 临时文件再改名，按 `sizeBytes` 校验大小，离开页面再回来进度仍在；按钮同步显示「下载中 42% · 点击取消」/进度条/已下载 MB，失败显示原因并可「重新下载」）；下载完成自动调起系统安装器（`FileProvider` 授权 `file://`→`content://`，需要 `REQUEST_INSTALL_PACKAGES` 权限——首次会跳到「安装未知应用」设置页，允许后回来点「安装更新」）；**已是最新**时是一张当前版本的海报卡（1.18.2）+「已是最新版本」+「重新检查」，**失败**给状态卡与「重试」；下载完成后交给系统安装器覆盖安装，不做静默安装。**1.19.0 彩蛋：**「已是最新」页的版本卡片（海报卡）**连续点击 10 次**（两次间隔 ≤1.5s，`core/EasterEgg.kt` 的 `nextTap` 计数）→ 卡片做伪 3D 翻转 3 圈（绕 Y 轴带透视旋转 0→1080°，转到侧面时略暗并轻微放大抬起，2.0.2 起放慢到约 2.6s、末尾长缓出慢慢减速停住）→ 自动切到「发现新版本 **9.9.9**（code 999）」并照常走撕页流程：其实它就是当前版本（`EasterEgg.pushInfo` 生成的清单里更新说明是一份普通更新日志，下载地址指向当前版本的 release APK） |
| 外部歌单导入 | 网易云 / QQ音乐 / 酷狗歌单链接 → 酷狗曲库匹配 → 保存为本地歌单 |
| 设置 | 顶部分类五段（播放 / 外观 / 内容 / 账号 / 关于；液态玻璃滑动分段切换条，可拖拽切换），类内切换带淡入横移动画：播放（默认音质、倍速、淡入淡出、断点续播、应用内音量、清除续播记录、音频增强、输出设备）、外观（主题、主题色、界面质感、底栏风格）、内容（导入外部歌单、清空搜索/播放历史、清除图片缓存）、账号（登录状态与退出）、关于（关于 Frostune、检查更新、版本时间线） |
| 底栏风格 | 设置 → 外观 → 底栏风格：**液态玻璃**（默认，整条折射玻璃 + 滑动高亮胶囊，切换带 spring 过冲）/ **原版**（自绘磨砂玻璃导航条）；与「界面质感」相互独立；Android 12 以下自动用原版；整条支持横向拖动，胶囊跟手、松手吸附到最近 tab。**2.0.0 按 [bileizhen/CurrentMusicX](https://github.com/bileizhen/CurrentMusicX) 的底栏外观与交互完全重制**：64dp 圆形玻璃条（4dp 内边距）、未选中项只有图标+文字（墨色）、选中项图标/文字用主题色；选中项是一枚 56dp 高的玻璃胶囊（玻璃底 + 主题色薄 tint + 按压才出现的镜片折射 / 内阴影 / 高光，画在图标下层）；点按切 tab 时胶囊用 spring(1f,1000f) 临界阻尼滑过去（不过冲）；**按住选中胶囊横向拖动**：`value` 以同样的 spring 跟手（增量累加到目标值再动画），速度由 `VelocityTracker` 采样经 spring 平滑后驱动 ±20% 的液体拉伸/压扁，松手按最近 tab 吸附并精确对齐图标（等 `value` 进入目标 2.5% 范围后才收回按压形变）；按压时胶囊放大到 78/56（CurrentMusicX 的 pressedScale）、整条玻璃横向拉伸 16dp、图标放大到 1.2 倍，并在胶囊处叠一层 Plus 混合柔光（对应 InteractiveHighlight）；在底栏其它区域横向滑动 ≥40dp 切到相邻 tab（对应 rootNavigationSwipe）；拖动时累计位移换算成整条底栏 ≤4dp 的 EaseOut 橡皮筋位移，松手 spring 回 0；每跨过一个 tab 给一次触感 |
| 关于 | 应用图标/版本、「检查更新」玻璃胶囊（进入 `UpdateScreen`）、项目简介、灵感与来源、开源组件、免责声明；**启动动画**：等页面 push 进场停稳（320ms，1.18.1）后图标先在**整屏正中央**（1.18.0 修正：之前取的是顶栏以下内容区中心，比屏幕中心低约 28dp）渐显（约 380ms，带轻微 0.92→1 放大），再平滑移动到顶部位置（约 500ms），到位后其余 9 个元素（含「检查更新」胶囊，1.18.1 补上）按 70ms 间隔依次上滑淡入 |
| 版本时间线 | 设置 → 关于 → 版本时间线（`Route.Timeline` / `ui/TimelineScreen.kt`）：竖线时间轴，按版本从新到旧列出 1.0.0 → 2.1.1 共 29 个版本（`core/AppTimeline.kt` 纯数据）：圆点亮起的 = GitHub 发过 Release（带日期与「GitHub 已发布」徽标），暗的是没发布过的内部版本（只列更新要点）；每条含版本号、一句主题与若干更新要点，当前版本标「当前版本」 |
| 体验过去版本 | 在版本时间线里对 GitHub 发布过的版本点「体验此版本」（`data/LegacyInstaller.kt`）：从 Release 资产地址下载该版本 APK（带进度、可取消）→ `data/ApkRepackager.kt` 本地改写二进制 `AndroidManifest.xml` 的 `package` / provider authorities / 派生自定义权限（组件类名仍用原包名）并把 `resources.arsc` 里的应用名改成「Frostune x.y.z」或「EchoMusic x.y.z」→ 按原压缩方式重打 zip（STORED 条目重新 4 字节 / `*.so` 页对齐，`resources.arsc` 不压缩）→ 用内置旧版体验密钥（`assets/legacy-signing.p12`，`com.android.tools.build:apksig` 签 v2）重签 → 系统安装器；新包名 `com.echomusic.android.v<versionCode>`，可与当前版本同时安装（新旧共存），已打好包的版本再点直接安装；首次需允许「安装未知应用」 |
| 账号（二级页） | 「我的」资料卡点击进入：酷狗账号背景图横幅（拿不到时主题色渐变兜底）+ 头像 / 昵称 / UID / 会员标识 + 右上角刷新；下面是昵称、UID、会员、刷新账号资料、退出登录（未登录时是扫码登录）；登录 / 退出的弹窗从「我的」页搬来。**会员状态**：资料同步时额外查概念版会员接口（`get_union_vip`，失败回退 `batch_union_vipinfo`），`VipParser` 容错判定「已开通 / 未开通 / 没拿到结论」，没拿到结论时保留旧值不清空 |
| 后台播放 | `MediaSessionService` + ExoPlayer：通知栏、锁屏、耳机线控/蓝牙按键、音频焦点、拔耳机自动暂停；`ResolvingDataSource` 按需解析播放地址（云盘歌曲走云盘接口） |
| 我的（磨砂玻璃重绘） | 按设计稿重绘：玻璃顶栏（标题 + 扳手=设置）→ **资料卡**（上半部分展示酷狗账号背景图、拿不到则主题色渐变，1.18.3 起背景条加高到 136dp；悬挂头像 + 昵称/UID + 听歌时长 + VIP 徽标；点击进入「账号」二级页）→ **最近播放卡**（点击进入「最近播放」二级页）+ **状态卡**（登录/会员状态 +「听歌时长统计」开关）→ **听歌时长柱状图**（12 个 2 小时桶 + AM/PM 高亮切换 + 今日总分钟）→ 横向功能卡（音乐云盘）→ 细条列表（导入外部歌单 / 关于此软件 / 支持我们=系统分享）；扫码登录与退出登录已移到「账号」页。我的收藏 / 我的歌单已移到「收藏」页 |
| 最近播放（二级页） | 「我的」页最近播放卡进入：玻璃顶栏 `GlassPage`（标题 + 共 N 首）→ 共 N 首 / 清空 / 播放全部 → 玻璃歌曲行（序号、播放中高亮、收藏、点播），空态提示；原 100 条去重历史与清空操作保持不变 |
| 大屏适配 | 可点击元素带遥控器焦点描边（歌曲行、卡片、歌单/歌手/专辑行、迷你播放条、播放页控件、搜索类型 tab、分段切换条）；内容最大宽度限制居中 |
| 工程化 | Gradle wrapper（8.9）+ GitHub Actions（单测 + lintVitalRelease + 两个变体 APK 产物）+ 249 个 JVM 单测（其中旧版重打包的 2 个集成测试在本机 `dist/` 有历史包时才跑，CI 上自动跳过） |

## 交付物

| 文件 | 说明 |
| --- | --- |
| `dist/Frostune-2.1.2-bridge-release.apk` | 桥接版（v2.1.2-bridge / versionCode 34），仅含更新页升级与数据导出，作为 2.2.0 的前置升级 |
| `dist/Frostune-2.1.1-release.apk` | 正式包（v2.1.1），包名 `com.echomusic.android`，v2 签名（沿用原 debug 密钥，可直接覆盖 1.x / 2.0.x / 2.1.x 升级） |
| `dist/Frostune-2.1.0-release.apk` | 2.1.0 正式包（历史版本） |
| `dist/Frostune-2.0.1-release.apk` | 2.0.1 正式包（历史版本） |
| `dist/Frostune-2.0.0-release.apk` | 2.0.0 正式包（历史版本） |

（1.17.0 / 1.16.0 / 1.15.0 / 1.14.0 / 1.13.0 / 1.12.0 / 1.11.0 / 1.10.0 / 1.9.0 / 1.8.3 / 1.8.2 / 1.8.1 / 1.8.0 的包仍保留在 `dist/` 下，方便对比回退。）

`.github/workflows/android.yml` 已推到 GitHub 并实际跑通（run 52712319702：Set up Android SDK → Unit tests → Lint/assemble → Upload APKs 全部 success）。注意不要换回 `android-actions/setup-android@v3`：它的默认包 `tools` 已被新版 cmdline-tools 移除，且 `packages` 输入会被当整串包名，装包必然失败；现在改用 runner 自带 sdkmanager 显式装 `platform-tools / platforms;android-35 / build-tools;35.0.0`。

## 工程结构

```
.github/workflows/android.yml      # CI：testDebugUnitTest + lintVitalRelease + assembleDebug/Release + 上传 APK
android/
├─ gradlew / gradlew.bat / gradle/ # Gradle wrapper（8.9）
├─ app/build.gradle.kts            # AGP 8.7.3 / Kotlin 2.2.21 / Compose BOM 2025.11.00 / compileSdk 35 / minSdk 24
└─ app/src/main/java/com/echomusic/android/
   ├─ EchoApp.kt                  # Application + 依赖容器（api / repo / playback）+ AudioFx 初始化
   ├─ MainActivity.kt             # 单 Activity，edge-to-edge，主题模式/主题色与系统栏图标
   ├─ data/
   │  ├─ KugouSign.kt             # 签名算法
   │  ├─ KugouClient.kt           # 网关请求封装（默认参数、协议头、x-router、rawGet、无签名 postRaw、二进制 postBytes、带签名二进制 postSignedBytes）
   │  ├─ KugouCrypto.kt           # 云盘/云歌单加解密：AES-128-CBC + RSA(PKCS#1 v1.5) + 云盘 key 签名
   │  ├─ AudioMatchParser.kt      # 听歌识曲响应的容错解析（深度遍历找 hash+歌名）
   │  ├─ UserPlaylistParser.kt    # 用户歌单响应的容错解析（深度遍历找 listid+名称，兼容多种结构/别名）
   │  ├─ ListeningStats.kt        # 本地听歌时长统计（按天 12 个 2 小时桶，纯 JSON 运算）
│  ├─ ApkDownloader.kt         # 应用内更新下载（进度 / 取消 / 失败重试）+ ApkInstaller 安装器封装（2.0.3）
│  ├─ ApkRepackager.kt         # 旧版体验包重打包：改 package / authorities / 权限 + 应用名 + 重新对齐 zip + v2 重签
│  ├─ LegacyInstaller.kt       # 「体验过去版本」：下载历史版本 → 本地改包名重签 → 系统安装器（新旧共存）
   │  ├─ KugouApi.kt              # 搜索/多维搜索/歌手/专辑/歌单/地址/歌词/评论+回复+发表/档案/FM/登录/云盘/歌单管理/听歌识曲
   │  ├─ MusicRepository.kt       # 业务聚合
   │  ├─ PlaylistImporter.kt      # 外部歌单解析（网易云/QQ/酷狗）+ 搜索匹配
   │  ├─ Session.kt               # 设备身份、登录态、音质、主题/主题色、播放偏好、队列快照、续播位置、音频增强、本地歌单
   │  ├─ SongRegistry.kt          # mediaId → Song 进程内登记表
   │  └─ Models.kt                # Song / Playlist / Comment / CommentPage / SongDetail / LyricBundle / QueueState / ArtistInfo / AlbumInfo
   ├─ core/
   │  ├─ ShareText.kt             # 分享文案（纯文本，可单测）
   │  ├─ Share.kt                 # 系统分享面板 / 剪贴板
   │  ├─ AppUpdate.kt             # 更新 JSON 解析与版本比较
   │  ├─ EasterEgg.kt             # 检查更新页彩蛋：连击计数 / 9.9.9 假版本清单（1.19.0）
│  ├─ AppTimeline.kt           # 软件时间线：1.0.0 → 2.1.1 共 29 个版本的发布日期 / 更新要点 / Release 资产（纯数据）
│  ├─ UpdateProgress.kt        # 更新下载进度纯函数（文件名 / 百分比 / 文案）
   │  └─ Format / AsyncState / B64
   │  （主界面在 ui/ 下：HomeScreen.kt 重绘为磨砂玻璃首页；MiniPlayer.kt 重绘为玻璃条；
   │    AppRoot.kt 的 MainScaffold 换成玻璃外壳 + 5 项玻璃底部导航；ui/theme/Glass.kt 是玻璃配色令牌、ui/theme/GlassPalette.kt 是由主题色派生背景渐变/柔光斑的 HSL 纯函数（可单测）、ui/theme/LiquidGlassShader.kt 是 1.17.0 的液态玻璃「超光学」着色器与配方（可单测）、
   │    背景渐变/柔光斑与 Modifier.glass()；ui/components/GlassKit.kt 是波形/播放三角/虚线分隔；
   │    ui/FavoritesScreen.kt 是「收藏」页（我的收藏 / 我的歌单 分段）、ui/MyPlaylistsPane.kt 是我的歌单分段、ui/RecentPlayScreen.kt 是最近播放二级页；ui/components/PageKit.kt 是统一页面顶栏/外壳/玻璃卡片/分段切换条；ui/components/GlassSheet.kt 是统一的液态玻璃底部面板外壳、ui/components/GlassDialog.kt 是统一的玻璃弹窗（替代 AlertDialog）、ui/TimelineScreen.kt 是版本时间线页面、ui/theme/WinterTheme.kt 是冬日主题的独立冰雪配色与玻璃令牌、ui/components/Winter.kt 是飘雪覆层与雪花标）
   ├─ lyrics/                     # LRC / KRC（逐字）解析、KRC 解码、歌词正则过滤
   ├─ player/
   │  ├─ PlaybackService.kt       # MediaSessionService + ExoPlayer（固定 audioSessionId）+ ResolvingDataSource
   │  ├─ PlaybackController.kt    # 状态/操作 + 倍速/淡入淡出/音量/队列持久化/续播
   │  ├─ AudioFx.kt               # 均衡器/低音/响度/Visualizer 频谱 + 输出设备枚举
   │  ├─ AudioCapture.kt          # 听歌识曲录音：8kHz/16bit/单声道 PCM + 实时电平
   │  └─ EqPreset.kt              # 均衡器预设增益曲线（纯函数）
   └─ ui/                         # AppRoot（路由栈）、Home/Search/Mine/Playlist/RankList/Player、Artist/Album/Fm/Cloud、
                                  # Comments/SongDetail/Settings(+SettingsSections)/About/Import、Favorites、RecognizeDialog、扫码弹窗、队列 Sheet、主题与通用组件
```

## 构建

环境：JDK 17、Android SDK Platform 35 + Build-Tools；可访问 `dl.google.com` / `repo1.maven.org`。

```powershell
$env:JAVA_HOME = 'C:\AndroidDev\jdk\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'C:\AndroidDev\sdk'
cd android
.\gradlew.bat :app:testDebugUnitTest :app:lintVitalRelease :app:assembleDebug :app:assembleRelease
```

产物在 `android/app/build/outputs/apk/{release,debug}/`。

## 接口与协议（lite / 概念版）

- 身份：`appid=3116`、`clientver=11440`、`srcappid=2919`；设备 `mid = BigInteger(MD5(MD5(UUID)), 16)`
- 签名：`signature = MD5(salt + 按 key 排序的 "k=v" 拼接 + body + salt)`；`key = MD5(appid + salt + clientver + data)`
- 已对接端点（1.8.0 新增加粗）：
  - 搜索 `/v2/search/song`、`/v2/getSearchTip`、`/api/v3/search/hot_tab`、多维搜索（直连 `complexsearch.kugou.com`）`/v1/search/author`、`/v1/search/album`、`/v1/search/special`
  - 歌手 `/kmr/v3/author`、`/kmr/v1/author/albums`、`/kmr/v1/audio_group/author`；专辑 `/kmr/v2/albums`、`/v1/album_audio/lite`
  - 私人 FM `/v2/personal_recommend`（x-router `persnfm.service.kugou.com`）
  - 推荐 `/v2/special_recommend`、`/everyday_song_recommend`、`/musicadservice/container/v1/newsong_publish`；榜单 `/ocean/v6/rank/list`、`/openapi/kmr/v2/rank/audio`
  - 歌单 `/pubsongs/v2/get_other_list_file_nofilt`、`/v7/get_all_list`、`/v4/get_list_all_file_v3`
  - 播放地址 `/v5/url`；歌词 `krcs.kugou.com/search` + `lyrics.kugou.com/download`
  - 评论 `/commentmain/v1/cmtlist`、**楼中楼 `/mcomment/v1/hot_replylist`**（`childrenid` = 评论的 `special_child_id`、`tid` = 评论 id，已用 `ref/probe21.mjs` 验证）、**发表 `/index.php?r=commentsv3/add`**、**回复 `/index.php?r=commentsv2/reply`**（需登录，未验证）
  - 歌曲档案 `/kmr/v2/audio`；登录 `login-user.kugou.com/v2/qrcode` + `/v2/get_userinfo_qrcode`
  - **音乐云盘** `mcloudservice.kugou.com/v1/get_list`、`/v1/del_files`（AES-CBC 业务体 + RSA 包装 `p`，响应同口令 AES 解密）、`/bsstrackercdngz/v2/query_musicclound_url`（`key = MD5("musicclound"+hash+pid+盐)`）
  - **歌单管理** `/cloudlist.service/v5/add_list`（新建）、`/cloudlist.service/v6/add_song`（收藏）、`/v4/delete_songs`（移除）、`/v2/delete_list`（删除/取消收藏，AES+RSA）
- 外部歌单：网易云 `music.163.com/api/v6/playlist/detail`、QQ音乐 `c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg`、酷狗 collection id
- **听歌识曲** `/fingerprint.service/v1/music_trackid_mulit`（参数 `fpid/area_code/include_unpublish/useid/multi_result`，body 为 PCM 二进制、原始字节参与签名，UA 用 `KuGou/11490 (Android)`；`ref/probe22.mjs` 用合成 PCM 验证接口可达并返回 `{"status":1,"data":{},"pcm_second":".."}`，未识别时 data 为空）
- 不可用（已实测/评估）：`/v3/search/mixed`（`error_code=152`）；`/v1/rcmd_list`（`error_code=20006`）；歌词翻译（`transuid` 恒为 0）

## 验证情况

已做：
- `gradle :app:testDebugUnitTest :app:lintVitalRelease :app:assembleDebug :app:assembleRelease` 全部通过（1.19.0 为 172 单测 0 失败、lintVitalRelease 与双变体打包通过，日志 `.toolchain/build-1.19.0.log`；1.18.3 为 `ref/build36.log`、1.18.2 为 `ref/build34.log`、1.18.1 为 `ref/build32.log`、1.18.0 为 `ref/build31.log`，164 单测 0 失败；1.17.0 为 `ref/build27.log`，156 单测 0 失败；1.16.0 为 `ref/build25.log`，145 单测 0 失败），release 包 `apksigner verify` 通过（v2 方案）
- 1.18.0 新增 8 个单测（合计 164，`ref/build31.log`）：`AppUpdateTest` 重写为 12 个（`update.json` 新字段 `sizeBytes` / `publishedAt` 解析、旧清单缺省值、坏 JSON 与非正 versionCode、`splitNotes` 去项目符号与空行、`decide` 的 Available / UpToDate / 不可用源返回 null、`decideAll` 跳过坏源并取所有可解析源里 versionCode 最大的那份、CDN 缓存旧清单时不误报 UpToDate、`UPDATE_URLS` 候选均非空 / https 开头 / 以 update.json 结尾）；更新源镜像用 `curl` 在本机实测：fastly/gcore/testingcf.jsdelivr.net、jsd.onmicrosoft.cn、gh-proxy.com、ghproxy.net 返回 200，cdn.jsdelivr.net 与 raw.githubusercontent 连接被重置（故排到后面并在前面放可达镜像）
- 1.17.0 新增 11 个单测（合计 156，`ref/build27.log`）：`UltraGlassSpecTest`（tintAlpha / saturation / refraction 三档单调递增，light 小胶囊折射最小且无色散，深色 tintAlpha 更小且饱和度更高，adaptiveTint 浅正深负，6 组 (strong, light, dark) 取值区间合法且两两不同，tint / brightness / rimTail / rimAdded 常量，hairline 对，`EchoUltraGlass.isAvailable()` 在 JVM 上返回 false 不抛）；着色器字符串为 `ref/CurrentMusicX/liquid_glass.agsl` 的副本 + 逐角半径改造（`uRadii` / `roundedBoxDistance4` / `roundedBoxNormal4`）
- 1.16.0 新增 35 个单测（合计 145，`ref/build25.log`）：`FavoritesQueryTest` 19 个（默认顺序不变、歌名/歌手/专辑/时长排序、倒序、空歌手/空专辑恒排最后、关键词过滤含大小写与空白、过滤+排序组合）、`VipParserTest` 15 个（`busi_vip` 对象 / 数组 / v1 列表 / v2 实测的 `{userid:[…]}` map、`main_vip` 的 `vip_type` / `user_type`、字符串布尔、非会员、空与坏数据、到期时间秒/毫秒/日期串）、`ProfileModelTest` +1 个（`//host/{size}/…` 组合）
- 1.16.0 的 VIP 接口在无账号环境只验证了「匿名可直达、错误形态」：`ref/probe25.mjs` / `ref/probe25.out.txt` 记录 `GET /v1/get_union_vip?busi_type=concept` 匿名返回 `status=0, error_code=20010`（参数无效），`POST /v2/batch_union_vipinfo` 匿名返回 `status=1` 且 `data.busi_vip` 是 `{userid: [产品…]}` 的 map（已据此把解析器改成认 map 形态并用该响应做了单测）；**带登录态的两种响应成功形态仍未验证**
- 1.15.0 新增 10 个单测（合计 110）：`KugouRsaRawTest` 4 个用 `ref/rsa-raw-vector.mjs` 生成的向量校验 `/v3/get_my_info` 的 `p`（教材式 RSA 无填充，256 位大写 hex），`ProfileModelTest` 6 个覆盖 `normalizeImageUrl`（补协议 / 替换 `{size}` / 去空白）与 `NavBarStyle` 解析；镜头 / 账号资料接口与拖动交互本身的真机行为仍需你确认
- 1.14.0 改的都是 Compose 层与静态资源（液态底栏、设置分类、页面切换动画、应用图标），没有新增纯函数逻辑，故无新增单测；新增文件 `ui/components/LiquidNavBar.kt`、`res/mipmap-*/ic_launcher*.png`、`res/drawable-nodpi/ic_launcher_full.png`，删除旧的 `mipmap/ic_launcher.xml` 与 `drawable/ic_launcher_foreground|background.xml`，图标由 `ref/make-icons.ps1` 从原图批量生成（`ref/icon-source.png`）
- 1.13.0 只调整信息架构（页面归属与二级页），无新增单测：`MineScreen` 去掉分段 tab 与三个列表、`FavoritesScreen` 改为「我的收藏 / 我的歌单」两段并接入 `MyPlaylistsPane`、新增 `RecentPlayScreen` 与 `Route.RecentPlay`；编译器与 lint 均通过
- 1.12.0 只做界面结构整理与液态玻璃补齐，没有新增单测（改的都是 Compose 层，纯函数逻辑未变），编译器与 lint 均通过
- 1.11.0 的工具链升级（Kotlin 2.0.21 → 2.2.21、Compose BOM 2024.12.01 → 2025.11.00、新增 `io.github.kyant0:backdrop:1.0.0`）只做了编译 + 单测 + 构建验证；**液态玻璃的实际观感与迷你播放器进度条的拖动手感需要真机确认**
- 主界面重绘、唱片机交互、听歌识曲界面与 1.9.0 的全局玻璃统一只做了编译 + 构建验证，**界面观感与交互需要真机确认**（尤其是不同宽度屏幕下双榜单两列、唱片滑到唱片机口的触发时机与吸附手感、半透明 surface 在浅/深色下的可读性、8 套主题色各自的渐变与柔光斑、播放页暗色沉浸与玻璃配色的衔接）
- **172 个 JVM 单元测试**通过：
  - 签名 7、LRC 4、KRC 7、格式化 3、Song JSON/音质 5、外部歌单 6、歌词过滤 7、队列快照 4、均衡器 7、云盘 AES 4、分享文案 5、更新清单 4、识曲解析 6、二进制签名 3、用户歌单解析 8
  - **1.19.0 新增 8 个**：`EasterEggTest`（连点 10 次才触发并清零、未满 10 次不触发、间隔超过 1.5s 重新计数、刚好 1.5s 仍算连续、首次点击从 1 开始、负计数按 0、假版本号 9.9.9/code 999/3 圈=1080°、`pushInfo` 的更新说明与下载地址指向当前版本）
  - **1.19.0 播放页只改 Compose 层**（`PlayerScreen.kt` 全量重写 + `UpdateScreen.kt` 的版本卡片彩蛋交互），纯函数逻辑只有 `EasterEgg`，其余观感/手感需真机确认
  - **1.18.0 新增 8 个**：`AppUpdateTest` 扩到 12 条（新字段解析 / notes 分条 / `decide` 与 `decideAll` 多源决策 / `UPDATE_URLS` 形态）
  - **1.17.0 新增 11 个**：`UltraGlassSpecTest`（超光学材质三档 × 深浅色的取值约束、adaptiveTint 极性、JVM 下 `isAvailable()` 回退 false）
  - **1.16.0 新增 35 个**：`FavoritesQueryTest` 19（排序键 / 倒序 / 空值排后 / 关键词过滤 / 组合）、`VipParserTest` 15（多形态会员响应、判定条件、到期时间）、`ProfileModelTest` +1（`//` 与 `{size}` 组合）
  - **1.9.0 新增 10 个**：HSL 换算（三原色/中性色/色相回绕/读取校验）、浅色渐变足够浅且三色不重、深色渐变足够暗且极光可见、不同种子色给出不同色板、8 套主题色 + 极端种子下通道都在 0..1、默认极光保持设计稿色板、换主题色只替换渐变/极光而不改玻璃面与墨色
  - **1.10.0 新增 6 个**：听歌时长统计 `ListeningStats`（小时→2 小时桶映射与越界夹取、空/坏数据回落全 0、同桶累加且不影响其它日期、短数组补齐与非正秒数忽略、桶索引夹取、超过 14 天裁剪旧记录）
  - **1.11.0 新增 4 个**：界面质感 `AppStyle`（空值/未知值回落磨砂玻璃、GLASS/LIQUID 解析、两套标签互不重复）
- Node 探针（`ref/probe*.mjs`）：验证了本轮新增的听歌识曲接口（`probe22.mjs`：POST 合成 PCM 返回 `status=1`、`data={}`，且 `pcm_second ≈ 字节数/16000` 推断服务端按 8kHz/16bit 解读），评论楼中楼（`probe21.mjs`）；云盘 AES 与识曲签名向量分别由 `ref/aes-vector.mjs`、`ref/sign-binary-vector.mjs` 生成并与 Kotlin 实现逐字节对拍

未验证（需真机 + 账号，由你自行测试）：
- **1.19.0 新播放页的观感与手感**：流光背景 / 四块柔光斑的漂浮与斜向光带力度、叠层封面的位移/透明度层次、封面横拖的跟手度与 50dp 触发阈值（拖到 50dp 内会 spring 回弹，不会切歌）、点前卡切下一首是否容易误触、迷你歌词换行滑动的节奏、进度条点按与拖动的精确度（拖动时圆点放大、时间显示目标时间）、主按钮涟漪与 KRC 逐字扫色、全屏歌词当前行是否停在约 40% 高度且自动居中、深浅色与 8 套主题色下的对比度——都只能在真机上看，想调数改 `PlayerScreen.kt` 里的字号/间距/`PlayerPalette` 的颜色派生即可
- **1.19.0 彩蛋**：在「检查更新 → 已是最新」页连续点版本卡片 10 次（间隔 ≤1.5s）应看到卡片绕 Y 轴伪 3D 翻转 3 圈（约 2.6s，慢慢减速停住）后切到「发现新版本 9.9.9」，再等 2 秒自动撕开（1.20.0 起取消手动点击）；若发现「卡片点 10 下没反应」，多半是点击间隔超过 1.5s 被重置计数（`EasterEgg.TAP_TIMEOUT_MS`）；彩蛋页的「下载并安装 / 复制下载链接」指向当前版本的 release APK 地址（该 release 未发布前点下载会 404，属预期）
- **我的酷狗歌单同步**：`/v7/get_all_list` 的响应结构在无账号环境拿不到真实样本（`ref/probe23.mjs` / `probe24.mjs` 用任意 userid 都会被拒 `error_code=20010`），所以 1.8.3 改成「深度遍历 + 多字段别名」的容错解析。**如果同步后仍然为空或报「歌单数据无法识别：…」，请把冒号后的那段文字发我**，那是响应里 `data` 的前 180 个字符，能直接对齐字段
- **听歌识曲能否真正识别出歌**：接口可达、请求格式与签名已验证，但「真实音乐 PCM → 命中的返回结构」无法在无麦克风/无歌曲样本的环境验证。若识别不出，最可能是采样率假设（当前按探测推断的 8kHz / 16bit / 单声道，见 `player/AudioCapture.kt` 的 `SAMPLE_RATE`）与酷狗客户端实际不符，可改成 16000 再试；响应解析是深度遍历容错（`data/AudioMatchParser.kt`），拿到真实返回后可按实际字段收紧
- 音频增强的实际听感（均衡器/低音/响度）、频谱是否有响应、输出设备列表是否准确（不同 ROM 的 `AudioEffect` 行为差异大）
- 评论发表/回复、音乐云盘列表/播放/删除、新建歌单/收藏到歌单/移除单曲/删除歌单 —— 全部需要酷狗账号登录，我无法验证真实响应字段与权限
- 分享面板、主题色切换、检查更新（已接真实更新源，但只在电脑上用 `curl` 验证了镜像可达，手机端未实测）
- 1.4.0 遗留项：倍速/淡入淡出/音量听感、冷启动队列恢复、续播位置、FM 连播自动补批、全屏歌词手势、遥控器焦点走通、搜索各 tab
- **1.11.0 液态玻璃**：只在「渐变背景 + 柔光斑」这一层上做模糊/折射（背景层由 `AppRoot` 用 `layerBackdrop` 录制；页面内容本身不参与折射），模糊要 Android 12+、镜片折射要 Android 13+，低版本以及独立 Window 里的听歌识曲弹窗自动退回自绘磨砂玻璃；液态玻璃的 tint（薄白 10%–30%）与高光强度是否够通透、可读性如何，需要在真机上按浅/深色和 8 套主题色切一遍
- **1.11.0 迷你播放器进度条**：新增点击定位 + 按住拖动（拖动期间只移动圆点不做 seek，松手才 `seekTo`），真机手感与“点进度条不会误触打开播放页”需确认
- **1.12.0 液态玻璃补齐后的观感**：播放页底部玻璃面板（折射封面模糊背景）、弹窗（扫码登录 / 听歌识曲）与播放队列里 `GlassWindow` 现画背景层的效果、以及边角色散是否过艳，都只能在真机上看；若觉得太重/太淡，可调 `Glass.kt` 里 `liquidGlass()` 的 tint（0.12–0.34）、`blurRadius`、`refraction`、`borderAlpha` 几个数
- **1.12.0 页面顶栏统一**：About/Album/Artist/Cloud/Comments/Fm/Import/Settings/SongDetail/Playlist/RankList 都换成了 `PageTopBar`/`GlassPage`（RankList 在 tab 下不显示返回键），顶栏高度与内边距一致；顺带给返回/分享按钮补了遥控器焦点环，真机上走一遍返回与分享按钮的焦点手感
- **1.13.0 信息架构调整**：底部导航第二项文案由「喜欢」改为「收藏」（图标不变）；「收藏」页的「我的收藏 / 我的歌单」分段切换与「我的歌单」里的本地/酷狗歌单、新建、删除、导入入口都只做了编译验证，需要真机点一遍；「我的 → 最近播放」现在是新页面（`Route.RecentPlay`），返回键/遥控器返回回到「我的」页、清空历史与播放全部都需确认
- **1.14.0 液态玻璃底栏 / 设置分类 / 页面动画 / 新图标**：液态底栏在真机上的观感（整条折射强度、滑动胶囊的色散与高光、深浅色和 8 套主题色下的可读性）需要确认；底栏默认是「液态玻璃」，在 设置 → 外观 → 底栏风格 里可切「原版」对比；设置页 5 段分类在遥控器焦点下的切换（`GlassSegmentedTabs` 在 5 段时的宽度）与各分类滚动位置需点一遍；路由 push/pop 与 tab 切换动画的方向、时长（180–280ms）是否顺滑需确认；新桌面图标在 Android 14 的圆形/圆角裁切下是否合意（自适应前景按 108dp 满幅绘制，桌面会裁掉约 1/3 边缘）也需看一眼
- **1.15.0 液态底栏拖动 / 账号背景图与头像 / 账号二级页 / 关于页入场动画**：底栏横向拖动的跟手与松手吸附手感（拖到相邻 tab 会不会误触发旧 tab 点击）需真机确认；账号头像与背景图依赖 `/v3/get_my_info` 返回的字段别名（`pic`/`user_pic`、`bg_pic`/`background_pic` …）——如果登录后头像仍为空或背景图仍是渐变，请把「账号」页刷新后的提示或接口原始返回的 `data` 字段名发我，我按真实字段收紧映射；账号页横幅在浅/深色与 8 套主题色下的可读性、关于页 70ms 交错入场动画在电视盒子上是否顺滑也需确认
- **1.18.3 我的页背景条加高 / 检查更新页卡片美化**：「我的」资料卡上半部分现在 136dp 高（原来 90dp），要看背景图露出的内容是否合适（想再高/再矮改 `MineScreen.kt` 的 `COVER_HEIGHT`，悬挂头像的 `padding(top = 100.dp)` 要跟着 = COVER_HEIGHT − 36dp）；检查更新页的新版卡（NEW 徽标 / 渐变版本号 / 元信息标签）、海报卡（圆环 + 高光）、更新内容卡（图标 + 条数 + 序号 + 分隔线）、亮点卡（水印序号 + 短线）、渐变主按钮与「已是最新」卡片的排版在白/深色与 8 套主题色下的观感、是否拥挤或对比不足需目测（渐变色来自 `posterColors` / `ctaColors` 两处 lerp 系数）
- **1.18.2 关于页胶囊入场 / 检查更新页手感**：关于页「检查更新」胶囊现在应当连壳带字一起淡入上滑（之前壳先出现）；「检查更新」页有新版本时应当**停在旧版本海报**上等你点，点一下才撕（要改回自动撕：把 `UpdateScreen.kt` 里 `LaunchedEffect(ui, peelRequested)` 的 `if (!peelRequested) return@LaunchedEffect` 去掉即可，或改成延时节自动触发）；撕完后「更新内容 / 亮点抢先看 / 下载并安装」应逐个上滑淡入而不是整体跳出；海报卡面应当不透、下面的新版本卡不再透出来；「已是最新」是一张当前版本海报卡 + 重新检查
- **1.18.0 检查更新页 / 撕页转场 / 玻璃更透明 / 关于页起始居中**：新版检查更新页的「检查中 spinner → 旧版本海报斜向撕页（折线裁剪 + 卷边白纸带 + 投影 + 折痕）→ 新版本区 → 更新内容 / 亮点抢先看 / 下载并安装交错入场」整套动效只在真机看得到（Canvas 绘制与 2.4s `PeelEasing` 节奏，撕不到位或太快可调 `PEEL_MS` / `PeelEasing`）；「下载并安装」跳浏览器、复制下载链接、稍后再说与重新检查要真机点一遍；8 个更新源在手机网络下是否可达（jsDelivr 系列与加速代理优先，raw / GitHub Pages 兜底）需真机实测；液态玻璃 tintAlpha 降到 0.08/0.16/0.26（深 0.04/0.07/0.11）后卡片/胶囊/弹窗的可读性（尤其播放页深色玻璃面板与搜索框里的文字）需目测，过淡就把 `LiquidGlassShader.kt` 的 `TintAlphaLight/Dark` 调回一些；关于页图标起始点改为整屏中心后是否真正居中也要看一眼
- **1.17.0 液态玻璃超光学升级**：本机只能编 + 跑单测，**着色器的 AGSL 真机编译与实际观感必须真机确认**（Android 13+ 才走超光学；若液态玻璃变成「只有模糊、没有折射/描边」，说明 `EchoUltraGlass.isAvailable()` 为 false 或效果链内抛异常走了 `lens()` 兜底——请抓 `adb logcat` 里 `RuntimeShader` / `Shader` / `IllegalArgumentException` 的报错发我；若出现原生崩溃请发 tombstone）。观感上重点看：浅色粉蓝紫背景上 48/60dp 折射与 0.26–0.38 白 tint 会不会太「厚」、深色 0.07–0.17 是否够通透、边缘色散 2.5/4.5 与 rim 0.40–0.45 是否过亮、hairline 0.25/0.75 在高对比背景上的观感、评论输入条（只圆上面两角）底边与角上的描边是否正常；这些只需在 `ui/theme/LiquidGlassShader.kt` 的 `echoUltraGlassSpec` 数组里调数，不用改着色器
- **1.16.0 收藏搜索与排序 / 唱片机对齐 / 概念版 VIP / 关于页新动画**：收藏页的玻璃搜索框（输入法、清除按钮）、排序弹窗（玻璃材质、倒序 `Switch`、点「完成」关闭）、重启后排序方式保持、中文在 Android ICU 下的拼音序、「播放全部」/点行后的播放队列是否就是当前显示的过滤 + 排序列表需真机确认；唱片机卡片是否始终等于槽位唱片（从 FM / 新歌故事 / 榜单切歌后的吸附、松手回吸的 2dp 阈值会不会抖动）、卡片播放键在「对准的唱片不是当前曲目」时起播该唱片；**概念版 VIP**：真实账号登录后「我的 / 账号」页是否显示 VIP 已开通（若仍显示未开通，请把 `data/VipParser` 需要对的原始响应字段名发我）、会员过期后能否清回未开通、带 token 的 `get_union_vip` 成功形态与 `batch_union_vipinfo` 兜底路径；关于页新动画的居中起点（不同分辨率 / 刘海屏）、动画期间滚动、深色模式与快速进出页面

## 已知限制

- 未登录时只能播放免费歌曲；高品/无损需要会员权益，解析失败会降级到标准音质
- 歌词翻译未实现（酷狗概念版无公开翻译接口）；歌词过滤为纯文本替换，被修改的行不再保留逐字高亮
- **音乐云盘不支持上传**，只能查看/播放/删除；听歌识曲是「服务端识别」方案（上传原始 PCM，不做本地指纹），采样率 8kHz 为探测推断，识别率有待真机确认
- 云盘/歌单管理的响应字段按多个别名容错解析（无法在无账号环境验证真实字段名），失败时会给出接口错误信息
- 更新检查依赖公开仓库 [TARDIS-coder/Frostune](https://github.com/TARDIS-coder/Frostune) 根目录的 `update.json`（`core/AppUpdate.kt` 的 `UPDATE_URLS`：8 个镜像任意一个可达即可；发新版时改这份清单的 `versionCode` / `versionName` / `notes` / `apkUrl` / `sizeBytes`）；全部不可达时页面给出「检查更新失败」与重试；清单格式错误版本时以第一个可解析的源为准；jsDelivr 对分支引用（`@main`）的缓存最长约 12 小时（本次实测发 1.18.1 后 Pages / ghproxy.net 立刻是 22，jsDelivr 还停在 21），所以检查更新是「并发拉 8 个源取 versionCode 最大」，只要有一个源是新的就不会漏版本
- 分享文案只有文字，不含酷狗链接（链接格式未验证，不放打不开的地址）
- 概念版 VIP 状态走 `kugouvip.kugou.com/v1/get_union_vip?busi_type=concept`（拿不到结论时回退 `v2/batch_union_vipinfo`），响应字段按多种形态容错解析（`data/busi_vip` 对象 / 数组 / `{userid:[…]}` map，`main_vip` 的 `vip_type` / `user_type` 等）；**带登录态的成功响应无法在无账号环境验证**，若登录后仍显示未开通请提供原始响应的字段名。会员查询失败或没给出结论时会保留已保存的状态，不会误清；明确判定为非会员（`resolved=true` 且 `isVip=false`）才会清回未开通
- 输出设备「当前路由」在 Android 12 以下退化为「扬声器 / 有线耳机」的粗判断；Android 不支持位完美独占输出
- 实时频谱依赖 `Visualizer` 与录音权限，部分 ROM/模拟器上不可用（开启失败会自动关闭）
- 断点续播：进度每 ~4 秒或切歌/暂停时写入；强制杀进程可能丢最后几秒
- 外部歌单导入只支持网易云 / QQ音乐 / 酷狗公开歌单，最多 200 首
- 播放页保留「封面模糊 + 暗色渐层」的沉浸式背景（歌词可读性需要），不做成半透明玻璃，但配色已换成与深色玻璃同族的中性色，强调色跟随主题色
- 全应用「玻璃」统一的方式是：色板层面半透明 + 共享组件级 `glassBackground()`；少数历史页面里的自定义 `Surface`/`Box` 仍只有半透明底、没有顶部高光与白描边（观感接近但并非每一块都是完整玻璃卡）
- release 包沿用 debug 签名（个人侧载用途）
- CI 工作流需要推送到 GitHub 后由 Actions 实际运行；本机未安装 GitHub 侧验证工具
- 液态玻璃「超光学」材质只在 Android 13+（`RuntimeShader`）生效：源码为 chen08209 上游 `liquid_glass.frag` 的 AGSL（GPL-3.0-only，经 CurrentMusicX 适配），本应用照搬并按 Compose 坐标系重算 uniform、把面板 SDF 改成逐角半径（注释里写明来源与改动）；着色器在本机无法执行验证，靠 `EchoUltraGlass.isAvailable()` 探测 + `runCatching` 回退兜底；材质参数集中在 `echoUltraGlassSpec`，真机观感不对时只调数

## 来源与许可

- 界面灵感与交互参考桌面端 [hoowhoami/EchoMusic](https://github.com/hoowhoami/EchoMusic)（GPL-3.0）
- 接口协议参照 [MakcRe/KuGouMusicApi](https://github.com/MakcRe/KuGouMusicApi)（MIT）
- 液态玻璃基础库 [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（Apache-2.0，`io.github.kyant0:backdrop:1.0.0`）
- 液态玻璃「超光学」着色器：`liquid_glass.frag` @ chen08209 上游 commit `7fd417f`，经 [bileizhen/CurrentMusicX](https://github.com/bileizhen/CurrentMusicX) 适配为 Android `RuntimeShader`（**GPL-3.0-only**），本应用在 `ui/theme/LiquidGlassShader.kt` 中照搬并做了逐角半径改造。分发本应用时请一并遵守 GPL-3.0 的相应要求

## 免责声明

仅供学习与交流使用。音乐版权归酷狗音乐及版权方所有；接口来自第三方逆向整理，可能随时变更或失效；请勿用于商业用途或大规模分发。
