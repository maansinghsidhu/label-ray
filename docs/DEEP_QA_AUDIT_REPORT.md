# LabelRay — Deep QA, Button Functionality & 13-Language Visual Audit Report

- **App / Package IDs**: LabelRay (`io.appfactory.labelray` FOSS / `com.labelray` Play)
- **Repository / PR**: `maansinghsidhu/label-ray` (PR `#3`, branch `feat/deep-qa-button-i18n-audit`)
- **Final 100% Green GitHub Actions Run**: [`47544253266`](https://github.com/maansinghsidhu/label-ray/actions/runs/47544253266) (commit `0431683`)
- **CI Artifact Verification**: `ci-review-artifacts-47544253266` (`maestro-artifacts/buttons_contact_sheet.png`, `maestro-artifacts/i18n_contact_sheet.png`, 51 button screenshots, 26 locale screenshots, 4 JUnit XML reports)

---

## 1. Automated Verification & Gate Summary

| Check / Stage | Result | Details |
|---|---|---|
| `python scripts/validate_i18n.py label-ray` | **PASS** | 100% key parity across all 13 `values*` directories, valid format specifiers, zero untranslated leftovers |
| Stage 1 (`spotlessCheck`, `detekt`, `lintFossDebug`) | **PASS** | Clean formatting, static analysis, and Android Lint |
| Stage 1 (`testFossDebugUnitTest`, `testPlayDebugUnitTest`) | **PASS** | All JVM/Robolectric unit tests verified in both flavors (no fake-green or skipped tests) |
| Stage 2 (`assembleFossRelease`, `assemblePlayRelease`, `assembleFossDebug`) | **PASS** | R8 release minification & resource shrinking verified for both flavors |
| Stage 2 FOSS Binary Purity Check | **PASS** | Zero Google/Firebase/Play Services/Billing blobs in `app-foss-release-unsigned.apk` |
| Stage 2 Maestro Flow `01_scan_buttons.yaml` | **PASS** (`149.376s`) | Scan mode toggles, all 4 demo samples, Paste Label offline analysis, Save Barcode, Ingredient Sheet, Structured Card, Save Scan + Pantry Audit, Pin A, Pin B, Profile Strip Switch |
| Stage 2 Maestro Flow `02_profiles_glossary_buttons.yaml` | **PASS** (`109.125s`) | Preset toggle, Watchword add/remove, Yearly Pro upgrade, Multi-Member Family Sweep add/toggle/delete, Glossary tabs, category filters (`Ambiguous` included), empty state + Clear search, `E471` search & detail dialog |
| Stage 2 Maestro Flow `03_compare_buttons.yaml` | **PASS** (`49.324s`) | Load Sample A/B Pair, Swap A↔B, History Batch Pantry Audit count, Audit toggle, Markdown ShareSheet export, Load A, Load B, Delete Scan, Barcodes memory tab, Delete Barcode |
| Stage 2 Maestro Flow `04_settings_auth_plans_buttons.yaml` | **PASS** (`117.302s`) | Local Vault create/sync/logout, Lifetime Pro plan selection/restore & legal links, Theme switcher (including Dark mode), Default Scan Mode, Material You / Haptics / Auto-Save switches, Language Picker (13 locales + System Default), Privacy/Terms/Licenses dialogs, Dev Free↔Pro toggle, Pro Structured Card & Ingredient Sheet |
| Stage 2 13-Locale KVM Emulator Sweep | **PASS** | Clean cold-start & Settings navigation across `en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar` with zero `FATAL EXCEPTION` in `adb logcat` |

---

## 2. Bugs, Localization Gaps & Visual Defects Found and Fixed

1. **AR Highlight Bounding-Box / Pill RTL Misalignment in Arabic (`ar`)**:
   - *Symptom*: Visual inspection of `ar_01_home.png` revealed AR bounding-box pills (`Rolled Oats`, `E322`, `E471`, `Sesame Seeds`) were shifted to the right edge by RTL `Alignment.TopStart` inside `BoxWithConstraints` while Canvas rectangles used LTR pixel coordinates.
   - *Fix*: Wrapped `BoxWithConstraints` inside `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)` in `ArHighlightOverlay.kt`. Re-verified visually in `ar_01_home.png` (`47544253266`): all AR pills sit directly over their matching bounding boxes while surrounding HUD, Verdict Tray, Chips, and Navigation Bar remain mirrored in clean RTL.
2. **Untranslated `"My Profile"` Seeded Name in Non-English Locales**:
   - *Symptom*: `FamilyProfileRepository` seeds `"My Profile"` in Room DB, which leaked into `ScanProfileStrip` and `ProfilesScreen` in `de_01_home.png`, `ja_01_home.png`, `hi_01_home.png`, and `ar_01_home.png`.
   - *Fix*: Added `@Composable internal fun localizedProfileName(rawName: String?)` in `ScanComponents.kt` and applied it across `ScanProfileStrip`, `FamilyMemberChip`, and `ProfilePresetEditorCard` (`ProfilesScreen.kt`). Re-verified localized labels across all 13 locales (`Mein Profil`, `Mon profil`, `Mi perfil`, `Il mio profilo`, `Meu perfil`, `マイプロファイル`, `내 프로필`, `我的档案`, `मेरी प्रोफ़ाइल`, `Profil Saya`, `Profilim`, `ملفي الشخصي`).
3. **103 Previously Hardcoded Strings Localized Across 13 Languages**:
   - Localized hardcoded UI, dialog, ViewModel snackbar/banner, repository vault status, shelf comparison summary, and Quick Settings Tile labels (`QuickLabelCheckTileService.kt`, `ScanViewModel.kt`, `ScanViewModelHelpers.kt`, `ScanComponents.kt`, `CompareViewModel.kt`, `CompareScreen.kt`, `ShelfComparisonEngine.kt`, `ProfilesViewModel.kt`, `SettingsViewModel.kt`, `SettingsBackupCoordinator.kt`, `SettingsSectionCards.kt`, `InspectorSheets.kt`, `IngredientMatcher.kt`, `LabelModels.kt`, `FossLocalAccountRepository.kt`, `PlayGoogleAccountAuthRepository.kt`) across all 13 `values*/strings.xml` files.
4. **German Translation Refinement**:
   - Corrected `scan_btn_pin_a` (`A anheften`), `scan_btn_pin_b` (`B anheften`), and `compare_empty_shelf_subtitle` in `values-de/strings.xml` for concise button fit.
5. **Stale Debug Shortcut Resource Removal**:
   - Deleted stale `app/src/debug/res/xml/shortcuts.xml` referencing a nonexistent `.debug` applicationId suffix.
6. **Test & CI Reliability Fixes**:
   - Restored default `Locale` in `@After` inside `LocalizationTest.kt` and expanded coverage for newly localized keys.
   - Enforced strict numeric flow ordering (`01 -> 02 -> 03 -> 04`) in `.github/scripts/run-maestro.sh`, added reliable button screenshot collection into `maestro-artifacts/buttons/`, and installed Pillow cleanly before contact-sheet generation.

---

## 3. Interactive Button & Feature Verification (`buttons_contact_sheet.png` — 51 Captures)

| Screen / Flow | Screenshot Evidence | Verified Functional Result |
|---|---|---|
| Scan Home & Modes | `01_scan_home.png`, `02_scan_mode_cosmetic.png`, `03_scan_mode_food.png` | Cold launch renders Food & Cosmetic INCI filters, live/demo bench controls, profile strip, AR highlights, and Verdict Bottom Tray |
| Demo Samples & Offline Paste | `04_scan_sample_broth.png`, `05_scan_sample_inci.png`, `06_scan_paste_analyzed.png` | Loading Broth (`4009876543211`) & Botanical Cream (`3600550998877`) and analyzing custom text in `Paste Label` update verdict & ingredient chips |
| Barcode Memory, Sheets & Pinning | `07_scan_barcode_saved.png`, `08_scan_ingredient_sheet.png`, `09_scan_structured_sheet_free.png`, `10_scan_saved_to_history.png`, `11_scan_pin_a.png`, `12_scan_pin_b.png`, `13_scan_profile_strip_nav.png` | Barcode (`5012345678900`) & history item saved to Room DB; `Whey` detail sheet & `Inspect Card` Free preview open cleanly; Pin A/B and Profile `Switch` navigation confirmed |
| Profiles & Multi-Member Sweep | `14_profiles_preset_toggle.png`, `15_profiles_watchword_added.png`, `16_profiles_watchword_removed.png`, `17_profiles_pro_family_sweep.png`, `18_profiles_member_added.png`, `19_profiles_member_sweep_toggle.png`, `20_profiles_member_deleted.png` | Dietary preset toggles, custom `carrageenan` watchword CRUD, Yearly Pro preview activation, Family Sweep member `Maya` create/toggle/delete persisted cleanly |
| Additive & INCI Glossary | `21_glossary_all.png`, `22_glossary_filters.png`, `23_glossary_empty.png`, `24_glossary_search_e471.png`, `25_glossary_detail_dialog.png` | Offline index (`4554` entries), category chips (`Ambiguous` included), zero-match empty state + `Clear search`, and `E471` search + detail modal verified |
| Compare & Pantry Audit | `26_compare_shelf_ab.png`, `27_compare_swap.png`, `28_compare_history.png`, `29_compare_audit_toggle.png`, `29b_compare_export_md.png`, `30_compare_load_a.png`, `31_compare_scan_deleted.png`, `32_compare_barcodes.png`, `33_compare_barcode_deleted.png` | Side-by-side macro & trigger diffs, Slot A↔B swap, Audit toggle, Android `Intent.createChooser` Markdown export (`labelray-pantry-audit.md`), Slot A/B reload, History & Barcode deletion confirmed |
| Settings, Vault Auth & Plans | `34_settings_top.png` through `50_scan_ingredient_sheet_pro.png` | Offline Local Vault create/sync/logout, Free↔Lifetime Pro plan cards & restore, Slate-Forest dark theme, Language picker (13 locales), Privacy/Terms/OSS Licenses dialogs, Dev Free↔Pro switcher, and Pro Structured/Ingredient sheets all verified |

---

## 4. 13-Language Real Emulator Visual Verification (`i18n_contact_sheet.png` — 26 Captures)

| Locale | Home (`*_01_home.png`) | Settings (`*_02_settings.png`) | Visual, RTL & Overflow Verdict |
|---|---|---|---|
| `en` (English) | `en_01_home.png` | `en_02_settings.png` | Clean baseline layout, crisp contrast, zero crashes |
| `es` (Español) | `es_01_home.png` | `es_02_settings.png` | Translated headers, verdict banner (`EVITAR`), macro/chip buttons fit cleanly |
| `pt-BR` (Português) | `pt-BR_01_home.png` | `pt-BR_02_settings.png` | Full localization (`Meu perfil`, `Salvar código`, `Fixar A/B`), zero truncation |
| `fr` (Français) | `fr_01_home.png` | `fr_02_settings.png` | Accents & long French phrases wrap cleanly inside cards/buttons |
| `de` (Deutsch) | `de_01_home.png` | `de_02_settings.png` | `Mein Profil`, `A anheften`, `B anheften`, and Settings cards fit with no clipping |
| `it` (Italiano) | `it_01_home.png` | `it_02_settings.png` | `Il mio profilo`, `EVITA`, `Vedi scheda`, and Preferences render cleanly |
| `ja` (日本語) | `ja_01_home.png` | `ja_02_settings.png` | CJK glyphs crisp across HUD, verdict tray, bottom bar, and Settings |
| `ko` (한국어) | `ko_01_home.png` | `ko_02_settings.png` | Hangul typography & chips render cleanly without clipping |
| `zh-CN` (简体中文) | `zh-CN_01_home.png` | `zh-CN_02_settings.png` | Simplified Chinese labels concise and balanced across all controls |
| `hi` (हिन्दी) | `hi_01_home.png` | `hi_02_settings.png` | Devanagari ligatures & line height render cleanly without vertical clipping |
| `id` (Bahasa Indonesia) | `id_01_home.png` | `id_02_settings.png` | Clean Indonesian localization across all UI controls |
| `tr` (Türkçe) | `tr_01_home.png` | `tr_02_settings.png` | Turkish diacritics (`Ş`, `Ğ`, `Ü`, `Ö`, `İ`) crisp; `KAÇIN` / `Sabitle A` fit cleanly |
| `ar` (العربية — RTL) | `ar_01_home.png` | `ar_02_settings.png` | Full RTL mirroring across tabs, chips, verdict tray, Settings switches, and LTR-aligned AR bounding boxes/pills verified |
