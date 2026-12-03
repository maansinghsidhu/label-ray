# LabelRay

> **Surligneur AR par caméra en direct et hors ligne pour étiquettes d'ingrédients alimentaires et cosmétiques — zéro pub, zéro traceur, zéro inscription obligatoire.**

> **Langues:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**ID du paquet :** `io.appfactory.labelray` · **Version :** `1.0.0` (`10000`) · **SDK :** `minSdk 26` / `targetSdk 35` · **Stack :** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Identité Visuelle et Surfaces

LabelRay allie une esthétique d'**Apothicaire Botanique et HUD d'Épicerie Haute Lisibilité** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) à une lecture instantanée sous les néons de supermarché ou dans les rayons cosmétiques tamisés :

| Mode Clair — Parchemin Botanique Chaud | Mode Sombre — Forêt Ardoise Profonde | HUD AR en Direct & Banc Photo |
| :--- | :--- | :--- |
| Toile parchemin écru (`#FAF8F3`) et lin d'apothicaire (`#F3EFE4`) avec encre pin profond (`#111A16`) pour une lecture diurne nette. | Toile forêt ardoise (`#0F1714`) et cartes mousse-ardoise (`#1A2822`) avec cadres AR Émeraude Signal (`#34D399`) et Ocre Ambre (`#FBBF24`). | Cadres forme + couleur (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), chiffres tabulaires `JetBrains Mono` (`tnum`) pour numéros E/macros et banc interactif sans caméra. |

## Captures d'Écran

| HUD AR en Direct (Clair) | Scan INCI Forêt Sombre | Comparaison A/B en Rayon | Famille & Explicateur de Numéros E |
| :---: | :---: | :---: | :---: |
| ![HUD en Direct Clair](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![INCI Forêt Sombre](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Comparaison A/B](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Explicateur Famille](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Atouts Natifs Android
- **Tuile Paramètres rapides (`QuickLabelCheckTileService`)** : Lancez directement le scan AR d'étiquettes hors ligne depuis n'importe où sur Android.
- **Raccourcis d'application statiques (`shortcuts.xml`)** : Accédez directement à *Scan Food*, *Scan Cosmetic INCI* ou *Switch Profile*.
- **Cible de partage Android (`ACTION_SEND`)** : Partagez des photos de produits (`image/*`) ou des listes d'ingrédients collées (`text/plain`) depuis n'importe quelle application vers le surligneur AR et l'analyseur structuré de LabelRay.

---

## Garantie de Confidentialité

| Garantie | Comportement de LabelRay |
| :--- | :--- |
| **Accès réseau (`foss`)** | **Zéro permission `INTERNET`** dans la variante open source `foss` — hors ligne par conception |
| **Exécution hors ligne** | OCR, décodage de codes-barres et recherche FTS5 sur **plus de 4 550 termes (703 entrées canoniques)** **100 % sur l'appareil** |
| **Publicités et traceurs** | **Zéro pub, zéro SDK publicitaire, zéro analytique, zéro télémétrie** |
| **Mur de compte et connexion** | **Zéro inscription obligatoire** — s'ouvre directement sur le scanner en direct et le banc photo |
| **Propriété des données & Auth cloud** | L'historique et les profils locaux restent privés. La connexion optionnelle Google ou E-mail/Mot de passe (tenant `label-ray-6znuw` + base Firestore `label-ray`) active la synchronisation cloud des profils familiaux avec confirmation de déconnexion, suppression de compte en deux étapes, sauvegarde/restauration JSON locale et Politique de confidentialité & CGU intégrées. |

---

## Fonctionnalités Gratuites vs Pro

LabelRay propose des formules flexibles Gratuit et Pro (Mensuelle, Annuelle, À vie) sans publicité. Gérez vos offres via l'écran dédié **Gestion d'abonnement et d'offre**, ou testez les deux niveaux à tout moment depuis la section repliable **Développeur / Aperçu** en bas des Paramètres.

| Capacité | Gratuit | Pro (100 % sur l'appareil) |
| :--- | :---: | :---: |
| Cadres AR CameraX en direct Rouge / Ambre / Vert (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Oui | Oui |
| Plus de 4 550 termes hors ligne E100–E1521, allergènes & INCI (703 entrées canoniques, Room FTS5) | Oui | Oui |
| Préréglages alimentaires & INCI (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + liste personnalisée | Oui | Oui |
| Mémoire locale des codes-barres, historique et banc interactif photo/exemples | Oui | Oui |
| Tuile Paramètres rapides, raccourcis statiques & cible de partage (`image/*`, `text/plain`) | Oui | Oui |
| Analyseur multichamps structuré (ingrédients, mentions de traces, allergènes & lignes nutritionnelles) | — | Oui |
| Profils familiaux multiples avec détail des déclencheurs par membre en un seul balayage | — | Oui |
| Explicateur en langage clair des numéros E et synonymes chimiques | — | Oui |
| Comparaison A/B côte à côte (alertes, mentions `May Contain` & écarts de macros) | — | Oui |
| Export par lot d'audit du garde-manger (Markdown, CSV, PDF imprimable via Share Sheet) | — | Oui |

---

## Architecture Dual-Flavor (`foss` vs `play`)

LabelRay isole proprement les dépendances de distribution en deux product flavors Gradle sur la dimension `distribution` dans [`app/build.gradle.kts`](../../app/build.gradle.kts) :

- **`foss` (`app/src/foss/`)** : Build 100 % open source pour **F-Droid**, **IzzyOnDroid** et **GitHub Releases**. Utilise **Tesseract4Android** Apache-2.0 (`4.9.0`, JitPack restreint strictement à `cz.adaptech.tesseract4android` dans `settings.gradle.kts`) avec les données anglaises `tesseract-ocr/tessdata_fast` embarquées (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4 113 088` octets) + **ZXing Core** (`3.5.3`, Apache-2.0) et `FossLocalAccountRepository` sans Google Play Services, sans traceur, `android:allowBackup="false"` et `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)** : Build Google Play reposant sur **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** et la synchronisation optionnelle de profils via **Android Credential Manager + Firebase Auth / Firestore** (résolvant `default_web_client_id` depuis `src/play/google-services.json` ou `GOOGLE_WEB_CLIENT_ID`, avec repli automatique sur Local Google Sign-In Preview lorsqu'il n'est pas configuré ou en test) strictement isolé sous `app/src/play/`.

---

## Compiler Depuis les Sources et Licence

Sous licence **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Les polices embarquées (`Plus Jakarta Sans`, `JetBrains Mono`) sont sous licence SIL OFL 1.1. Nécessite **JDK 17** et **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Pour compiler l'APK open source reproductible de publication :

```bash
./gradlew assembleFossRelease
```

---

## Avertissement Informatif Non Médical

> **Important :** LabelRay est une aide informative et organisationnelle pour les courses et les cosmétiques — ce n'est **pas** un dispositif médical, un test clinique d'allergie ni une autorité de certification religieuse. La précision de l'OCR sur l'appareil peut être affectée par les reflets, un emballage courbe, une impression abîmée ou l'éclairage, et les fabricants peuvent modifier leurs formules sans préavis. **Vérifiez toujours l'emballage physique du produit avant consommation ou utilisation**, en particulier en cas d'allergie grave ou d'anaphylaxie.
