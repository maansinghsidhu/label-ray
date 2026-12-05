# LabelRay — Complete Button, Feature & Screen Audit Matrix

**App**: LabelRay (`io.appfactory.labelray` FOSS / `com.labelray` Play)  
**Audit Scope**: Every screen, navigation bar/rail destination, top-bar action, chip, button, toggle, dialog, bottom sheet, and native Android superpower.

---

## 1. Navigation & Entry Points (`AppRoot.kt`, `MainActivity.kt`)

| Screen / Component | Control / Element | Expected Real Function | Audit Status & Fix Notes |
|---|---|---|---|
| Bottom Nav / Rail | `Scan` (`R.string.nav_scan`) | Navigates single-top to `ScanScreen` preserving state | **REAL & WORKING** |
| Bottom Nav / Rail | `Compare` (`R.string.nav_compare`) | Navigates single-top to `CompareScreen` preserving state | **REAL & WORKING** |
| Bottom Nav / Rail | `Profiles` (`R.string.nav_profiles`) | Navigates single-top to `ProfilesScreen` preserving state | **REAL & WORKING** |
| Bottom Nav / Rail | `Settings` (`R.string.nav_settings`) | Navigates single-top to `SettingsScreen` preserving state | **REAL & WORKING** |
| Native Superpower | Quick Settings Tile (`QuickLabelCheckTileService`) | Launches `MainActivity` into live Food Scan mode | **FIXED** — Localized hardcoded `"Quick Label Check"` / `"Offline AR Scan"` via `R.string.tile_quick_label_check` & `R.string.tile_quick_label_subtitle` |
| Native Superpower | App Shortcuts (`scan_food`, `scan_cosmetic`, `switch_profile`) | Deep-links into Food Scan, Cosmetic INCI Scan, or Profiles | **FIXED** — Removed stale `src/debug/res/xml/shortcuts.xml` targeting nonexistent `.debug` package suffix |
| Native Superpower | Android Share Target (`ACTION_SEND` image/text) | Runs offline OCR/matcher on shared photo or text | **REAL & WORKING** (`R.string.scan_source_shared_text` localized) |

---

## 2. Scan Screen (`ScanScreen.kt`, `ScanComponents.kt`, `ScanViewModel.kt`, `InspectorSheets.kt`)

