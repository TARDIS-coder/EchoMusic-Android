# Frostune

**Frostune** 是一个简约的第三方 **酷狗概念版**音乐客户端（非官方），使用 Kotlin + Jetpack Compose 原生实现。

- 设计参考：[hoowhoami/EchoMusic](https://github.com/hoowhoami/EchoMusic)（GPL-3.0）
- 酷狗接口协议参考：[MakcRe/KuGouMusicApi](https://github.com/MakcRe/KuGouMusicApi)（MIT，lite / 概念版模式）
- 技术栈：Kotlin 2.2 · Jetpack Compose / Material 3 · Media3（ExoPlayer + MediaSessionService）· OkHttp · Coil
- 液态玻璃：[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（`io.github.kyant0:backdrop`）
- 底部导航交互参考：[bileizhen/CurrentMusicX](https://github.com/bileizhen/CurrentMusicX)（GPL-3.0，按本项目技术栈独立重写）

当前版本：**2.2.0**（versionCode 35，正式版）

- 安装包标识：`com.frostune.android`
- 下载：[GitHub Releases · v2.2.0](https://github.com/TARDIS-coder/Frostune/releases/tag/v2.2.0)
- 旧版包名 `com.echomusic.android` 与新包是两个独立应用。旧数据请先在旧版 **设置 → 内容 → 导出数据**，再在新版 **设置 → 内容 → 导入数据**。

## 主要功能

- **播放与媒体库**：本地 / 在线播放、MediaSession 后台播放与通知栏控制、音乐云盘、私人 FM、播放队列、断点续播、倍速、淡入淡出、应用内音量。
- **发现与搜索**：每日推荐、新歌、榜单、推荐歌单、热搜 / 联想词 / 搜索历史，歌曲、歌手、专辑、歌单四类搜索。
- **详情页面**：歌手、专辑、歌单、歌曲详情、评论与楼中楼回复、听歌识曲、外部分享。
- **歌词**：LRC / KRC 逐字歌词，歌词搜索、版本切换、正则过滤、全屏沉浸歌词与逐字扫光。
- **音频增强**：均衡器、低音 / 响度增强、实时频谱（实验）、输出设备列表。
- **主题**：
  - 主题明暗：跟随系统 / 浅色 / 深色；
  - 应用主题：默认 / 冬日 / **白猫日和**；应用主题会接管主题色、界面质感与底栏风格；
  - 主题色：8 套渐变主题色 + 10 套纯色主题色；纯色主题使用平涂背景；
  - 界面质感：磨砂玻璃 / 液态玻璃。
- **白猫日和**：12 张角色插画、全页面重排、插画头图与纸卡界面、专属首页 / 底栏 / 迷你播放器 / 启动画面 / 更新页卡片、深色歌词角色背景。
- **数据**：收藏、播放历史、搜索历史、本地 / 导入歌单、本地歌曲、播放队列、续播位置、FM 不喜欢、听歌时长与音效设置可在 JSON 备份中导出 / 导入。
- **更新**：双通道更新清单、应用内 APK 下载安装、重大更新卡片、版本时间线；2.2.0 起“已是最新”页也会展示当前版本的完整更新内容。
- **设置**：播放、外观、内容、账号、关于五个分类；支持本地歌曲、外部歌单导入、账号资料同步与数据迁移。

## 构建

要求：JDK 17、Android SDK Platform 35 与 Build-Tools 35；首次构建需要可访问 Maven 仓库。

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest :app:lintVitalRelease :app:assembleRelease
```

Linux / macOS 使用 `./gradlew`。产物位于 `android/app/build/outputs/apk/release/`。

GitHub Actions 工作流位于 [.github/workflows/android.yml](.github/workflows/android.yml)，会在推送到 `main` 时执行单测、Lint 和 APK 构建。

### Release 签名

release 签名从 **不入库** 的 `android/keystore.properties` 读取：

```properties
storeFile=F:/path/to/your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

- 未放置该文件时构建会回退到 debug 签名，仅适合本地开发；
- 正式发行必须使用独立 release keystore；
- keystore 与密码文件不要提交到 Git，并请单独离线备份；同一包名的后续版本必须使用同一把密钥。

## 工程结构

```text
android/app/src/main/java/com/echomusic/android/
├─ EchoApp.kt / MainActivity.kt   # Application 容器、单 Activity、启动与主题
├─ data/                          # 酷狗 API / 客户端、Session、本地库、导入导出、更新下载
├─ core/                          # 更新清单、版本时间线、分享、格式与纯函数工具
├─ lyrics/                        # LRC / KRC 解析与歌词过滤
├─ player/                        # MediaSessionService、ExoPlayer、播放控制、音效
└─ ui/                            # AppRoot 路由栈与各页面
   ├─ theme/                      # 玻璃、液态玻璃、白猫日和与冬日主题
   └─ components/                 # 页面壳层、卡片、弹窗、迷你播放器、底栏、插画组件
```

关键模块：

- `player/PlaybackService.kt`：MediaSessionService + ExoPlayer；
- `player/PlaybackController.kt`：播放状态、队列、续播、音量与音效；
- `data/Session.kt`：本地偏好、登录态与持久化；
- `ui/AppRoot.kt`：主导航、路由栈与底部播放条；
- `ui/PlayerScreen.kt`：播放页与全屏歌词；
- `ui/theme/AnimeTheme.kt`：白猫日和主题；
- `ui/theme/LiquidGlassShader.kt`：液态玻璃着色器。

## 更新与数据迁移

更新检查读取仓库根目录的两个 JSON：

- [update-next.json](update-next.json)：新通道。2.1.2-bridge 及更高版本优先读取；目前指向 2.2.0；
- [update.json](update.json)：旧通道，仍指向 2.1.2-bridge，供旧客户端升级到桥接版。

更新卡支持 `standard` 与 `major` 两种类型。2.2.0 的远端更新卡使用 `kind: major`、`badge: 重大更新`，并在更新页展示完整的 20 条更新说明。

数据备份：

- 导出的 JSON 不包含酷狗登录 token、设备标识等凭证；
- 导入时会先校验格式与 schema，并显示覆盖数量摘要，确认后再恢复；
- 旧版 `themeMode=WINTER` 会映射为 `appTheme=WINTER`；
- 登录状态保持不变，仅当前登录同一账号时同步昵称、头像、背景与会员标识。

## 已知限制

- 本应用是非官方个人项目，与酷狗音乐官方无关联；接口可能随服务端调整而变化。
- 云盘仅支持查看 / 播放 / 删除，上传需在酷狗概念版 App 内完成；部分内容或音质需要登录 / 会员权益。
- 音乐云盘、歌单管理等响应字段按多种别名容错解析，特殊响应结构可能无法识别。
- 外部歌单导入支持网易云、QQ 音乐、酷狗；其余平台暂不支持。
- 听歌识曲依赖服务端识别与录音权限，实际识别率受音频质量影响。
- 实时频谱 / 均衡器等音频能力依赖设备支持，不支持时自动降级。
- 更新检查会并发读取多个镜像并取 `versionCode` 最大的一份；jsDelivr 等 CDN 可能短时间缓存旧清单。
- 新包名与原包名不可原地升级；迁移数据需要使用导出 / 导入功能。

## 来源与许可

- 项目代码以 [GPL-3.0](https://www.gnu.org/licenses/gpl-3.0.html) 开源。
- 参考项目及第三方依赖的许可信息见各自的仓库说明。
- 2.2.0「白猫日和」主题使用 12 张用户提供的角色插画，不声明任何第三方开源授权，素材权属以提供者为准；其中雪地插画在应用资源中裁去了左侧水印区域。正式公开分发前请确认素材的分发权利。

## 免责声明

Frostune 是非官方的个人学习项目，与酷狗音乐官方无任何关联。所有歌曲、歌词、评论等内容与版权均归酷狗音乐及其权利人所有。本应用不存储、不传播任何音频文件，仅调用公开接口进行播放与展示。请勿用于商业用途；如相关权利人认为内容不当，请联系项目删除。
