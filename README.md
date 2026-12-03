# LabelRay

![LabelRay Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="label-ray screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="label-ray screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="label-ray screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="label-ray screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Offline live-camera AR highlighter for food & cosmetic ingredient labels — zero ads, zero trackers, zero mandatory sign-up.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Product Page](https://img.shields.io/badge/Product_Page-Northfield_Software-15803D?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/label-ray.html)
[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](https://github.com/maansinghsidhu/label-ray/releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](LICENSE)

**Product Page:** [maansinghsidhu.github.io/northfield-software-ltd/apps/label-ray.html](https://maansinghsidhu.github.io/northfield-software-ltd/apps/label-ray.html) · **Downloads:** [GitHub Releases](https://github.com/maansinghsidhu/label-ray/releases)

**Package ID:** `io.appfactory.labelray` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Visual Identity & Surfaces

LabelRay pairs a **Botanical Apothecary & High-Legibility Grocery HUD** aesthetic ([`docs/DESIGN_IDENTITY.md`](docs/DESIGN_IDENTITY.md)) with split-second readability under harsh supermarket fluorescents or dim cosmetic aisles:

| Light Mode — Warm Botanical Parchment | Dark Mode — Deep Slate-Forest | Live AR & Photo Bench HUD |
| :--- | :--- | :--- |
| Unbleached parchment canvas (`#FAF8F3`) and apothecary linen (`#F3EFE4`) with deep pine ink (`#111A16`) for crisp daytime label reading. | Rich slate-forest canvas (`#0F1714`) and moss-slate specimen cards (`#1A2822`) with luminous Signal Emerald (`#34D399`) and Amber Ochre (`#FBBF24`) AR boxes. | Shape + hue bounding boxes (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), tabular `JetBrains Mono` (`tnum`) E-number/macro readouts, and an instant interactive bench when camera access is unavailable. |

## Screenshots

| Live AR HUD (Light) | Dark Forest INCI Scan | Shelf A/B Comparison | Family & E-Number Explainer |
| :---: | :---: | :---: | :---: |
| ![Live HUD Light](fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![Dark Forest INCI](fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Shelf A/B Compare](fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Family Explainer](fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Native Android Superpowers
- **Quick Settings Tile (`QuickLabelCheckTileService`)**: Launch straight into live offline AR label scanning from anywhere on Android.
- **Static App Shortcuts (`shortcuts.xml`)**: Jump directly to *Scan Food*, *Scan Cosmetic INCI*, or *Switch Profile*.
- **Android Share Target (`ACTION_SEND`)**: Share product photos (`image/*`) or pasted ingredient lists (`text/plain`) from any app directly into LabelRay's AR highlighter and structured parser.

---

## Privacy Guarantee

| Guarantee | LabelRay Behavior |
| :--- | :--- |
| **Network Access (`foss`)** | **Zero `INTERNET` permission** in the open-source `foss` flavor — offline by enforcement |
| **Offline Execution** | **100% on-device** OCR, barcode decoding, and **4,550+ searchable terms (703 canonical entries)** FTS5 glossary lookup |
| **Ads & Trackers** | **Zero ads, zero ad SDKs, zero analytics, zero telemetry** |
| **Account & Login Wall** | **Zero mandatory sign-up** — opens directly into the live scanner & photo bench |
| **Data Ownership & Cloud Auth** | Scan history and local profiles stay private. Optional Google Sign-In + Email/Password authentication (`label-ray-6znuw` tenant + `label-ray` named Firestore database) enables cloud family profile sync with Log Out confirmation, two-step Delete Account, local JSON backup/restore, and in-app Privacy Policy & Terms of Service. |

---

## Free vs. Pro Features

LabelRay features flexible Free and Pro plans (Monthly, Yearly, Lifetime) with zero ads. Manage plans via the dedicated **Subscription & Plan Management** screen, or test both tiers anytime using the discreet collapsible **Developer / Preview** section at the bottom of Settings.

| Capability | Free | Pro (100% On-Device) |
| :--- | :---: | :---: |
| Live CameraX AR Red / Amber / Green bounding boxes (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Yes | Yes |
| 4,550+ searchable offline E100–E1521, allergen & INCI terms (703 canonical entries, Room FTS5) | Yes | Yes |
| Dietary & INCI presets (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + custom avoid list | Yes | Yes |
| Local barcode memory, scan history & interactive photo/sample label bench | Yes | Yes |
| Quick Settings Tile, Static App Shortcuts & Android Share Target (`image/*`, `text/plain`) | Yes | Yes |
| Structured multi-field parser (ingredients, cross-contact clauses, allergens & nutrition lines) | — | Yes |
| Multi-member family profiles with single-sweep per-member trigger breakdowns | — | Yes |
| Plain-English E-number & chemical synonym explainer | — | Yes |
| Side-by-side Shelf A/B comparison (triggers, `May Contain` clauses & macro deltas) | — | Yes |
| Batch pantry audit export (Markdown, CSV, printable PDF via Android Share Sheet) | — | Yes |

---

## Dual-Flavor Architecture (`foss` vs `play`)

LabelRay isolates distribution dependencies cleanly across two Gradle product flavors on the `distribution` dimension in [`app/build.gradle.kts`](app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: 100% open-source build for **F-Droid**, **IzzyOnDroid**, and **GitHub Releases**. Uses Apache-2.0 **Tesseract4Android** (`4.9.0`, JitPack scoped strictly to `cz.adaptech.tesseract4android` in `settings.gradle.kts`) with bundled `tesseract-ocr/tessdata_fast` English traineddata (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4,113,088` bytes) + **ZXing Core** (`3.5.3`, Apache-2.0) and `FossLocalAccountRepository` with zero Google Play Services, zero trackers, `android:allowBackup="false"`, and `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: Google Play build using bundled **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning**, and optional **Android Credential Manager + Firebase Auth / Firestore** profile sync (resolving `default_web_client_id` from `src/play/google-services.json` or `GOOGLE_WEB_CLIENT_ID`, and falling back to a seamless Local Google Sign-In Preview when unconfigured or running under test) strictly isolated under `app/src/play/`.

---

## Build From Source & License

Licensed under the **Apache License 2.0** ([`LICENSE`](LICENSE)). Bundled fonts (`Plus Jakarta Sans`, `JetBrains Mono`) are licensed under SIL OFL 1.1. Requires **JDK 17** and **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

To build the reproducible open-source release APK:

```bash
./gradlew assembleFossRelease
```

---

## Non-Medical Informational Disclaimer

> **Important:** LabelRay is an informational and organizational grocery/cosmetic aid — **not** a medical device, clinical allergy test, or religious certification authority. On-device OCR accuracy can be affected by glare, curved packaging, damaged print, or lighting, and manufacturers can change product formulations without notice. **Always verify the physical product packaging before consumption or use**, especially for severe allergies or anaphylaxis.