| Section | Control / Element | Expected Real Function | Audit Status & Fix Notes |
|---|---|---|---|
| HUD Top Bar | `Food` FilterChip | Switches `ScanMode.FOOD` and re-analyzes current label | **REAL & WORKING** |
| HUD Top Bar | `Cosmetic INCI` FilterChip | Switches `ScanMode.COSMETIC_INCI` and re-analyzes current label | **REAL & WORKING** |
| HUD Top Bar (Live Camera) | Torch `IconButton` | Toggles CameraX torch flash on/off | **REAL & WORKING** |
| HUD Top Bar (Live Camera) | Freeze/Resume `IconButton` | Freezes preview frame & pauses OCR, or resumes live scan | **REAL & WORKING** |
| HUD Top Bar (Camera Granted) | Demo Bench / Live Camera `IconButton` | Toggles between live CameraX viewfinder and offline Demo/Photo Bench | **REAL & WORKING** |
| HUD Top Bar | Active Profile Strip (`Switch`) | Navigates directly to `ProfilesScreen` | **FIXED** — Resolves default `"My Profile"` to `R.string.scan_my_profile` via `localizedProfileName` across all 13 locales |
| Demo Bench Actions | `Enable Live Camera` Button | Requests `CAMERA` runtime permission and switches to live camera | **REAL & WORKING** |
| Demo Bench Actions | `Scan Photo` OutlinedButton | Opens Android Photo Picker (`PickVisualMedia`) and runs offline OCR | **REAL & WORKING** |
| Demo Bench Actions | `Paste Label` OutlinedButton | Opens `PasteLabelDialog` with editable ingredient text | **REAL & WORKING** |
| `PasteLabelDialog` | `Analyze Offline` Button | Analyzes custom text offline and updates AR highlights + verdict tray | **FIXED** — Uses localized `R.string.scan_source_pasted_label` & localized banner |
| `PasteLabelDialog` | `Cancel` TextButton | Dismisses dialog without changing current scan | **REAL & WORKING** |
| Simulated Packaging / Live AR | AR Bounding-Box Pill (`ArHighlightOverlay`) | Opens `IngredientDetailSheet` for tapped compound | **FIXED** — Wrapped `ArHighlightOverlay` inside `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)` so AR pills stay aligned over Canvas boxes in Arabic RTL |
| Simulated Packaging Card | Sample Title Display | Shows localized sample product title or parsed title | **FIXED** — Resolves `sample.titleRes` so non-English locales don't show English sample title |
| Demo Sample List | 4 Sample Cards (`Cookie`, `Broth Cube`, `Clean Bar`, `Botanical Cream`) | Loads sample text + OCR tokens, runs `IngredientMatcher`, updates tray & AR boxes | **FIXED** — Localized `"Loaded sample: ..."` status banner |
| Verdict Bottom Tray | `Save Barcode` TextButton | Opens `SaveBarcodeDialog` pre-filled with detected barcode | **REAL & WORKING** |
| `SaveBarcodeDialog` | `Save Offline` Button | Persists barcode + product name + brand to Room `barcodeMemoryDao` | **FIXED** — Localized status banner |
| `SaveBarcodeDialog` | `Cancel` TextButton | Dismisses barcode dialog | **REAL & WORKING** |
| Verdict Bottom Tray | Matched Ingredient Chips | Opens `IngredientDetailSheet` for tapped ingredient | **FIXED** — Localized trigger reason chips (`May Contain`, `Verify Source`, `Custom Watchword`) |
| Verdict Bottom Tray | `Inspect Card` Button | Opens `StructuredLabelSheet` with breakdown & Pro parser | **REAL & WORKING** |
| Verdict Bottom Tray | `Save` OutlinedButton | Opens `SaveScanDialog` | **REAL & WORKING** |
| `SaveScanDialog` | `Include in Batch Pantry Audit` FilterChip | Toggles `addToPantryAudit` flag before saving | **REAL & WORKING** |
| `SaveScanDialog` | `Save` Button | Persists scan record to Room `savedScanDao` | **FIXED** — Localized save confirmation banners |
| `SaveScanDialog` | `Cancel` TextButton | Dismisses save dialog | **REAL & WORKING** |
| Verdict Bottom Tray | `Pin A` OutlinedButton | Pins current analysis to Compare Shelf Slot A | **FIXED** — Localized banner + German `"A anheften"` |
| Verdict Bottom Tray | `Pin B` OutlinedButton | Pins current analysis to Compare Shelf Slot B | **FIXED** — Localized banner + German `"B anheften"` |
| `IngredientDetailSheet` | `Explore LabelRay Pro` Button (Free tier) | Closes sheet and navigates to `SubscriptionScreen` | **REAL & WORKING** |
| `StructuredLabelSheet` | `Explore LabelRay Pro` Button (Free tier) | Closes sheet and navigates to `SubscriptionScreen` | **REAL & WORKING** |
| `StructuredLabelSheet` | Matched Highlight Row | Switches directly to `IngredientDetailSheet` for that ingredient | **REAL & WORKING** |

---

## 3. Compare & Pantry Lab Screen (`CompareScreen.kt`, `CompareViewModel.kt`, `ShelfComparisonEngine.kt`)

| Section | Control / Element | Expected Real Function | Audit Status & Fix Notes |
|---|---|---|---|
| Sub-Tabs | `Shelf A/B` FilterChip | Switches to side-by-side comparison tab | **REAL & WORKING** |
| Sub-Tabs | `History` FilterChip | Switches to saved scans & Pantry Audit export tab | **REAL & WORKING** |
| Sub-Tabs | `Barcodes` FilterChip | Switches to offline barcode memory tab | **REAL & WORKING** |
| Shelf A/B (Free) | `Explore LabelRay Pro` Button | Navigates to `SubscriptionScreen` | **REAL & WORKING** |
| Shelf A/B (Pro) | `Load Sample A/B Pair` Button | Loads Cookie vs Clean Bar into Slot A/B and renders diff + macro deltas | **FIXED** — Localized summary, macro labels, `(B vs A)`/`N/A`, and feedback banner |
| Shelf A/B (Pro) | `Swap` OutlinedButton | Swaps Slot A and Slot B and recomputes diff | **REAL & WORKING** |
| History (Free) | `Explore LabelRay Pro` Button | Navigates to `SubscriptionScreen` | **REAL & WORKING** |
| History (Pro) | `Markdown` OutlinedButton | Exports Pantry Audit `.md` to cache and launches share chooser | **FIXED** — Localized export titles & feedback |
| History (Pro) | `CSV` OutlinedButton | Exports Pantry Audit `.csv` (formula-escaped) and launches share chooser | **FIXED** — Localized export titles & feedback |
| History (Pro) | `Printable PDF` Button | Generates native multi-page PDF and launches share chooser | **FIXED** — Localized export titles & feedback |
| History Card | `Load A` TextButton | Loads saved scan into Compare Slot A and switches to `Shelf A/B` | **FIXED** — Localized feedback banner |
| History Card | `Load B` TextButton | Loads saved scan into Compare Slot B and switches to `Shelf A/B` | **FIXED** — Localized feedback banner |
| History Card | `Audit` FilterChip | Toggles `isInPantryAudit` in Room DB | **REAL & WORKING** |
| History Card | Delete `IconButton` -> `Delete` / `Cancel` | Confirms and deletes saved scan from Room DB | **REAL & WORKING** |
| Barcodes Card | Delete `IconButton` -> `Delete` / `Cancel` | Confirms and deletes barcode record from Room DB | **FIXED** — Localized `lastVerdict.labelRes` instead of raw enum name |

