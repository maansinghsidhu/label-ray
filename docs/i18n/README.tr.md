# LabelRay

> **Gıda ve kozmetik içerik etiketleri için çevrimdışı canlı kamera AR vurgulayıcı — sıfır reklam, sıfır izleyici, sıfır zorunlu kayıt.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**Paket Kimliği:** `io.appfactory.labelray` · **Sürüm:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Yığın:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Görsel Kimlik ve Yüzeyler

LabelRay, **Botanik Aktar ve Yüksek Okunabilirlikli Market HUD** estetiğini ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) sert süpermarket floresanları altında veya loş kozmetik reyonlarında saniyeler içinde okunabilirlikle birleştirir:

| Açık Mod — Sıcak Botanik Parşömen | Koyu Mod — Derin Arduvaz Orman | Canlı AR ve Fotoğraf Tezgahı HUD |
| :--- | :--- | :--- |
| Gündüz net okuma için ağartılmamış parşömen tuval (`#FAF8F3`) ve aktar keteni (`#F3EFE4`) üzerinde derin çam mürekkebi (`#111A16`). | Zengin arduvaz orman tuvali (`#0F1714`) ve yosun-arduvaz kartlar (`#1A2822`) üzerinde parlak Sinyal Zümrüt (`#34D399`) ve Kehribar Toprak (`#FBBF24`) AR kutuları. | Şekil + renk çerçeveleri (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), E-kodu/makro değerleri için tablosal `JetBrains Mono` (`tnum`) okumaları ve kamera yokken anında etkileşimli tezgah. |

## Ekran Görüntüleri

