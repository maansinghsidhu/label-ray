# LabelRay

> **食品・化粧品成分ラベル向けのオフライン・ライブカメラARハイライター — 広告ゼロ、トラッカーゼロ、登録不要。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**パッケージID:** `io.appfactory.labelray` · **バージョン:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **技術スタック:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## ビジュアルアイデンティティとUI構成

LabelRayは**ボタニカル薬局 ＆ 高視認性グロサリーHUD**の美学（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）を採用し、スーパーの強い蛍光灯の下や薄暗い化粧品売り場でも瞬時に読み取れる設計です：

| ライトモード — ウォーム・ボタニカル・パーチメント | ダークモード — ディープ・スレートフォレスト | ライブAR ＆ 写真ベンチHUD |
| :--- | :--- | :--- |
| 未晒し羊皮紙キャンバス（`#FAF8F3`）と薬局リネン（`#F3EFE4`）に深い松葉インク（`#111A16`）を合わせ、日中の視認性を確保。 | 深いスレートフォレスト（`#0F1714`）とモススレートカード（`#1A2822`）に、鮮烈なシグナルエメラルド（`#34D399`）とアンバーオーカー（`#FBBF24`）のAR枠。 | 形状＋色の枠線（`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`）、等幅数字 `JetBrains Mono`（`tnum`）によるE番号／マクロ表示、カメラ非利用時の対話型ベンチ。 |

## スクリーンショット

| ライブAR HUD（ライト） | ダークフォレストINCIスキャン | 店頭A/B比較 | 家族プロフィール＆E番号解説 |
| :---: | :---: | :---: | :---: |
| ![ライブHUD ライト](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![ダークフォレストINCI](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![店頭A/B比較](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![家族・E番号解説](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### ネイティブAndroid連携機能
- **クイック設定タイル（`QuickLabelCheckTileService`）**：Androidのどの画面からでも即座にオフラインARラベルスキャンを起動。
- **静的アプリショートカット（`shortcuts.xml`）**：*Scan Food*、*Scan Cosmetic INCI*、*Switch Profile* へ直接ジャンプ。
- **Android共有ターゲット（`ACTION_SEND`）**：他アプリから商品画像（`image/*`）や成分テキスト（`text/plain`）を直接LabelRayのARハイライターと構造化パーサーへ共有。

---

## プライバシー保証

| 保証項目 | LabelRayの動作 |
| :--- | :--- |
| **ネットワークアクセス（`foss`）** | オープンソース版 `foss` フレーバーでは **`INTERNET` 権限ゼロ** — 構造的に完全オフライン |
| **オフライン実行** | OCR、バーコード復号、**4,550語以上（703正規エントリ）**のFTS5用語集検索を **100%端末内で実行** |
| **広告・トラッカー** | **広告ゼロ、広告SDKゼロ、アナリティクスゼロ、テレメトリゼロ** |
| **アカウント／ログイン壁** | **強制サインアップなし** — 起動直後からライブスキャナーと写真ベンチが利用可能 |
| **データ所有権・クラウド認証** | スキャン履歴とローカルプロフィールは端末内に保持。任意のGoogleサインイン／メール認証（`label-ray-6znuw` テナント＋`label-ray` Firestoreデータベース）により家族プロフィールのクラウド同期が可能で、ログアウト確認、2段階アカウント削除、ローカルJSONバックアップ／復元、アプリ内プライバシーポリシー・利用規約を備えています。 |

---

## 無料版 vs Pro版 機能比較

LabelRayは広告なしの柔軟な無料プランとProプラン（月額・年額・買い切り）を提供しています。専用の**サブスクリプション＆プラン管理**画面から管理でき、設定画面最下部の折りたたみ可能な **Developer / Preview** セクションからいつでも両プランを試用できます。

| 機能 | 無料 | Pro（100%端末内処理） |
| :--- | :---: | :---: |
| ライブCameraX AR 赤 / アンバー / 緑 バウンディングボックス（`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`） | 対応 | 対応 |
| E100〜E1521・アレルゲン・INCIの4,550語以上オフライン検索（703正規エントリ、Room FTS5） | 対応 | 対応 |
| 食事・INCIプリセット（`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`）＋独自NGリスト | 対応 | 対応 |
| ローカルバーコード記憶、スキャン履歴、対話型写真・サンプルラベルベンチ | 対応 | 対応 |
| クイック設定タイル、静的アプリアクション、Android共有ターゲット（`image/*`, `text/plain`） | 対応 | 対応 |
| 構造化マルチフィールドパーサー（原材料、コンタミ条項、アレルゲン、栄養行） | — | 対応 |
| 1回のスキャンでメンバー別トリガー内訳を表示する複数人ファミリープロフィール | — | 対応 |
| E番号・化学的別名のわかりやすい解説 | — | 対応 |
| 並べて比較する店頭A/B比較（トリガー、`May Contain` 条項、マクロ差分） | — | 対応 |
| パントリー監査一括エクスポート（Markdown、CSV、Android共有シート経由の印刷用PDF） | — | 対応 |

---

## デュアルフレーバー構成（`foss` vs `play`）

LabelRayは [`app/build.gradle.kts`](../../app/build.gradle.kts) の `distribution` ディメンション上の2つのGradleプロダクトフレーバーで配布依存関係を明確に分離しています：

- **`foss` (`app/src/foss/`)**：**F-Droid**、**IzzyOnDroid**、**GitHub Releases** 向けの100%オープンソースビルド。Apache-2.0 の **Tesseract4Android**（`4.9.0`、`settings.gradle.kts` でJitPackを `cz.adaptech.tesseract4android` のみに厳格制限）と内蔵 `tesseract-ocr/tessdata_fast` 英語学習データ（`app/src/foss/assets/tessdata/eng.traineddata`、Apache-2.0、`4,113,088` バイト）＋ **ZXing Core**（`3.5.3`、Apache-2.0）および `FossLocalAccountRepository` を採用し、Google Play開発者サービス・トラッカー一切なし、`android:allowBackup="false"`、`dependenciesInfo { includeInApk = false; includeInBundle = false }` を設定。
- **`play` (`app/src/play/`)**：Google Play向けビルド。バンドル版 **ML Kit Text Recognition v2**、**ML Kit Barcode Scanning**、および任意の **Android Credential Manager + Firebase Auth / Firestore** プロフィール同期（`src/play/google-services.json` または `GOOGLE_WEB_CLIENT_ID` から `default_web_client_id` を解決し、未構成時やテスト時は自動でLocal Google Sign-In Previewへフォールバック）を `app/src/play/` 配下に厳格に隔離。

---

## ソースからのビルドとライセンス

**Apache License 2.0**（[`LICENSE`](../../LICENSE)）でライセンスされています。同梱フォント（`Plus Jakarta Sans`、`JetBrains Mono`）は SIL OFL 1.1 ライセンスです。ビルドには **JDK 17** と **Android SDK 35**（`compileSdk = 35`, `minSdk = 26`）が必要です。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

再現可能なオープンソース版リリースAPKのビルド：

```bash
./gradlew assembleFossRelease
```

---

## 非医療・情報提供に関する免責事項

> **重要：** LabelRayは買い物および化粧品選びのための情報整理補助ツールであり、医療機器、臨床アレルギー検査、または宗教的認証機関では**ありません**。端末内OCRの精度は、光の反射、曲面パッケージ、印刷のかすれ、照明条件により影響を受ける可能性があり、メーカーが予告なく配合を変更する場合があります。特に重篤なアレルギーやアナフィラキシーのリスクがある場合は、**摂取・使用前に必ず実物の製品パッケージ表示をご確認ください**。
