# 言叶 · Kotoba (`v1.4.0`)

[![GitHub Release](https://img.shields.io/github/v/release/w3274344689-create/Kotoba?style=flat-square&color=1C6A64&label=Release)](https://github.com/w3274344689-create/Kotoba/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/w3274344689-create/Kotoba/ci.yml?branch=main&style=flat-square&label=CI)](https://github.com/w3274344689-create/Kotoba/actions/workflows/ci.yml)
[![Android](https://img.shields.io/badge/Android-6.0%2B%20(API%2023--35)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/w3274344689-create/Kotoba/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

一款极致轻量（约 **2.96 MB**）、**离线优先**、内置 **5 套日系差异化氛围主题** 的 Android 日语五十音、JLPT N5–N1 主动回忆背词与歌词学习应用。

> **立即下载正式版 APK**：前往 [**GitHub Releases 最新版本页**](https://github.com/w3274344689-create/Kotoba/releases/latest) 下载 `Kotoba-v*.apk`，直接安装即可在 Android 6.0+ 手机、折叠屏与平板上使用（升级覆盖安装自动保留全部 FSRS 记忆曲线）。

---

## 界面预览

> 将实机截图放入仓库 `docs/screenshots/` 目录后即可自动展示。

| 首页与主动回忆背词 | 歌词注音与同步跟唱 | 日系藏书票分享海报 | 洞察与 30 天热力图 |
| :---: | :---: | :---: | :---: |
| ![背词页预览](docs/screenshots/home_recall.jpg) | ![歌词跟唱页预览](docs/screenshots/lyrics_study.jpg) | ![藏书票海报预览](docs/screenshots/share_poster.jpg) | ![洞察热力图预览](docs/screenshots/insights_heatmap.jpg) |

---

## 核心特性

- **全量离线词库（`kotoba_content_v4.db`，3.84 MB）**
  - **Stage 0 五十音**：104 个假名（46 清音 + 25 浊/半浊音 + 33 拗音），内置矢量笔顺动画、速度感应毛笔描红画板（「上一个/下一个」连练整行）与新手清音分课节奏。
  - **JLPT N5–N1 全量 8,154 词**：`N5 (726) · N4 (695) · N3 (2,109) · N2 (1,877) · N1 (2,747)`，覆盖 18 语境场景 × 7 词性结构，每词均含按拍（Mora）精准标注的东京声调核、词性活用变形、地道例句、语境挖空与记忆提示。
- **导入歌词学日语（词库 → ♪ 歌词学日语）**
  - 支持剪贴板一键粘贴歌词或导入 `.lrc` / `.txt` 文件，自动解析时间戳与双语歌词；纯日文歌词支持**一键自动补全中文译文**并永久离线保存。
  - **离线 8,154 词活用还原与振假名注音**：自动还原五段/一段/する动词与い形容词活用形，在汉字上方标出假名注音，点词即查声调核与释义。
  - 支持**关联本地音频（MP3/FLAC）同步居中自动滚词跟唱**、点击时间轴跳句、**单句 A-B 复读**与 `0.75x` 慢速跟读。
  - 支持**歌词挖空跟练**、**一键离线缓存全曲句读**（删歌自动清理）与**本歌词单一键转入 FSRS 主动回忆复习**。
- **双层去重离线日语语音系统**
  - 自动核验本机真实离线日语 TTS 引擎（过滤谎报支持日语的厂商占位引擎，并配 `1.2s` 静默看门狗自动接管）；同时提供「自动检测引擎 / 内置日语（离线优先）」一键切换。
  - **分级离线语音包按需下载**：洞察页支持按阶段下载五十音 104 假名与 JLPT N5–N1 离线语音包（支持暂停续传、SHA-256 全局去重、单包独立卸载 GC）；平时随手听播自动缓存并设 **30 MB LRU 硬上限**，防止空间膨胀。
- **FSRS-5 间隔重复 + L1–L4 主动回忆引擎 + 自动错题本**
  - 首页顶部一键切换备考起点（`50音起 / N5 / N4 / N3 / N2 / N1`），每日队列容量（5–40 词）与目标留存率（82%–96%）可调。
  - 复习流支持**拼写题键盘回车直接提交**、揭晓后**常速 / 慢速 `0.7x` / 读例句**切换、**撤回上一题评分**、中途防误退确认、**「重来」错词局内回炉**与完成页**「再来一轮」**。
  - 自动聚合遗忘或偏难词条生成**高频错题本**，配合**生词本**随时发起专项扫盲训练。
- **5 套日系差异化氛围主题 & 6 套藏书票战报海报**
  - 内置「和纸墨竹 / 绯樱和纸 / 江户蓝染 / 金秋红叶（黑金漆器）/ 莫奈动态」5 套独立视觉体系（涵盖底纸纹样、圆角与线框材质、衬线/无衬线字体、Hero 矢量插画与 120Hz GPU 和纸墨晕切题转场）。
  - 提供「今日战报 / 连续打卡 / 进阶里程」3 套模板 × 6 套艺术风格（自动联动当前主题，含新增「漆金秋枫」），纯本地 Canvas 实时渲染 `1080×1440` 高清海报，支持零权限保存相册与一键分享。
- **洞察可视化与本地无权限备份**
  - 30 天学习打卡热力图、连续学习天数（Streak）、JLPT 分级掌握进度条与 FSRS 稳定性分布。
  - 基于 Android SAF 文件选择器的 **JSON 进度导入/导出**（无需存储权限），换机不丢记忆曲线。
- **纯净零后台 + 120Hz 原生阻尼**
  - 最终合并清单 **0 个 `<service>`、0 个 `<receiver>`**；退后台自动解绑远程 TTS 服务、暂停下载与歌词播放器、挂起生命周期数据流并释放 SQLite 缓存内存。
  - 自动解锁 120Hz/144Hz 原生高刷，采用 VSync 亚像素浮点阻尼、GPU 硬件图层缓存与 Compose 1.8，支持 Android 6.0+（API 23–35）。

---

## 联网与隐私说明

**言叶**的核心定位是 **「离线优先（Offline-First）」**：词库检索、五十音描红、FSRS-5 排期、主动回忆复习、歌词振假名与活用解析、本地音频跟唱、海报渲染与 JSON 备份**全部 100% 离线运行**。

应用在 `AndroidManifest.xml` 中仅声明了按需使用的 `INTERNET` 权限（且强制 `android:usesCleartextTraffic="false"` 禁用明文 HTTP），**不包含任何账号系统、埋点统计、广告 SDK、崩溃上报或后台静默联网**。经代码审计，应用内仅在以下 **2 个用户主动触发的可选兜底场景**发起 HTTPS 请求：

| 场景 | 代码位置 | 触发条件 | 调用接口 / 服务类型 | 发送内容 | 离线持久化与断网/失效降级 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **在线日语发音兜底与离线语音包下载** | `AndroidTtsAudioPlayer.kt`、`OfflineAudioStorage.kt` | 仅当本机无真实离线日语 TTS（或用户手动选「内置日语」），播放**本地尚未缓存**的发音，或用户主动点击下载「分级离线语音包 / 歌词离线全曲」时触发 | 按优先级依次尝试 3 个公开 HTTPS 语音源：<br>1. 有道词典日语语音（`dict.youdao.com/dictvoice`）<br>2. 百度翻译日语 TTS（`fanyi.baidu.com/gettts`）<br>3. Google Translate TTS（`translate.googleapis.com/translate_tts`） | 仅发送待朗读的日语文本，不附带设备信息或学习记录 | 采用双层去重本地存储：主动下载的分级离线包与歌词全曲句读持久化于 `filesDir/kotoba_offline_packs/`（支持单包卸载 GC）；平时随手点播缓存在 `cacheDir/kotoba_audio_cache/`（硬上限 30 MB LRU 自动清理）。已缓存音频优先 0 流量离线播放；全部源不可用或断网时静默不崩溃并弹出轻提示。 |
| **歌词一键补全中文译文** | `LyricsTranslator.kt` | 仅当用户在「歌词学日语」中导入了纯日文歌词，并**主动点击「一键翻译」按钮**时按批（每批最多 12 行）触发 | HTTPS POST 请求有道移动版网页翻译接口（`m.youdao.com/translate`，`JA2ZH_CN`） | 仅发送当前歌曲缺失译文的日文歌词行，不附带歌名或设备标识 | 翻译完成后立即将双语内容写回本地私有歌单文件（`kotoba_lyrics_songs.json`），后续查阅完全离线。若断网、超时（6s/9s）或上游页面结构变更导致失败，保留原日文歌词不覆盖并弹出轻提示；用户也可随时直接粘贴双语 `.lrc` / 文本歌词，不影响离线注音、查词、挖空与 FSRS 复习。 |

> 说明：仓库中的 `scripts/enrich_with_deepseek.py` 仅为开发构建期离线词库补全脚本，**不会**被打包进 Android APK，App 运行期不调用任何大模型 API。

---

## 技术栈与架构

- **UI**：Kotlin + Jetpack Compose + Material 3（自适应手机 / 折叠屏 / 平板）
- **双库隔离架构**：
  - `ContentDatabase`（只读预置 `kotoba_content_v4.db`，Room v4）
  - `UserProgressDatabase`（独立读写 `kotoba_user_progress.db`，Room v1，已开启 Schema 导出至 `app/schemas/`，升级词库永不覆盖 FSRS 进度）
- **离线词库 ETL 管线**：
  - `scripts/build_base_lexicon_v4.py`：下载并整合 `open-anki-jlpt-decks`（Tanos）+ `Kanjium` 声调核 + `fugashi (unidic-lite)` 自动词性/活用分析。
  - `scripts/enrich_with_deepseek.py`：基于 `DEEPSEEK_API_KEY` 环境变量的异步并发精补脚本（支持断点续传、严格挖空校验与失败重试）。

---

## 构建与测试指南

需要 Android SDK 35 与 JDK 17+（推荐 Android Studio 内置 JBR 或 Temurin JDK 17）：

```bash
# 运行全部单元测试并编译 Debug APK（包名 com.kotoba.app.debug，可与正式版共存）
./gradlew testDebugUnitTest assembleDebug

# 编译 R8 瘦身 Release APK
./gradlew assembleRelease
```

输出安装包分别位于：
- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Release：`app/build/outputs/apk/release/app-release.apk`

### 配置正式发布签名（可选）
在项目根目录创建 `keystore.properties`（已被 `.gitignore` 忽略，切勿提交到仓库）：

```properties
storeFile=release.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

若未提供 `keystore.properties`，Gradle 会自动回退为本地 Debug 签名以便直接安装测试。

---

## 版本历史、开源致谢与许可

- 详细版本变更记录请参阅 [CHANGELOG.md](CHANGELOG.md)。
- 第三方词表数据、算法与开源组件许可归属请参阅 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)。
- 本项目源代码采用 [MIT License](LICENSE) 开源。
