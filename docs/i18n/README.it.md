# LabelRay

> **Evidenziatore AR offline con fotocamera dal vivo per etichette alimentari e cosmetiche — zero pubblicità, zero tracker, nessuna registrazione obbligatoria.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**ID Pacchetto:** `io.appfactory.labelray` · **Versione:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Identità Visiva e Superfici

LabelRay unisce un'estetica **Spezieria Botanica & HUD da Supermercato ad Alta Leggibilità** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) alla leggibilità immediata sotto luci al neon intense o nei reparti cosmetici poco illuminati:

| Modalità Chiara — Pergamena Botanica Calda | Modalità Scura — Foresta Ardesia Profonda | HUD AR dal Vivo & Banco Foto |
| :--- | :--- | :--- |
| Sfondo pergamena grezza (`#FAF8F3`) e lino da spezieria (`#F3EFE4`) con inchiostro pino scuro (`#111A16`) per una lettura diurna nitida. | Sfondo foresta ardesia (`#0F1714`) e schede muschio-ardesia (`#1A2822`) con riquadri AR Smeraldo Segnale (`#34D399`) e Ocra Ambra (`#FBBF24`). | Riquadri forma + colore (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), valori tabellari `JetBrains Mono` (`tnum`) per numeri E/macro e banco interattivo quando la fotocamera non è disponibile. |

## Screenshot

| HUD AR dal Vivo (Chiaro) | Scansione INCI Foresta Scura | Confronto A/B Scaffale | Famiglia & Spiegazione Numeri E |
| :---: | :---: | :---: | :---: |
| ![HUD dal Vivo Chiaro](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![INCI Foresta Scura](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Confronto A/B](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Spiegazione Famiglia](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Superpoteri Nativi Android
- **Riquadro Impostazioni Rapide (`QuickLabelCheckTileService`)**: Avvia subito la scansione AR offline delle etichette da qualsiasi schermata di Android.
- **Scorciatoie App Statiche (`shortcuts.xml`)**: Vai direttamente a *Scan Food*, *Scan Cosmetic INCI* o *Switch Profile*.
- **Destinazione Condivisione Android (`ACTION_SEND`)**: Condividi foto di prodotti (`image/*`) o elenchi di ingredienti copiati (`text/plain`) da qualsiasi app direttamente nell'evidenziatore AR e parser strutturato di LabelRay.

---

## Garanzia di Privacy

| Garanzia | Comportamento di LabelRay |
| :--- | :--- |
| **Accesso alla Rete (`foss`)** | **Zero permessi `INTERNET`** nella variante open source `foss` — offline per costruzione |
| **Esecuzione Offline** | OCR, decodifica codici a barre e ricerca FTS5 su **oltre 4.550 termini (703 voci canoniche)** **100% sul dispositivo** |
| **Pubblicità e Tracker** | **Zero pubblicità, zero SDK pubblicitari, zero analitiche, zero telemetria** |
| **Barriera Account e Login** | **Zero registrazione obbligatoria** — si apre direttamente sullo scanner dal vivo e banco foto |
| **Proprietà Dati & Auth Cloud** | Cronologia e profili locali restano privati. L'accesso opzionale con Google o Email/Password (tenant `label-ray-6znuw` + database Firestore `label-ray`) abilita la sincronizzazione cloud dei profili familiari con conferma di disconnessione, eliminazione account in due passaggi, backup/ripristino JSON locale e Privacy Policy & Termini di Servizio in-app. |

---

## Funzionalità Gratis vs Pro

LabelRay offre piani flessibili Gratis e Pro (Mensile, Annuale, A vita) senza pubblicità. Gestisci i piani nella schermata dedicata **Gestione Abbonamento e Piani**, oppure prova entrambi i livelli in qualsiasi momento dalla discreta sezione richiudibile **Sviluppatore / Anteprima** in fondo alle Impostazioni.

| Capacità | Gratis | Pro (100% sul dispositivo) |
| :--- | :---: | :---: |
| Riquadri AR CameraX dal vivo Rosso / Ambra / Verde (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Sì | Sì |
| Oltre 4.550 termini offline per E100–E1521, allergeni e INCI (703 voci canoniche, Room FTS5) | Sì | Sì |
| Filtri alimentari e INCI (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + lista personalizzata | Sì | Sì |
| Memoria locale codici a barre, cronologia e banco interattivo foto/campioni | Sì | Sì |
| Riquadro Impostazioni Rapide, Scorciatoie Statiche e Android Share Target (`image/*`, `text/plain`) | Sì | Sì |
| Parser multicampo strutturato (ingredienti, contaminazioni crociate, allergeni e valori nutrizionali) | — | Sì |
| Profili famiglia multi-membro con dettaglio dei trigger per ciascun membro in una sola passata | — | Sì |
| Spiegazione in linguaggio chiaro dei numeri E e sinonimi chimici | — | Sì |
| Confronto A/B affiancato (trigger, diciture `May Contain` e differenze nutrizionali) | — | Sì |
| Esportazione batch audit dispensa (Markdown, CSV, PDF stampabile tramite Android Share Sheet) | — | Sì |

---

## Architettura Dual-Flavor (`foss` vs `play`)

LabelRay isola in modo pulito le dipendenze di distribuzione in due product flavor Gradle sulla dimensione `distribution` in [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Build 100% open source per **F-Droid**, **IzzyOnDroid** e **GitHub Releases**. Utilizza **Tesseract4Android** Apache-2.0 (`4.9.0`, JitPack limitato rigorosamente a `cz.adaptech.tesseract4android` in `settings.gradle.kts`) con dati addestrati inglesi `tesseract-ocr/tessdata_fast` integrati (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4.113.088` byte) + **ZXing Core** (`3.5.3`, Apache-2.0) e `FossLocalAccountRepository` senza Google Play Services, senza tracker, con `android:allowBackup="false"` e `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: Build Google Play con **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** e sincronizzazione opzionale dei profili tramite **Android Credential Manager + Firebase Auth / Firestore** (risolvendo `default_web_client_id` da `src/play/google-services.json` o `GOOGLE_WEB_CLIENT_ID`, con fallback automatico a Local Google Sign-In Preview quando non configurato o sotto test) strettamente isolato in `app/src/play/`.

---

## Compilazione da Sorgenti e Licenza

Distribuito sotto **Apache License 2.0** ([`LICENSE`](../../LICENSE)). I font inclusi (`Plus Jakarta Sans`, `JetBrains Mono`) sono sotto licenza SIL OFL 1.1. Richiede **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Per compilare l'APK open source riproducibile di rilascio:

```bash
./gradlew assembleFossRelease
```

---

## Avviso Informativo Non Medico

> **Importante:** LabelRay è un supporto informativo e organizzativo per la spesa e la cosmesi — **non** è un dispositivo medico, un test allergologico clinico né un ente di certificazione religiosa. La precisione dell'OCR sul dispositivo può risentire di riflessi, confezioni curve, stampa rovinata o illuminazione, e i produttori possono cambiare formulazione senza preavviso. **Verifica sempre la confezione fisica del prodotto prima del consumo o dell'uso**, specialmente in caso di allergie gravi o anafilassi.