---

## 4. Profiles & Additive Glossary Screen (`ProfilesScreen.kt`, `ProfilesViewModel.kt`)

| Section | Control / Element | Expected Real Function | Audit Status & Fix Notes |
|---|---|---|---|
| Sub-Tabs | `Dietary Profiles` FilterChip | Switches to profile/preset editor | **REAL & WORKING** |
| Sub-Tabs | `E-Numbers & INCI` FilterChip | Switches to 4,550+ term offline FTS glossary | **REAL & WORKING** |
| Family Sweep (Free) | `Explore LabelRay Pro` Button | Navigates to `SubscriptionScreen` | **REAL & WORKING** |
| Family Sweep (Pro) | `Multi-Member Family Sweep` Switch row | Enables/disables multi-profile scanning | **REAL & WORKING** |
| Family Sweep (Pro) | Member Name FilterChip | Selects profile for preset & watchword editing | **REAL & WORKING** |
| Family Sweep (Pro) | `ON` / `OFF` FilterChip | Toggles member active state in Family Sweep (keeps >= 1 active) | **REAL & WORKING** |
| Family Sweep (Pro) | Delete Member `IconButton` -> `Remove` / `Cancel` | Confirms and removes family member (when > 1 exists) | **REAL & WORKING** |
| Family Sweep (Pro) | `Add Family Member` OutlinedButton -> `Create` / `Cancel` | Opens dialog, validates name, creates Room profile & enables Sweep | **FIXED** — Localized status banner |
| Preset Editor | 9 Dietary/INCI Preset FilterChips | Toggles preset on active profile in Room DB | **REAL & WORKING** |
| Watchwords | `Personal Avoid Watchwords` TextField + `+` Button | Validates >= 2 chars and persists custom avoid term | **FIXED** — Localized short-watchword error message |
| Watchwords | Watchword `FilterChip` (with `X`) | Removes custom watchword from profile | **REAL & WORKING** |
| Glossary | Search `OutlinedTextField` | Debounced Room FTS4 query across E-numbers, allergens & INCI | **REAL & WORKING** |
| Glossary | 5 Category FilterChips (`All`, `E-Numbers`, `Allergens`, `Cosmetic INCI`, `Ambiguous`) | Filters glossary catalog | **REAL & WORKING** |
| Glossary | `Clear search` OutlinedButton (empty state) | Resets query & filter to `All` | **REAL & WORKING** |
| Glossary | `GlossaryEntryRow` -> `GlossaryDetailDialog` -> `Done` | Opens full origin/ambiguity/synonym breakdown dialog | **REAL & WORKING** |

---

## 5. Settings, Auth & Subscription Screens (`SettingsScreen.kt`, `AuthScreen.kt`, `SubscriptionScreen.kt`)

