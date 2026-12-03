# LabelRay

> **Offline-Live-Kamera-AR-Highlighter für Lebensmittel- & Kosmetik-Zutatenlisten — keine Werbung, keine Tracker, kein Kontozwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**Paket-ID:** `io.appfactory.labelray` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Visuelle Identität & Oberflächen

LabelRay verbindet eine **Botanische Apotheke & High-Legibility-Supermarkt-HUD**-Ästhetik ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) mit sekundenschneller Lesbarkeit unter grellem Supermarktlicht oder in gedimmten Kosmetikregalen:

| Heller Modus — Warmes Botanisches Pergament | Dunkler Modus — Tiefes Schiefer-Waldgrün | Live-AR & Foto-Werkbank-HUD |
| :--- | :--- | :--- |
| Ungebleichter Pergament-Hintergrund (`#FAF8F3`) und Apotheker-Leinen (`#F3EFE4`) mit tiefer Kieferntinte (`#111A16`) für scharfe Tageslesbarkeit. | Schieferwald-Hintergrund (`#0F1714`) und Moosschiefer-Karten (`#1A2822`) mit leuchtendem Signalsmaragd (`#34D399`) und Bernsteinocker (`#FBBF24`). | Form-+Farbe-Rahmen (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), tabellarische `JetBrains Mono` (`tnum`) E-Nummern-/Makro-Anzeigen und eine interaktive Werkbank ohne Kamera. |

## Screenshots

