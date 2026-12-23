<div align="center">

# 言叶 · Kotoba

**极致轻量（`3.70 MB`）· 离线优先 · 零后台驻留**  
**Material 3 Expressive × 日本传统「和色 · 袭色目」Android 日语学习应用**

[![Release](https://img.shields.io/github/v/release/w3274344689-create/Kotoba?style=flat-square&color=1E5C58&label=Release)](https://github.com/w3274344689-create/Kotoba/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/w3274344689-create/Kotoba/ci.yml?branch=main&style=flat-square&label=CI)](https://github.com/w3274344689-create/Kotoba/actions/workflows/ci.yml)
[![APK Size](https://img.shields.io/badge/APK-3.70%20MB-2D6342?style=flat-square)](https://github.com/w3274344689-create/Kotoba/releases/latest)
[![Android](https://img.shields.io/badge/Android-6.0%2B%20(API%2023--35)-2C5682?style=flat-square)](https://github.com/w3274344689-create/Kotoba/releases/latest)
[![Zero Background](https://img.shields.io/badge/Background-0%20Service%20%2F%200%20Receiver-654B7E?style=flat-square)](#零后台驻留与防膨胀设计)
[![License: MIT](https://img.shields.io/badge/License-MIT-7C581E?style=flat-square)](LICENSE)

*从零基础 104 假名听说读写，到 JLPT N5–N1 全量 8,154 词 FSRS-5 主动回忆，再到歌词同步跟唱与京都御朱印手账。*

</div>

---

> **下载正式版 APK**：前往 [**GitHub Releases 最新版本页**](https://github.com/w3274344689-create/Kotoba/releases/latest) 下载 `Kotoba-v1.5.0.apk`（`3.70 MB`），适配 Android 6.0+ 手机、折叠屏与平板。  
> **v1.5.0 首次正式签名升级说明**：`v1.5.0` 起启用独立正式版签名证书。如你手机中装有早期 Debug 签名版，请先在 App 内 **`洞察 → 偏好设置 → 导出 JSON`** 备份进度 → 卸载旧版 → 安装 `v1.5.0` → **`导入恢复`**，即可 100% 保留全部 FSRS 记忆曲线、打卡与生词本；此后所有正式版均可直接覆盖升级。

---

## 目录

- [界面预览](#界面预览)
- [核心亮点与功能矩阵](#核心亮点与功能矩阵)
- [六套「和色 · 袭色目」美学体系](#六套和色--袭色目美学体系)
- [零后台驻留与防膨胀设计](#零后台驻留与防膨胀设计)
- [联网与隐私审计](#联网与隐私审计)
- [技术架构与离线词库](#技术架构与离线词库)
- [构建、测试与正式签名指南](#构建测试与正式签名指南)
- [版本历史与开源许可](#版本历史与开源许可)

---

## 界面预览

| 首页与主动回忆背词 | 歌词注音与同步跟唱 | 日本画藏书票海报 | 洞察手账与京都御朱印帖 |
| :---: | :---: | :---: | :---: |
| ![首页与背词](docs/screenshots/home_recall.jpg) | ![歌词跟唱](docs/screenshots/lyrics_study.jpg) | ![藏书票海报](docs/screenshots/share_poster.jpg) | ![洞察与御朱印](docs/screenshots/insights_heatmap.jpg) |

---

## 核心亮点与功能矩阵

### 1. 五十音与 JLPT N5–N1 科学记忆闭环（弱记忆友好）
- **全量离线词库（`kotoba_content_v4.db`）**：内置 **104 个假名**（46 清音 + 25 浊/半浊音 + 33 拗音，平/片假名双 FSRS 独立轨道）与 **8,154 条 JLPT 全量核心词**（`N5: 726` · `N4: 695` · `N3: 2,109` · `N2: 1,877` · `N1: 2,747`），覆盖 18 个生活语境 × 7 类词性结构，每词均含按拍（Mora）标注的东京声调核、活用形、地道例句、语境挖空与记忆提示。
- **不贪快、不混学的筑基节奏**：零基础阶段先完整打牢 **104 个平假名（清音 → 浊/半浊音 → 拗音）** 再系统解锁 N5 核心词，避免假名未熟时强塞生词造成“只眼熟记不住”。
- **五级立体主动回忆阶梯**：覆盖 **听音辨形（L1）**、**看形辨音（L2）**、**听音无字帖手写默写（L3，含笔顺动画与速度感应毛笔描红）**、**易混假名/词汇辨析（L4）** 与 **实战假名拼真词**（不剧透渐进线索）。
- **完全可控的今日节奏**：
  - **自选今日学习范围**：可随时切换按五十音类别、指定行（如 `あ/か/さ行` 或薄弱行）、各 JLPT 等级练习，或开启「仅巩固回炉 · 暂不加新」；未手动指定时自动按科学节奏推进。
  - **「慢火护脑」记忆节奏档位** + **FSRS-5 排期算法**（目标留存率 `82%–96%`、每轮队列 `5–40` 词可调）。
  - **顺手单手交互**：支持左滑记住 / 右滑重练 / 上滑「太简单」长间隔复习（双向锁轴防误触）、撤回上一题评分、为任意卡片写下专属「记忆梗笔记」，以及零压力的 **「睡前回味 60 秒」**（只听不考，播完一轮自动停播）。

### 2. 首页非对称 Bento 与专项工具箱
- **首页全新编排**：顶部导航 + 唯一 `primaryContainer` 焦点 Hero 主卡（含 0% 不断裂的常驻波浪进度轨与花边落款印章）+ 62/38 非对称 Bento（筑基进度 / 高频错题本）+ 三等分轻量胶囊（生词本 / 磨耳朵 / 工具箱）+ 和风词笺「今日一词」。
- **五大专项辅助工具（1 键原地直达）**：
  - **随身磨耳朵电台**：慢速听音 → 2 秒跟读停顿 → 常速复听与例句，支持定时休眠。
  - **活用与片假名道场**：针对五段/一段/する动词活用与高频片假名外来语专项突击。
  - **3D 速刷闪卡**：基于生词本、错题本或当前等级的流畅单手卡片速刷。
  - **随手贴一句**：离线粘贴任意日语句子，即时切词、标振假名并点词查释义。
  - **高频错题本 & 生词本**：自动汇总遗忘率高或标记收藏的词条一键回炉。

### 3. 导入歌词学日语（词库 → 歌词本）
- 支持剪贴板粘贴或导入本地 `.lrc` / `.txt` 歌词文件，自动识别时间戳与双语排版；纯日文歌词支持按需**一键补全中文译文**并永久离线保存。
- **离线 8,154 词活用还原与振假名注音**：自动还原动词/形容词活用形，汉字上方精准注音，点词即查声调核与释义。
- **同步跟唱 & 挖空跟练**：关联本地音频（MP3/FLAC）实现居中自动滚词、点击跳句、**单句 A-B 复读**与 `0.75x` 慢速跟读；支持整曲句读离线缓存（删歌自动清理）与本歌词单一键转入 FSRS 复习。

### 4. 「洞察与设置」双轨手账 × 京都古朱砂御朱印帖 × 日本画藏书票
- **同页分段双轨（`成长洞察 | 偏好设置`）**：
  - **成长洞察**：自适应 **7 日修持印迹 / 30 日单 Canvas 热力图**（点击单日查看巩固次数与一次记住率）、近 7 日一次回忆率与静修时段画像、**已学维度 100% 三段 FSRS 稳固度堆叠条**、**未来 7 日待复习负荷预报**、听/读/写/拼四维占比与五十音分项进度。
  - **偏好设置**：集中收纳备考起点、节奏档位、FSRS 滑块、TTS 引擎诊断、可折叠 6 组离线语音包、深浅模式与无权限 JSON 备份恢复。
- **12 枚京都真御朱印帖**：
  - 随 6 套和色主题动态调和的**古朱砂印泥** + **丸印 / 角印 / 花菱印** 3 种传统器形 + **白文阴刻 / 朱文阳刻**双式 + 确定性程序化**篆刻飞白（かすれ）**与手作微倾角；未解锁态为透气和纸淡墨拓印 + 外廓实时进度弧。
  - 主屏以「和纸御朱印匣 + Top 1 临门一脚冲刺条」呈现，支持展开 4 篇章全册与带压印震动动效的双印「赏印台」，一键加盖方形朱砂落款生成 `1080×1920` 日本画藏书票海报。

### 5. 双层去重离线日语语音系统
- 自动核验本机真实离线日语 TTS（过滤仅含中文的厂商占位引擎，并配 `1.2s` 静默看门狗自动接管），也支持随时切换「自动检测 / 内置日语优先」。
- **Tier 1 分级离线语音包（按需下载）**：支持五十音 104 假名与 JLPT N5–N1 分包离线、暂停断点续传、SHA-256 去重与单包独立卸载 GC。
- **Tier 2 自动听词缓存**：随手点播自动离线，严格执行 **20 MB LRU 硬上限** 与单条 **`512 KB`** 防异常封顶。

---

## 六套「和色 · 袭色目」美学体系

全站严格遵循 Material 3 Expressive 四档表面色阶（`surface` / `primaryContainer` / `surfaceContainer` / `surfaceContainerLowest`），零卡片细描边、零杂色硬编码，全站统一 `fill = 0` 圆角线框图标与 4 处克制衬线视觉锚点：

| 主题名 | 主色（和色） | 搭配辅色（袭色目） | 视觉气质 |
| :--- | :--- | :--- | :--- |
| **青磁** | `#1E5C58` 青磁 | `#D9E9F4` 水色 | 澄澈瓷青，默认主力阅读色 |
| **松叶** | `#2D6342` 松叶 | `#F5E6CE` 杏茶 | 京都庭院竹松绿意与暖木茶韵 |
| **蓝铁** | `#2C5682` 蓝铁 | `#ECE0F2` 藤紫 | 江户蓝染沉静深蓝与淡藤霞光 |
| **藤纳户** | `#654B7E` 藤纳户 | `#F7E1E4` 薄红梅 | 宇治紫藤雅韵与微绯春梅点缀 |
| **苏芳** | `#864056` 苏芳 | `#F6E2D5` 暖柿 | 古典苏芳绯韵与秋日暖柿 |
| **利休茶** | `#7C581E` 利休茶 | `#D8EAE7` 青白磁 | 侘寂茶室金褐与青白瓷留白 |

---

## 零后台驻留与防膨胀设计

`v1.5.0` 对安装包体积、磁盘占用、内存回收与后台行为做了全链路代码与清单审核：

- **合并发布清单实测零后台组件**：最终打包的 `AndroidManifest.xml` 中确认 **0 个 `<service>`、0 个 `<receiver>`**，已剥离 `MultiInstanceInvalidationService`、`ProfileInstallReceiver`、`EmojiCompatInitializer` 与 `ProcessLifecycleInitializer`，**无开机自启、无保活、无唤醒锁、无闹钟、无后台定时任务、无存储/定位/通知权限**。
- **架构级后台断电铁闸**：
  - `AndroidTtsAudioPlayer` 内置 `isForeground` 强门控：退后台（`onStop`）即刻取消全部网络抓取/离线下载/看门狗、释放 `MediaPlayer` 并解绑远程 `TextToSpeech`，后台状态下所有发声与下载入口无条件拦截。
  - 「随身磨耳朵电台」「歌词本地播放器」「睡前回味 60 秒」全部绑定 `Lifecycle.Event.ON_STOP` 退后台即刻停播并释放屏幕常亮（睡前回味播完 1 轮自动停止，杜绝睡着通宵耗电）。
- **多维度防无限膨胀自清洁（仅在前台启动时静默执行一次）**：
  - **SQLite 封顶与截断**：`review_logs` 自动裁剪保留最近 **180 天** 且不超过 **5,000 条**（导入备份后同样执行），并调用 `PRAGMA wal_checkpoint(TRUNCATE)` 防止 `-wal` 文件长期膨胀；自动清除老版本遗留的 `kotoba_content_v1..v3.db`。
  - **音频与海报缓存封顶**：自动听词缓存严格 **20 MB LRU**（超限淘汰至 16 MB），单条下载上限 **512 KB**，自动扫除中断残留 `.tmp`、损坏空文件与无引用孤儿 `.mp3`；`cacheDir/shared_posters` 超过 10 分钟的分享临时 PNG 自动清除。
  - **退后台内存即时回吐**：`onTrimMemory(TRIM_MEMORY_UI_HIDDEN)` 与 `onLowMemory` 自动清空海报底图缓存、御朱印位图缓存、8,154 词汉字/歌词内存索引与 SQLite 页缓冲；退出分享页立即清空 3 张预览大图。
- **120Hz 原生顺滑架构**：解锁 120Hz/144Hz 屏幕高刷，采用单 Canvas 热力图/进度条、烘焙式 `LruCache` 御朱印位图、绘制期波浪动画与零裁剪扁平卡片树。

---

## 联网与隐私审计

**言叶**坚持 **离线优先（Offline-First）**：查词、五十音描红、FSRS-5 排期、主动回忆复习、歌词注音与活用还原、本地音频跟唱、御朱印与海报渲染、JSON 备份恢复**全部 100% 离线运行**。

应用仅声明按需使用的 `INTERNET` 权限（且强制 `android:usesCleartextTraffic="false"` 禁用明文 HTTP），**不包含任何账号系统、统计埋点、广告 SDK、崩溃上报或后台静默联网**。经完整代码审计，仅在以下 **2 个用户主动触发的可选场景** 发起 HTTPS 请求：

| 场景 | 代码位置 | 触发条件 | 调用接口 / 服务类型 | 发送内容 | 离线持久化与容错机制 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **在线日语发音兜底与离线包下载** | `AndroidTtsAudioPlayer.kt`、`OfflineAudioStorage.kt` | 仅当本机无离线日语 TTS（或手动选「内置日语」）且播放**本地未缓存**音频，或用户主动下载离线语音包 / 歌词句读时（且严格限前台） | 依次尝试 3 个公开 HTTPS 语音源：<br>1. 有道词典（`dict.youdao.com/dictvoice`）<br>2. 百度翻译（`fanyi.baidu.com/gettts`）<br>3. Google Translate（`translate.googleapis.com/translate_tts`） | 仅发送待朗读日语文本，不含任何设备标识或学习记录 | 双层去重存储：主动下载包存于 `filesDir/kotoba_offline_packs/`（支持单包卸载 GC）；自动听词缓存存于 `cacheDir/kotoba_audio_cache/`（**20 MB LRU 硬上限**，单条上限 **512 KB**）。已缓存优先 0 流量播放，断网静默降级不崩溃。 |
| **歌词一键补全中文译文** | `LyricsTranslator.kt` | 仅当用户在「歌词学日语」导入纯日文歌词后，**主动点击「一键翻译」**时按批（每批最多 12 行）触发 | HTTPS POST 请求有道移动版网页翻译接口（`m.youdao.com/translate`，`JA2ZH_CN`） | 仅发送缺失译文的日文歌词行，不含歌名或设备信息 | 译文原子写入本地私有文件 `kotoba_lyrics_songs.json`，后续永久离线查阅；断网或超时保留原日文歌词不覆盖，亦支持直接粘贴双语歌词。 |

> 注：仓库内 `scripts/enrich_with_deepseek.py` 仅为开发期离线构建词库脚本，**不会**打包进 APK，App 运行期不调用任何大模型 API。

---

## 技术架构与离线词库

- **UI 与状态层**：Kotlin `2.2.10` + Jetpack Compose（BOM `2025.05.00`）+ Material 3，自适应手机 / 折叠屏 / 平板。
- **物理隔离双数据库**：
  - `ContentDatabase`（只读预置 `kotoba_content_v4.db`，Room v4）：随版本升级更新，绝不触碰用户数据。
  - `UserProgressDatabase`（独立读写 `kotoba_user_progress.db`，Room v1，已导出 Schema 至 `app/schemas/`）：以 `stable_id` 关联，词库升级永不丢失 FSRS 进度。
- **离线词库 ETL 管线**：
  - `scripts/build_base_lexicon_v4.py`：整合 `open-anki-jlpt-decks`（Tanos）+ `Kanjium` 声调核 + `fugashi (unidic-lite)` 自动词性/活用分析。
  - `scripts/enrich_with_deepseek.py`：开发期并发例句/挖空/助记精补脚本。
- **单元测试覆盖（64 项 JUnit 4 测试）**：覆盖 `FsrsSchedulerTest` (13)、`LyricsParserTest` (7)、`OfflineAudioStorageTest` (6)、`LyricsAnalyzerTest` (6)、`ActiveRecallEngineTest` (6)、`KanaPacingPlannerTest` (5)、`DojoEngineTest` (4)、`DailyQueueMixerTest` (4)、`WeakWordsSelectorTest` (3)、`PitchAccentMoraTest` (3)、`LyricsParserAndAnalyzerTest` (3)、`GoshuinRegistryTest` (2)、`DailyProgressCalculatorTest` (2)，由 GitHub Actions CI 在 JDK 17 下自动执行。

---

## 构建、测试与正式签名指南

环境要求：Android SDK 35 与 JDK 17+（推荐 Temurin JDK 17 或 Android Studio 内置 JBR）。

```bash
# 运行全部 64 项单元测试并编译 Debug APK（包名 com.kotoba.app.debug，可与正式版共存）
./gradlew testDebugUnitTest assembleDebug

# 编译 R8 极限瘦身 Release APK（约 3.70 MB）
./gradlew assembleRelease
```

输出路径：
- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Release：`app/build/outputs/apk/release/app-release.apk`

### 配置正式签名（本地私钥，严禁入库）
在项目根目录创建 `keystore.properties`（已由 `.gitignore` 严格忽略，切勿提交到 Git）：

```properties
storeFile=kotoba-release.jks
storePassword=your_store_password
keyAlias=kotoba
keyPassword=your_key_password
```

若未提供 `keystore.properties`，Gradle 将自动回退至本机 Debug 签名以便本地调试。

---

## 版本历史与开源许可

- 完整版本变更记录请参阅 [CHANGELOG.md](CHANGELOG.md)。
- 第三方词表数据、算法与开源组件许可请参阅 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)。
- 本项目源代码基于 [MIT License](LICENSE) 开源。