| Section | Control / Element | Expected Real Function | Audit Status & Fix Notes |
|---|---|---|---|
| Account Card | `Create Local Vault Profile` / `Sign In / Create Account` Button | Navigates to `AuthScreen` | **REAL & WORKING** |
| Account Card (Signed In) | `Sync Now` Button | Syncs profiles to Local Vault or Cloud Firestore | **FIXED** — Localized sync timestamp & status messages |
| Account Card (Signed In) | `Log Out` OutlinedButton -> `Log Out` / `Cancel` | Confirms and signs out while preserving local scans & profiles | **FIXED** — Localized sign-out status |
| Account Card (Play Signed In) | `Delete Account` -> 2-step Confirm + Re-auth | Re-authenticates if needed and permanently deletes cloud account | **FIXED** — Localized re-auth/delete messages |
| Account Card | Status Banner `OK` TextButton | Clears auth status banner | **REAL & WORKING** |
| Subscription Card | `Compare Plans & Upgrade` / `Manage Plan & Billing` Button | Navigates to `SubscriptionScreen` | **REAL & WORKING** |
| Preferences Card | Theme Chips (`Follow System`, `Warm Parchment`, `Slate-Forest`) | Persists `ThemePreference` to DataStore & updates theme live | **REAL & WORKING** |
| Preferences Card | Default Mode Chips (`Food Labels`, `Cosmetic INCI`) | Persists default scan mode to DataStore | **REAL & WORKING** |
| Preferences Card | `Material You Chrome` Switch | Toggles dynamic color in DataStore | **REAL & WORKING** |
| Preferences Card | `Allergen Lock Haptics` Switch | Toggles haptic alert in DataStore | **REAL & WORKING** |
| Preferences Card | `Auto-Save History` Switch | Toggles automatic scan history saving | **REAL & WORKING** |
| Language Card | `Language` Row -> `LanguagePickerDialog` (14 options + `Cancel`) | Sets per-app locale via `AppLocaleManager` | **REAL & WORKING** |
| Data & Privacy Card | `Export JSON` OutlinedButton | Opens SAF `CreateDocument` to export JSON backup | **FIXED** — Localized backup export/error messages |
| Data & Privacy Card | `Restore JSON` OutlinedButton | Opens SAF `OpenDocument` to import JSON backup | **FIXED** — Localized backup import/error messages |
| Data & Privacy Card | `Clear Scans (N)` OutlinedButton -> `Clear Scans` / `Cancel` | Confirms & clears Room scan history cache | **FIXED** — Localized feedback banner |
| Data & Privacy Card | `Privacy Policy` TextButton -> `Close` | Opens Privacy Policy dialog | **REAL & WORKING** |
| Data & Privacy Card | `Terms of Service` TextButton -> `Close` | Opens Terms of Service dialog | **REAL & WORKING** |
| About Card | `Rate App` OutlinedButton | Opens store listing or fallback browser / snackbar | **REAL & WORKING** |
| About Card | `Share` OutlinedButton | Opens Android Share sheet with app link | **REAL & WORKING** |
| About Card | `Send Feedback` OutlinedButton | Opens email chooser or snackbar if no email client | **REAL & WORKING** |
| About Card | `Open-Source Licenses` TextButton -> `Close` | Opens OSS Licenses dialog | **REAL & WORKING** |
| Developer Card | `Developer / Preview` Expandable Row | Expands/collapses Preview Mode toggle | **REAL & WORKING** |
| Developer Card | `Preview Mode (Free ↔ Pro)` Switch | Switches `AppTier` between `FREE` and `PRO` at runtime | **FIXED** — Localized feedback banner |
| `AuthScreen` | Back `IconButton` | Pops back stack without sign-in | **REAL & WORKING** |
| `AuthScreen` (FOSS) | Name & Note fields + `Save Local Vault Profile` Button | Saves local vault profile & returns | **REAL & WORKING** |
| `AuthScreen` (Play) | `Continue with Google`, `Sign In`/`Create Account` chips, Email/Password + Show/Hide Password, Submit, `Forgot Password?` -> `Send Reset Link`/`Cancel` | Full Credential Manager + Firebase Auth with Local Preview fallback | **REAL & WORKING** |
| `AuthScreen` | `Continue Without Account (Offline Mode)` OutlinedButton | Pops back stack cleanly (zero login wall) | **REAL & WORKING** |
| `SubscriptionScreen` | Back `IconButton` | Pops back stack & clears transient feedback | **REAL & WORKING** |
| `SubscriptionScreen` | Plan Cards (`Monthly`, `Yearly`, `Lifetime`) | Selects active `BillingPlan` | **REAL & WORKING** |
| `SubscriptionScreen` | `Upgrade with ...` / `Switch Active Preview (...)` Button | Activates Pro Preview for selected plan | **FIXED** — Uses localized `plan.titleRes` & localized feedback |
| `SubscriptionScreen` | `Restore Purchases` OutlinedButton | Calls `EntitlementRepository.restorePurchases()` | **FIXED** — Localized restore feedback |
| `SubscriptionScreen` | `Manage Subscription` OutlinedButton (Play only) | Opens Play Store subscription manager | **REAL & WORKING** |
| `SubscriptionScreen` | `Terms of Service` & `Privacy Policy` TextButtons | Opens legal dialogs | **REAL & WORKING** |
