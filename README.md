# 言叶 · Kotoba (`v1.2.0`)

一款极致轻量、**离线优先**、遵循 **Material You** 和纸美学的 Android 日语五十音、JLPT N5–N1 主动回忆背词与歌词学习应用。

---

## 核心特性

- **全量离线词库（`kotoba_content_v4.db`，3.84 MB）**
  - **Stage 0 五十音**：104 个假名（46 清音 + 25 浊/半浊音 + 33 拗音），内置矢量笔顺动画与速度感应毛笔描红画板。
  - **JLPT N5–N1 全量 8,154 词**：`N5 (726) · N4 (695) · N3 (2,109) · N2 (1,877) · N1 (2,747)`，覆盖 18 语境场景 × 7 词性结构，每词均含东京声调核标注、词性活用变形、地道例句、语境挖空与记忆提示。
- **导入歌词学日语（词库 → ♪ 歌词学日语）**
  - 支持剪贴板一键粘贴歌词或导入 `.lrc` / `.txt` 文件，自动解析时间戳与双语歌词；纯日文歌词支持**一键自动补全中文译文**并永久离线保存。
  - **离线 8,154 词活用还原与振假名注音**：自动还原五段/一段/する动词与い形容词活用形，在汉字上方标出假名注音，点词即查声调核与释义。
  - 支持**关联本地音频（MP3/FLAC）同步跟唱**、点击时间轴跳句、**单句 A-B 复读**与 `0.75x` 慢速跟读。
  - 支持**歌词挖空跟练**与**本歌词单一键转入 FSRS 主动回忆复习**。
- **FSRS-5 间隔重复 + L1–L4 主动回忆引擎**
  - 自选备考起点（`50音起 / N5 / N4 / N3 / N2 / N1`）、每日队列容量（5–40 词）与目标留存率（82%–96%）。
  - 复习流支持**「重来」错词局内回炉**、一键星标加入**生词本**并随时发起专项训练。
- **日系藏书票分享战报海报**
  - 提供「今日战报 / 连续打卡 / 进阶里程」3 套模板 × 5 套艺术风格（和纸墨竹 / 金箔墨黑 / 深竹墨韵 / 绯樱和纸 / 蓝染夜色），实时渲染 `1080×1440` 高清海报（含和纸肌理、竖排日文题词、朱砂方印、30 天热力图与声调核），支持零权限保存相册与一键分享。
- **洞察可视化与本地无权限备份**
  - 30 天学习打卡热力图、连续学习天数（Streak）、JLPT 分级掌握进度条与 FSRS 稳定性分布。
  - 基于 Android SAF 文件选择器的 **JSON 进度导入/导出**（无需存储权限），换机不丢记忆曲线。
- **纯净零后台、零自启 + 120Hz 原生流畅 + 双模日语发声**
  - **0 个自启/唤醒锁/定位权限**、最终合并清单 **0 个 `<service>`、0 个 `<receiver>`**；退后台自动解绑远程 TTS 服务、暂停歌词播放器、挂起数据流并释放 SQLite 缓存内存。
  - 自动探测本机全部离线日语 TTS 引擎，缺少本地日语包时按需通过国内直连 HTTPS 拉取标准东京日语发音并缓存到本地（听过一次即离线可播）。
  - 自动解锁 120Hz/144Hz 原生高刷；安装包仅 **~2.9 MB**，适配 Android 6.0+（API 23–35）。

---

## 技术栈与架构

- **UI**：Kotlin + Jetpack Compose + Material 3（自适应手机 / 折叠屏 / 平板）
- **双库隔离架构**：
  - `ContentDatabase`（只读预置 `kotoba_content_v4.db`，Room v4）
  - `UserProgressDatabase`（独立读写 `kotoba_user_progress.db`，升级词库永不覆盖 FSRS 进度）
- **离线词库 ETL 管线**：
  - `scripts/build_base_lexicon_v4.py`：下载并整合 `open-anki-jlpt-decks`（Tanos）+ `Kanjium` 声调核 + `fugashi (unidic-lite)` 自动词性/活用分析。
  - `scripts/enrich_with_deepseek.py`：基于 `DEEPSEEK_API_KEY` 环境变量的异步并发精补脚本（支持断点续传、严格挖空校验与失败重试）。

---

## 构建指南

### 1. 编译 Release APK
需要 Android SDK 35 与 JDK 17+（推荐 Android Studio 内置 JBR）：

```bash
./gradlew assembleRelease
```

输出安装包位于 `app/build/outputs/apk/release/app-release.apk`。

### 2. 配置正式发布签名（可选）
在项目根目录创建 `keystore.properties`（已被 `.gitignore` 忽略，切勿提交到仓库）：

```properties
storeFile=release.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

若未提供 `keystore.properties`，Gradle 会自动回退为本地 Debug 签名以便直接安装测试。

---

## 开源致谢与许可

- 词表与声调底座致谢：[open-anki-jlpt-decks (Tanos)](https://github.com/jamsinclair/open-anki-jlpt-decks)、[Kanjium](https://github.com/mifunetoshiro/kanjium)、[UniDic / fugashi](https://github.com/polm/fugashi)、[FSRS](https://github.com/open-spaced-repetition/fsrs4anki)。
- 本项目源代码采用 [MIT License](LICENSE) 开源。
