# LabelRay

> **Penyorot AR kamera langsung secara offline untuk label komposisi makanan & kosmetik — bebas iklan, bebas pelacak, tanpa wajib daftar.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**ID Paket:** `io.appfactory.labelray` · **Versi:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Identitas Visual & Permukaan UI

LabelRay memadukan estetika **Apotek Botani & HUD Belanja Keterbacaan Tinggi** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) agar terbaca dalam hitungan detik di bawah lampu neon supermarket yang terang maupun lorong kosmetik yang redup:

| Mode Terang — Perkamen Botani Hangat | Mode Gelap — Hutan Batu Tulis Pekat | HUD AR Langsung & Meja Foto |
| :--- | :--- | :--- |
| Kanvas perkamen alami (`#FAF8F3`) dan linen apotek (`#F3EFE4`) dengan tinta pinus pekat (`#111A16`) untuk pembacaan siang hari yang tajam. | Kanvas hutan batu tulis (`#0F1714`) dan kartu lumut-batu (`#1A2822`) dengan kotak AR Hijau Zamrud Sinyal (`#34D399`) dan Kuning Amber (`#FBBF24`). | Kotak bentuk + warna (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), angka tabular `JetBrains Mono` (`tnum`) untuk kode E/makro, dan meja uji interaktif saat kamera tidak tersedia. |

## Tangkapan Layar

| HUD AR Langsung (Terang) | Pindai INCI Hutan Gelap | Perbandingan Rak A/B | Keluarga & Penjelas Kode E |
| :---: | :---: | :---: | :---: |
| ![HUD Langsung Terang](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![INCI Hutan Gelap](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Perbandingan Rak A/B](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Penjelas Keluarga](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Kemampuan Asli Android
- **Ubin Setelan Cepat (`QuickLabelCheckTileService`)**: Buka langsung pemindaian label AR offline dari layar mana pun di Android.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Lompat langsung ke *Scan Food*, *Scan Cosmetic INCI*, atau *Switch Profile*.
- **Target Berbagi Android (`ACTION_SEND`)**: Bagikan foto produk (`image/*`) atau daftar komposisi tempelan (`text/plain`) dari aplikasi apa pun langsung ke penyorot AR dan pengurai terstruktur LabelRay.

---

## Jaminan Privasi

| Jaminan | Perilaku LabelRay |
| :--- | :--- |
| **Akses Jaringan (`foss`)** | **Nol izin `INTERNET`** pada varian open-source `foss` — offline secara paksa |
| **Eksekusi Offline** | OCR, dekode barcode, dan pencarian glosarium FTS5 untuk **4.550+ istilah (703 entri kanonik)** berjalan **100% di perangkat** |
| **Iklan & Pelacak** | **Nol iklan, nol SDK iklan, nol analitik, nol telemetri** |
| **Batasan Akun & Login** | **Nol wajib daftar** — langsung terbuka ke pemindai langsung dan meja foto |
| **Kepemilikan Data & Auth Cloud** | Riwayat pindai dan profil lokal tetap privat. Masuk opsional dengan Google atau Email/Kata Sandi (tenant `label-ray-6znuw` + database Firestore bernama `label-ray`) mengaktifkan sinkronisasi profil keluarga di cloud lengkap dengan konfirmasi Keluar, Hapus Akun dua langkah, cadangan/pemulihan JSON lokal, serta Kebijakan Privasi & Ketentuan Layanan di dalam aplikasi. |

---

## Fitur Gratis vs. Pro

LabelRay menyediakan paket Gratis dan Pro yang fleksibel (Bulanan, Tahunan, Seumur Hidup) tanpa iklan. Kelola paket lewat layar **Manajemen Langganan & Paket**, atau uji kedua tingkat kapan saja melalui bagian lipat **Pengembang / Pratinjau** di bagian paling bawah Pengaturan.

| Kemampuan | Gratis | Pro (100% di Perangkat) |
| :--- | :---: | :---: |
| Kotak AR CameraX langsung Merah / Kuning / Hijau (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Ya | Ya |
| 4.550+ istilah offline E100–E1521, alergen & INCI yang dapat dicari (703 entri kanonik, Room FTS5) | Ya | Ya |
| Preset diet & INCI (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + daftar hindari kustom | Ya | Ya |
| Memori barcode lokal, riwayat pindai & meja uji foto/contoh label interaktif | Ya | Ya |
| Ubin Setelan Cepat, Pintasan Aplikasi Statis & Android Share Target (`image/*`, `text/plain`) | Ya | Ya |
| Pengurai multi-bidang terstruktur (komposisi, klausul kontaminasi silang, alergen & baris nutrisi) | — | Ya |
| Profil keluarga multi-anggota dengan rincian pemicu per anggota dalam satu sapuan | — | Ya |
| Penjelas kode E dan sinonim kimia dalam bahasa yang mudah dipahami | — | Ya |
| Perbandingan rak A/B berdampingan (pemicu, klausul `May Contain` & selisih makro) | — | Ya |
| Ekspor batch audit dapur (Markdown, CSV, PDF siap cetak melalui Android Share Sheet) | — | Ya |

---

## Arsitektur Dual-Flavor (`foss` vs `play`)

LabelRay memisahkan dependensi distribusi secara bersih di dua Gradle product flavor pada dimensi `distribution` dalam [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Build 100% open-source untuk **F-Droid**, **IzzyOnDroid**, dan **GitHub Releases**. Menggunakan **Tesseract4Android** Apache-2.0 (`4.9.0`, JitPack dibatasi ketat hanya untuk `cz.adaptech.tesseract4android` di `settings.gradle.kts`) dengan data latih Inggris `tesseract-ocr/tessdata_fast` bawaan (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4.113.088` byte) + **ZXing Core** (`3.5.3`, Apache-2.0) serta `FossLocalAccountRepository` tanpa Google Play Services, tanpa pelacak, `android:allowBackup="false"`, dan `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: Build Google Play yang memakai **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning**, dan sinkronisasi profil opsional **Android Credential Manager + Firebase Auth / Firestore** (mengambil `default_web_client_id` dari `src/play/google-services.json` atau `GOOGLE_WEB_CLIENT_ID`, dengan fallback otomatis ke Local Google Sign-In Preview saat belum dikonfigurasi atau saat pengujian) yang terisolasi ketat di bawah `app/src/play/`.

---

## Bangun dari Sumber & Lisensi

Dilisensikan di bawah **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Font bawaan (`Plus Jakarta Sans`, `JetBrains Mono`) dilisensikan di bawah SIL OFL 1.1. Memerlukan **JDK 17** dan **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Untuk membangun APK rilis open-source yang dapat direproduksi:

```bash
./gradlew assembleFossRelease
```

---

## Penafian Informasi Non-Medis

> **Penting:** LabelRay adalah alat bantu informasi dan pengorganisasian belanja/kosmetik — **bukan** perangkat medis, tes alergi klinis, atau otoritas sertifikasi keagamaan. Akurasi OCR di perangkat dapat dipengaruhi pantulan, kemasan melengkung, cetakan rusak, atau pencahayaan, dan produsen dapat mengubah formula tanpa pemberitahuan. **Selalu periksa kemasan fisik produk sebelum dikonsumsi atau digunakan**, terutama untuk alergi berat atau anafilaksis.
