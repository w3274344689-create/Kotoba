# 第三方开源组件、数据源与算法许可声明（Third-Party Licenses）

**言叶 · Kotoba** 本身源代码基于 [MIT License](LICENSE) 开源。本项目在词库构建、记忆调度算法及 Android 应用开发过程中使用或参考了以下优秀的第三方开源项目与公开数据源，特此说明来源与协议归属：

---

## 一、词库数据源与构库工具

| 项目 / 数据源 | 用途说明 | 开源协议 / 许可 | 上游仓库 / 归属 |
| :--- | :--- | :--- | :--- |
| **open-anki-jlpt-decks**（基于 **Jonathan Waller / Tanos** JLPT 词表） | JLPT N5–N1 词汇分级底座 | 仓库脚本：MIT License；Tanos 词表数据：**CC BY 4.0**（Creative Commons Attribution 4.0） | https://github.com/jamsinclair/open-anki-jlpt-decks <br> http://www.tanos.co.uk/jlpt/ |
| **Kanjium**（`accents.txt`） | 日语词汇东京标准声调核（Pitch Accent）标注数据 | **CC BY-SA 4.0**（Creative Commons Attribution-ShareAlike 4.0） | https://github.com/mifunetoshiro/kanjium |
| **fugashi** | 离线构库阶段（`scripts/build_base_lexicon_v4.py`）用于日语形态素词性分析（未打包进 APK） | **MIT License** | https://github.com/polm/fugashi |
| **unidic-lite / UniDic** | `fugashi` 离线构库阶段使用的词典数据（仅用于构建期字段归类，未打包进 APK） | **GPL-2.0 / LGPL-2.1 / BSD-3-Clause**（三协议任选其一，本项目按 BSD-3-Clause 方式在离线构建阶段使用） | https://github.com/polm/unidic-lite <br> https://clrd.ninjal.ac.jp/unidic/ |

> **衍生数据说明**：
> - `app/src/main/assets/databases/kotoba_content_v4.db` 中的词条分级字段衍生自 Tanos / `open-anki-jlpt-decks`（遵循 CC BY 4.0 署名要求），声调核字段衍生自 Kanjium（遵循 CC BY-SA 4.0 署名与相同方式共享要求）。
> - 若你二次分发本项目的离线词库数据库文件（`kotoba_content_v4.db`），请一并保留本文件中的上游署名与相应 Creative Commons 许可声明。

---

## 二、间隔重复调度算法

| 项目 / 算法 | 用途说明 | 开源协议 | 上游仓库 |
| :--- | :--- | :--- | :--- |
| **FSRS-5（Free Spaced Repetition Scheduler）** | 记忆稳定性（Stability）、难度（Difficulty）、可提取度（Retrievability）及复习间隔公式与默认 19 维权重参数 | **MIT License** | https://github.com/open-spaced-repetition/fsrs4anki |

---

## 三、内嵌字体资源

| 字体 | 用途说明 | 开源协议 | 上游项目 |
| :--- | :--- | :--- | :--- |
| **Cormorant Garamond（SemiBold 子集）** | 海报 9:16 衬线展示数字与拉丁字母（裁剪为 `kotoba_serif_display.ttf`，约 22 KB，启用齐线数字） | **SIL Open Font License 1.1（OFL-1.1）** | https://github.com/CatharsisFonts/Cormorant |

---

## 四、Android 运行时与测试依赖库

| 组件 | 用途说明 | 开源协议 |
| :--- | :--- | :--- |
| **Kotlin & kotlinx.coroutines** | 核心语言标准库、协程与协程测试库 | Apache License 2.0 |
| **AndroidX（Core / Activity / Lifecycle / Room）** | 应用生命周期、离线 SQLite 持久化与 FileProvider | Apache License 2.0 |
| **Jetpack Compose & Material 3** | 声明式 UI 与 Material You 设计组件 | Apache License 2.0 |
| **JUnit 4** | 本地单元测试框架 | Eclipse Public License 1.0 |
