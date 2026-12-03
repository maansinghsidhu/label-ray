# LabelRay

> **面向食品与化妆品成分表的离线实时相机 AR 高亮工具 — 零广告、零追踪器、无需强制登录。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**软件包 ID：** `io.appfactory.labelray` · **版本：** `1.0.0` (`10000`) · **SDK：** `minSdk 26` / `targetSdk 35` · **技术栈：** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## 视觉识别与界面风格

LabelRay 融合**植物药房与高可读性商超 HUD** 美学设计（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)），无论在刺眼的超市日光灯下还是光线较暗的化妆品货架旁都能瞬间清晰辨识：

| 浅色模式 — 暖调植物羊皮纸 | 深色模式 — 深邃板岩森林 | 实时 AR 与图片工作台 HUD |
| :--- | :--- | :--- |
| 未漂白羊皮纸画布（`#FAF8F3`）与药房亚麻色（`#F3EFE4`）搭配深松墨色（`#111A16`），确保日间阅读锐利清晰。 | 深沉板岩森林画布（`#0F1714`）与苔藓板岩卡片（`#1A2822`）搭配醒目的信号翡翠绿（`#34D399`）与琥珀赭石（`#FBBF24`）AR 识别框。 | 形状 + 颜色双重识别框（`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`）、`JetBrains Mono` 等宽数字（`tnum`）E 编码/营养读数，以及无相机时立即可用的交互式工作台。 |

## 应用截图

| 实时 AR HUD（浅色） | 深林模式 INCI 扫描 | 货架 A/B 对比 | 家庭档案与 E 编码解读 |
| :---: | :---: | :---: | :---: |
| ![实时 HUD 浅色](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![深林模式 INCI](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![货架 A/B 对比](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![家庭与 E 编码解读](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Android 原生快捷能力
- **快捷设置磁贴（`QuickLabelCheckTileService`）**：从 Android 任意界面一键直达离线实时 AR 标签扫描。
- **静态应用快捷方式（`shortcuts.xml`）**：直达 *Scan Food*、*Scan Cosmetic INCI* 或 *Switch Profile*。
- **Android 系统分享目标（`ACTION_SEND`）**：从任意应用直接将商品照片（`image/*`）或复制的配料文本（`text/plain`）分享至 LabelRay 进行 AR 高亮与结构化解析。

---

## 隐私保障

| 保障项目 | LabelRay 行为 |
| :--- | :--- |
| **网络权限（`foss`）** | 开源 `foss` 构建**零 `INTERNET` 权限** — 从机制上强制完全离线 |
| **离线运行** | OCR、条码解码以及 **4,550+ 可搜索词条（703 个标准条目）** FTS5 词库检索 **100% 在设备本地完成** |
| **广告与追踪器** | **零广告、零广告 SDK、零数据分析、零遥测上报** |
| **账号与登录墙** | **零强制注册** — 打开即用实时扫描仪与图片工作台 |
| **数据归属与云端认证** | 扫描记录与本地档案保持私密。可选 Google 登录或邮箱/密码登录（`label-ray-6znuw` 租户 + `label-ray` Firestore 数据库）支持家庭档案云同步，并提供退出登录确认、两步删除账号、本地 JSON 备份/恢复以及内置隐私政策与服务条款。 |

---

## 免费版 vs. Pro 版功能对比

LabelRay 提供无广告的灵活免费版与 Pro 方案（按月、按年、终身买断）。可通过专属的**订阅与方案管理**页面管理方案，也可随时在设置页面底部折叠的 **Developer / Preview** 区域测试两种等级。

| 功能 | 免费版 | Pro（100% 设备本地） |
| :--- | :---: | :---: |
| 实时 CameraX AR 红 / 琥珀 / 绿识别框（`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`） | 支持 | 支持 |
| 4,550+ 离线 E100–E1521、过敏原与 INCI 词条检索（703 个标准条目，Room FTS5） | 支持 | 支持 |
| 饮食与 INCI 预设（`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`）+ 自定义避开清单 | 支持 | 支持 |
| 本地条码记忆、扫描记录与交互式图片/示例标签工作台 | 支持 | 支持 |
| 快捷设置磁贴、静态快捷方式与 Android 分享目标（`image/*`, `text/plain`） | 支持 | 支持 |
| 结构化多字段解析器（成分表、交叉污染条款、过敏原及营养成分行） | — | 支持 |
| 多成员家庭档案，一次扫视输出每位成员的触发明细 | — | 支持 |
| 通俗易懂的 E 编码与化学别名解释器 | — | 支持 |
| 并排货架 A/B 对比（触发成分、`May Contain` 条款与营养差值） | — | 支持 |
| 批量储藏室审计导出（Markdown、CSV、通过 Android Share Sheet 生成可打印 PDF） | — | 支持 |

---

## 双构建风味架构（`foss` vs `play`）

LabelRay 在 [`app/build.gradle.kts`](../../app/build.gradle.kts) 中通过 `distribution` 维度的两个 Gradle Product Flavor 清晰隔离分发依赖：

- **`foss`（`app/src/foss/`）**：面向 **F-Droid**、**IzzyOnDroid** 与 **GitHub Releases** 的 100% 开源构建。采用 Apache-2.0 **Tesseract4Android**（`4.9.0`，`settings.gradle.kts` 中将 JitPack 严格限定为 `cz.adaptech.tesseract4android`）与内置 `tesseract-ocr/tessdata_fast` 英文训练数据（`app/src/foss/assets/tessdata/eng.traineddata`，Apache-2.0，`4,113,088` 字节）+ **ZXing Core**（`3.5.3`，Apache-2.0）以及 `FossLocalAccountRepository`，不含任何 Google Play 服务或追踪器，且配置 `android:allowBackup="false"` 与 `dependenciesInfo { includeInApk = false; includeInBundle = false }`。
- **`play`（`app/src/play/`）**：Google Play 构建，使用内置 **ML Kit Text Recognition v2**、**ML Kit Barcode Scanning** 及可选的 **Android Credential Manager + Firebase Auth / Firestore** 档案同步（从 `src/play/google-services.json` 或 `GOOGLE_WEB_CLIENT_ID` 解析 `default_web_client_id`，在未配置或测试环境下自动无缝回退至 Local Google Sign-In Preview），所有相关代码严格隔离于 `app/src/play/` 下。

---

## 从源码构建与开源许可

采用 **Apache License 2.0**（[`LICENSE`](../../LICENSE)）许可发布。内置字体（`Plus Jakarta Sans`、`JetBrains Mono`）采用 SIL OFL 1.1 许可。构建需要 **JDK 17** 与 **Android SDK 35**（`compileSdk = 35`, `minSdk = 26`）。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

构建可重现的开源发行版 APK：

```bash
./gradlew assembleFossRelease
```

---

## 非医疗信息免责声明

> **重要提示：** LabelRay 是一款用于购物与美妆选购的信息与整理辅助工具，**并非**医疗器械、临床过敏检测或宗教认证机构。设备端 OCR 识别精度可能受反光、弧面包装、印刷破损或光线条件影响，且生产商可能在不另行通知的情况下调整配方。**在食用或使用任何产品前，请务必核对实物包装标签**，重度过敏或有过敏性休克风险者尤应谨慎。