| Live-AR-HUD (Hell) | Dunkelwald-INCI-Scan | Regal-A/B-Vergleich | Familie & E-Nummern-Erklärer |
| :---: | :---: | :---: | :---: |
| ![Live HUD Hell](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![Dark Forest INCI](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Shelf A/B Compare](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Family Explainer](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Native Android-Extras
- **Schnelleinstellungskachel (`QuickLabelCheckTileService`)**: Direkt von überall in Android in den Offline-AR-Etikettenscan starten.
- **Statische App-Verknüpfungen (`shortcuts.xml`)**: Direkt zu *Scan Food*, *Scan Cosmetic INCI* oder *Switch Profile* springen.
- **Android-Teilen-Ziel (`ACTION_SEND`)**: Produktfotos (`image/*`) oder kopierte Zutatenlisten (`text/plain`) aus jeder App direkt an LabelRays AR-Highlighter und strukturierten Parser senden.

---

## Datenschutzgarantie

| Garantie | Verhalten von LabelRay |
| :--- | :--- |
| **Netzwerkzugriff (`foss`)** | **Keine `INTERNET`-Berechtigung** im Open-Source-Flavor `foss` — technisch erzwungen offline |
| **Offline-Ausführung** | OCR, Barcode-Dekodierung und FTS5-Glossarsuche über **4.550+ Begriffe (703 kanonische Einträge)** **100 % auf dem Gerät** |
| **Werbung & Tracker** | **Keine Werbung, keine Werbe-SDKs, keine Analytik, keine Telemetrie** |
| **Konto- & Login-Zwang** | **Keine Registrierungspflicht** — startet direkt im Live-Scanner und auf der Foto-Werkbank |
| **Datenhoheit & Cloud-Auth** | Scanverlauf und lokale Profile bleiben privat. Optionales Google- oder E-Mail/Passwort-Login (Tenant `label-ray-6znuw` + benannte Firestore-Datenbank `label-ray`) ermöglicht Cloud-Sync von Familienprofilen mit Abmeldebestätigung, zweistufiger Kontolöschung, lokalem JSON-Backup/-Restore sowie integrierter Datenschutzerklärung und Nutzungsbedingungen. |

---

## Free vs. Pro im Vergleich

LabelRay bietet flexible Free- und Pro-Tarife (Monatlich, Jährlich, Dauerhaft) ohne Werbung. Verwalte Tarife auf dem eigenen Bildschirm **Abo- & Tarifverwaltung** oder teste beide Stufen jederzeit im unauffälligen ausklappbaren Bereich **Entwickler / Vorschau** ganz unten in den Einstellungen.

| Funktion | Free | Pro (100 % auf dem Gerät) |
| :--- | :---: | :---: |
| Live-CameraX-AR-Rahmen Rot / Gelb / Grün (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Ja | Ja |
| 4.550+ durchsuchbare Offline-Begriffe zu E100–E1521, Allergenen & INCI (703 kanonische Einträge, Room FTS5) | Ja | Ja |
| Ernährungs- & INCI-Filter (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + eigene Verbotsliste | Ja | Ja |
| Lokaler Barcode-Speicher, Scanverlauf & interaktive Foto-/Beispieletiketten-Werkbank | Ja | Ja |
| Schnelleinstellungskachel, statische App-Verknüpfungen & Android-Teilen-Ziel (`image/*`, `text/plain`) | Ja | Ja |
| Strukturierter Mehrfeld-Parser (Zutaten, Spurenhinweise, Allergene & Nährwertzeilen) | — | Ja |
| Familienprofile für mehrere Personen mit Auslöser-Aufschlüsselung pro Person in einem Scan | — | Ja |
| Verständlicher Erklärer für E-Nummern und chemische Synonyme | — | Ja |
| Regal-A/B-Vergleich nebeneinander (Auslöser, `May Contain`-Klauseln & Makro-Deltas) | — | Ja |
| Vorrats-Audit-Stapel-Export (Markdown, CSV, druckbares PDF über Android Share Sheet) | — | Ja |

---

## Dual-Flavor-Architektur (`foss` vs `play`)

LabelRay trennt Distributionsabhängigkeiten sauber über zwei Gradle Product Flavors auf der Dimension `distribution` in [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: 100 % Open-Source-Build für **F-Droid**, **IzzyOnDroid** und **GitHub Releases**. Nutzt Apache-2.0 **Tesseract4Android** (`4.9.0`, JitPack in `settings.gradle.kts` strikt auf `cz.adaptech.tesseract4android` begrenzt) mit gebündelten englischen `tesseract-ocr/tessdata_fast`-Trainingsdaten (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4.113.088` Bytes) + **ZXing Core** (`3.5.3`, Apache-2.0) und `FossLocalAccountRepository` ohne Google Play Services, ohne Tracker, mit `android:allowBackup="false"` und `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: Google-Play-Build mit gebündelter **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** sowie optionalem **Android Credential Manager + Firebase Auth / Firestore** Profil-Sync (löst `default_web_client_id` aus `src/play/google-services.json` oder `GOOGLE_WEB_CLIENT_ID` auf und fällt im unkonfigurierten Zustand oder in Tests nahtlos auf Local Google Sign-In Preview zurück), strikt isoliert unter `app/src/play/`.

---

## Aus dem Quellcode bauen & Lizenz

Lizenziert unter der **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Gebündelte Schriftarten (`Plus Jakarta Sans`, `JetBrains Mono`) stehen unter SIL OFL 1.1. Erfordert **JDK 17** und **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Zum Bauen des reproduzierbaren Open-Source-Release-APKs:

```bash
./gradlew assembleFossRelease
```

---

## Nicht-medizinischer Informationshinweis

> **Wichtig:** LabelRay ist ein Informations- und Organisationshelfer für Einkauf und Kosmetik — **kein** Medizinprodukt, kein klinischer Allergietest und keine religiöse Zertifizierungsstelle. Die lokale OCR-Genauigkeit kann durch Spiegelungen, gewölbte Verpackungen, beschädigten Druck oder Beleuchtung beeinträchtigt werden, und Hersteller können Rezepturen ohne Ankündigung ändern. **Prüfe vor Verzehr oder Anwendung immer die physische Produktverpackung**, insbesondere bei schweren Allergien oder Anaphylaxie.