| Canlı AR HUD (Açık) | Koyu Orman INCI Tarama | Rafta A/B Karşılaştırma | Aile ve E-Kodu Açıklayıcı |
| :---: | :---: | :---: | :---: |
| ![Canlı HUD Açık](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![Koyu Orman INCI](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Raf A/B Karşılaştırma](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Aile Açıklayıcı](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Yerel Android Süper Güçleri
- **Hızlı Ayarlar Karesi (`QuickLabelCheckTileService`)**: Android'in her yerinden doğrudan canlı çevrimdışı AR etiket taramasına geçin.
- **Statik Uygulama Kısayolları (`shortcuts.xml`)**: Doğrudan *Scan Food*, *Scan Cosmetic INCI* veya *Switch Profile* ekranına atlayın.
- **Android Paylaş Hedefi (`ACTION_SEND`)**: Herhangi bir uygulamadan ürün fotoğraflarını (`image/*`) veya yapıştırılmış içerik listelerini (`text/plain`) doğrudan LabelRay'in AR vurgulayıcısına ve yapılandırılmış ayrıştırıcısına gönderin.

---

## Gizlilik Garantisi

| Garanti | LabelRay Davranışı |
| :--- | :--- |
| **Ağ Erişimi (`foss`)** | Açık kaynaklı `foss` derlemesinde **sıfır `INTERNET` izni** — zorunlu olarak çevrimdışı |
| **Çevrimdışı Çalışma** | OCR, barkod çözme ve **4.550+ aranabilir terim (703 temel kayıt)** FTS5 sözlük araması **%100 cihaz içinde** |
| **Reklam ve İzleyiciler** | **Sıfır reklam, sıfır reklam SDK'sı, sıfır analitik, sıfır telemetri** |
| **Hesap ve Giriş Duvarı** | **Sıfır zorunlu kayıt** — doğrudan canlı tarayıcı ve fotoğraf tezgahına açılır |
| **Veri Sahipliği ve Bulut Yetkilendirme** | Tarama geçmişi ve yerel profiller gizli kalır. İsteğe bağlı Google ile Giriş veya E-posta/Parola kimlik doğrulaması (`label-ray-6znuw` kiracısı + `label-ray` adlı Firestore veritabanı), Çıkış onayı, iki adımlı Hesap Silme, yerel JSON yedekleme/geri yükleme ve uygulama içi Gizlilik Politikası ile Hizmet Şartları eşliğinde bulut aile profili eşitlemesi sunar. |

---

## Ücretsiz vs. Pro Özellikler

LabelRay reklamsız esnek Ücretsiz ve Pro planları (Aylık, Yıllık, Ömür Boyu) sunar. Planları özel **Abonelik ve Plan Yönetimi** ekranından yönetin veya Ayarlar'ın en altındaki gizli açılır **Geliştirici / Önizleme** bölümünü kullanarak her iki katmanı dilediğiniz zaman test edin.

| Özellik | Ücretsiz | Pro (%100 Cihaz İçi) |
| :--- | :---: | :---: |
| Canlı CameraX AR Kırmızı / Kehribar / Yeşil çerçeveler (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Evet | Evet |
| 4.550+ aranabilir çevrimdışı E100–E1521, alerjen ve INCI terimi (703 temel kayıt, Room FTS5) | Evet | Evet |
| Diyet ve INCI ön ayarları (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + özel kaçınma listesi | Evet | Evet |
| Yerel barkod belleği, tarama geçmişi ve etkileşimli fotoğraf/örnek etiket tezgahı | Evet | Evet |
| Hızlı Ayarlar Karesi, Statik Uygulama Kısayolları ve Android Paylaş Hedefi (`image/*`, `text/plain`) | Evet | Evet |
| Yapılandırılmış çoklu alan ayrıştırıcı (içindekiler, çapraz bulaşma ifadeleri, alerjenler ve besin satırları) | — | Evet |
| Tek taramada üye bazlı tetikleyici dökümü sunan çok üyeli aile profilleri | — | Evet |
| E-kodları ve kimyasal eş anlamlılar için yalın dilde açıklayıcı | — | Evet |
| Yan yana raf A/B karşılaştırması (tetikleyiciler, `May Contain` ifadeleri ve makro farkları) | — | Evet |
| Toplu kiler denetimi dışa aktarma (Markdown, CSV, Android Share Sheet ile yazdırılabilir PDF) | — | Evet |

---

## Çift Yapı Mimarisi (`foss` vs `play`)

LabelRay, [`app/build.gradle.kts`](../../app/build.gradle.kts) içindeki `distribution` boyutunda dağıtım bağımlılıklarını iki Gradle ürün çeşidine (flavor) temiz biçimde ayırır:

- **`foss` (`app/src/foss/`)**: **F-Droid**, **IzzyOnDroid** ve **GitHub Releases** için %100 açık kaynak derlemesi. Yerleşik İngilizce `tesseract-ocr/tessdata_fast` eğitim verisiyle (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4.113.088` bayt) birlikte Apache-2.0 **Tesseract4Android** (`4.9.0`, `settings.gradle.kts` içinde JitPack yalnızca `cz.adaptech.tesseract4android` ile sınırlandırılmıştır) + **ZXing Core** (`3.5.3`, Apache-2.0) ve `FossLocalAccountRepository` kullanır; Google Play Hizmetleri yoktur, izleyici yoktur, `android:allowBackup="false"` ve `dependenciesInfo { includeInApk = false; includeInBundle = false }` ayarlıdır.
- **`play` (`app/src/play/`)**: Paketlenmiş **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** ve isteğe bağlı **Android Credential Manager + Firebase Auth / Firestore** profil eşitlemesi (`src/play/google-services.json` veya `GOOGLE_WEB_CLIENT_ID` içinden `default_web_client_id` çözer ve yapılandırılmadığında ya da test sırasında otomatik olarak Local Google Sign-In Preview'a düşer) içeren ve tamamen `app/src/play/` altında izole edilen Google Play derlemesi.

---

## Kaynaktan Derleme ve Lisans

**Apache License 2.0** ([`LICENSE`](../../LICENSE)) altında lisanslanmıştır. Dahil edilen yazı tipleri (`Plus Jakarta Sans`, `JetBrains Mono`) SIL OFL 1.1 lisanslıdır. **JDK 17** ve **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`) gerektirir.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Yeniden üretilebilir açık kaynaklı sürüm APK'sını derlemek için:

```bash
./gradlew assembleFossRelease
```

---

## Tıbbi Olmayan Bilgilendirme Uyarısı

> **Önemli:** LabelRay market ve kozmetik alışverişi için bilgilendirici ve düzenleyici bir yardımcıdır — tıbbi bir cihaz, klinik alerji testi veya dini sertifikasyon kurumu **değildir**. Cihaz içi OCR doğruluğu parlama, kavisli ambalaj, hasarlı baskı veya aydınlatmadan etkilenebilir ve üreticiler bildirimde bulunmadan ürün formülünü değiştirebilir. **Tüketmeden veya kullanmadan önce mutlaka fiziksel ürün ambalajını doğrulayın**, özellikle şiddetli alerjiler veya anafilaksi söz konusuysa.
