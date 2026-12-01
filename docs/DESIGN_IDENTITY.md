# Design Identity — LabelRay

**Package**: `io.appfactory.labelray`  
**Slug**: `label-ray`  
**Tagline**: Offline live-camera AR highlighter for food & cosmetic ingredient labels

---

## 1. Archetype
**Botanical Apothecary & High-Legibility Grocery HUD**  
*(Distinct from ChromaTrue's neutral 18% middle-grey Optical Precision Instrument: LabelRay pairs warm apothecary parchment and deep slate-forest field-guide surfaces with instant, high-contrast semantic AR highlight boxes over real grocery and cosmetic packaging.)*

## 2. Brand Mood & Core Visual Principle
A calm, trustworthy pocket apothecary and grocery aisle scanner built for split-second readability under harsh supermarket fluorescents or dim cosmetic aisles.  
Unlike bloated cloud barcode apps that hide behind ad banners, paywalls, or login walls while failing on local/store-brand items, LabelRay opens straight into an uncluttered live viewfinder + instant ingredient inspector backed by warm paper cards and unmistakable color-plus-shape AR verdicts.

- **Light Mode ("Warm Botanical Parchment")**: Warm unbleached parchment canvas (`#FAF8F3`) and apothecary linen (`#F3EFE4`) with hairline sage-bone borders (`#D6D0C0`) and deep pine ink (`#111A16`).
- **Dark Mode ("Deep Slate-Forest")**: Rich botanical slate-forest background (`#0F1714`) and elevated moss-slate cards (`#1A2822`), engineered for comfortable evening grocery runs and high-contrast luminous AR overlays.

## 3. Color System (`ui/theme/Color.kt`)
### Signature Brand Palette (Default)
| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `background` | `#FAF8F3` | `#0F1714` | Botanical parchment / deep slate-forest canvas |
| `surface` | `#F3EFE4` | `#15201B` | Elevated apothecary field tray & sheets |
| `surfaceContainerLow` | `#FFFFFF` | `#1A2822` | Crisp ingredient & structured label specimen cards |
| `surfaceContainerHigh` | `#E8E2D2` | `#22342C` | Profile chips, segmented toggles, filter trays |
| `primary` | `#15803D` | `#34D399` | Signal Emerald — safe verdicts, primary actions, active scan lock |
| `onPrimary` | `#FFFFFF` | `#052E1E` | High-contrast label on primary |
| `primaryContainer` | `#D1FAE5` | `#064E3B` | Active dietary preset & safe highlight container |
| `onPrimaryContainer` | `#064E3B` | `#A7F3D0` | Text/icon on primary container |
| `secondary` | `#2F4F44` | `#94B8A8` | Deep botanical sage controls & metadata accents |
| `tertiary` | `#D97706` | `#FBBF24` | Amber Ochre — ambiguous/check ingredient alerts & Pro badges |
| `tertiaryContainer` | `#FEF3C7` | `#451A03` | Ambiguous ingredient highlight container |
| `error` | `#DC2626` | `#F87171` | Crisp Coral-Red — allergen/avoid AR box & trigger alert |
| `errorContainer` | `#FEE2E2` | `#450A0A` | Avoid trigger card container |
| `outline` | `#D6D0C0` | `#2D4037` | 1dp botanical rule lines & card borders |
| `onSurface` | `#111A16` | `#EDF5F1` | High-contrast (>= 12:1) primary ink |
| `onSurfaceVariant` | `#45544D` | `#AFC4B9` | Secondary E-numbers, synonym subtitles, disclaimers |

### Semantic AR Box & Accessibility Rule (Shape + Hue — Never Hue Alone)
Every AR bounding box, verdict chip, and glossary badge pairs an unmistakable geometric marker and uppercase code with its semantic color:
- **Avoid / Trigger (`AVOID`)**: Coral-Red (`#DC2626` / `#F87171`) + Triangle/Octagon (`▲ AVOID`)
- **Ambiguous / Verify Source (`AMBIGUOUS`)**: Amber Ochre (`#D97706` / `#FBBF24`) + Diamond (`◆ CHECK`)
- **Safe / Cleared (`SAFE`)**: Signal Emerald (`#15803D` / `#34D399`) + Filled Circle (`● SAFE`)
- **Cross-Contact Clause (`MAY CONTAIN`)**: Dashed Amber/Coral Pill (`⚠ MAY CONTAIN`)

### Material You Dynamic Color Strategy
- **Default**: `false` — ships with LabelRay's Botanical Apothecary + Signal AR palette so Red/Amber/Emerald safety verdicts remain semantically invariant and unmistakable across all devices.
- **Settings Toggle**: `"Material You Chrome"` opt-in toggle in Settings (surfaces/buttons adopt wallpaper palette while semantic Red/Amber/Emerald AR bounding boxes always stay calibrated for safety).

## 4. Typography Pairing (`res/font/` + `ui/theme/Type.kt`)
- **Display & UI Readability**: **Plus Jakarta Sans** (`plus_jakarta_sans_regular.ttf`, `plus_jakarta_sans_medium.ttf`, `plus_jakarta_sans_semibold.ttf`, `plus_jakarta_sans_bold.ttf`) — warm geometric legibility for grocery verdicts, multi-member family tags, and long ingredient paragraphs.
- **Codes, Macros & Identifiers**: **JetBrains Mono** (`jetbrains_mono_regular.ttf`, `jetbrains_mono_medium.ttf`) with `fontFeatureSettings = "tnum"` on ALL E-numbers (`E471`, `E120`), INS/CAS numbers, barcodes (`EAN-13`), nutrition macro tables (`g`, `mg`, `kcal`), and AR match counters so live numbers stay rock-steady.

## 5. Layout Architecture & Key Surfaces
1. **Scan (`ScanScreen` — Instant-Value Landing Screen, Zero Login Wall)**:
   - Edge-to-edge live CameraX viewfinder (`PreviewView` + `ImageAnalysis`) with real-time Compose `Canvas` AR highlight boxes drawn directly over detected ingredient words/lines.
   - Top Apothecary HUD bar (`statusBarsPadding()`): `Food` ↔ `Cosmetic INCI` mode toggle, active Diet / Family Sweep quick-picker chip, Torch, Freeze Frame, and Photo/Bench trigger.
   - **Camera Fallback / Interactive Demo & Photo Bench**: When camera permission is pending/declined or running on a camera-less device/emulator, renders an immediately usable interactive bench with `"Grant Camera"`, `"Pick Product Photo"`, `"Paste Label Text"`, and 4 instant realistic sample labels (*Oat & Almond Cookie*, *Savory Broth Cube*, *Sensitive Skin Serum INCI*, *Artisan Dark Chocolate*) with simulated AR highlight boxes so every workflow works on first tap.
   - Bottom floating Verdict Card (`navigationBarsPadding()`): Overall safety verdict, tabular `Avoid / Check / Safe` counters, tapped-ingredient quick callout, local barcode badge, and 1-tap `Inspect Card` / `Save` / `Compare A/B`.
   - Compact non-medical disclaimer banner clearly visible in scanner sheet & about card.
2. **Compare & Pantry (`CompareScreen`)**:
   - **Side-by-Side Shelf A/B Comparison (`PRO`)**: Compare Product A vs Product B ingredient triggers, `May Contain` clauses, and nutrition macro deltas (`tnum`).
   - **Scan History & Local Barcode Memory**: Searchable local Room history + cached personal barcode dictionary.
   - **Batch Pantry Audit Export (`PRO`)**: Select items and export formatted Markdown, CSV, or printable PDF via Android Share Sheet / SAF.
3. **Profiles & Glossary (`ProfilesScreen`)**:
   - **Dietary & Cosmetic INCI Presets**: Free instant toggles (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + custom avoid list.
   - **Multi-Member Family Profiles (`PRO`)**: Unlimited named profiles (`Kid Nut/Dairy`, `Parent Low-FODMAP / Halal`, `Sensitive Skin INCI`) with single-sweep per-member trigger breakdown.
   - **4,500+ Entry Room FTS5 Glossary**: Instant offline full-text search across E100–E1521, hidden allergen synonyms, and cosmetic INCI compounds.
4. **Settings (`SettingsScreen`)**:
   - **Free ↔ Pro Preview Switcher**: 1-tap runtime toggle (`BuildConfig.BILLING_ENABLED = false`) + clear Free vs Pro capability matrix.
   - **Optional Account & Profile Sync Card**:
     - `play` flavor: Android Credential Manager (`GetSignInWithGoogleOption`) using `BuildConfig.GOOGLE_WEB_CLIENT_ID`, automatically offering a seamless Local Google Sign-In Preview mode when `GOOGLE_WEB_CLIENT_ID` is blank — never blocking offline scanning.
     - `foss` flavor: 100% zero-GMS `FossLocalAccountRepository` with optional local vault profile badge.
   - Theme, Material You toggle, Allergen Lock Haptics toggle, and full non-medical informational disclaimer.

## 6. Signature Micro-Interactions & Tactile Haptics
1. **Live AR Bounding-Box Lock Overlay (`Canvas`)**: Rounded semantic callout boxes with corner registration ticks and subtle spring pulse (`animateFloatAsState`) around live OCR triggers; tapping any box highlights its corresponding chemical/allergen chip smoothly.
2. **Crisp Detent Haptics**:
   - `HapticFeedbackType.LongPress` distinct warning detent when an `AVOID` allergen bounding box newly locks onto a scanned label (debounced per scan signature so it never chatters continuously).
   - `HapticFeedbackType.TextHandleMove` light mechanical click when switching `Food ↔ Cosmetic INCI`, toggling dietary presets, or tapping an AR highlight box.
3. **Animated Verdict Pill**: `animateColorAsState` + `AnimatedContent` numeric roll on `Avoid / Check / Safe` counters while `JetBrains Mono` (`tnum`) prevents layout jitter.

## 7. Native Android Superpowers
1. **Quick Settings Tile (`QuickLabelCheckTileService`)**: `"Quick Label Check"` tile launches straight into live offline AR label scanning from anywhere on Android.
2. **Static App Shortcuts (`shortcuts.xml`)**: `"Scan Food"`, `"Scan Cosmetic INCI"`, and `"Switch Profile"`.
3. **Android Share Target (`ACTION_SEND` `image/*` & `text/plain`)**: Share product photos, WhatsApp screenshots, or ingredient text directly into LabelRay's AR highlighter and structured parser.

## 8. Non-Negotiable UX & Accessibility Guarantees
- **Edge-to-Edge**: `enableEdgeToEdge()`, explicit `WindowInsets.safeDrawing` / `statusBarsPadding()` / `navigationBarsPadding()` / `imePadding()`.
- **Zero Login Wall & Zero Internet Required for Scanning**: Instant first-run scan value with zero account gate and zero `INTERNET` permission in `foss`.
- **Adaptive & Accessible**: `WindowWidthSizeClass` responsive navigation (`NavigationBar` on compact, `NavigationRail` + two-pane inspector/comparison on medium/expanded), `>= 48.dp` touch targets, complete `contentDescription` / semantics labels, `>= 4.5:1` contrast, tested up to `1.5x` font scale.
