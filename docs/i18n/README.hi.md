# LabelRay

> **भोजन और कॉस्मेटिक सामग्री लेबल के लिए ऑफ़लाइन लाइव-कैमरा AR हाइलाइटर — शून्य विज्ञापन, शून्य ट्रैकर, शून्य अनिवार्य साइन-अप।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**पैकेज ID:** `io.appfactory.labelray` · **संस्करण:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **स्टैक:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## विज़ुअल पहचान और सतहें

LabelRay **बॉटैनिकल एपोथेकरी और हाई-लेजिबिलिटी ग्रॉसरी HUD** सौंदर्यशास्त्र ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) को सुपरमार्केट की तेज़ फ्लोरोसेंट रोशनी या कम रोशनी वाले कॉस्मेटिक गलियारों में तुरंत पठनीयता के साथ जोड़ता है:

| लाइट मोड — वार्म बॉटैनिकल पार्चमेंट | डार्क मोड — डीप स्लेट-फ़ॉरेस्ट | लाइव AR और फ़ोटो बेंच HUD |
| :--- | :--- | :--- |
| दिन के समय स्पष्ट पठनीयता के लिए अनब्लीच्ड पार्चमेंट कैनवास (`#FAF8F3`) और एपोथेकरी लिनन (`#F3EFE4`) के साथ गहरी पाइन स्याही (`#111A16`)। | गहरा स्लेट-फ़ॉरेस्ट कैनवास (`#0F1714`) और मॉस-स्लेट कार्ड (`#1A2822`) चमकदार सिग्नल एमराल्ड (`#34D399`) और एम्बर ओकर (`#FBBF24`) AR बॉक्स के साथ। | आकृति + रंग बाउंडिंग बॉक्स (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), E-नंबर/मैक्रो के लिए `JetBrains Mono` (`tnum`) रीडआउट, और कैमरा उपलब्ध न होने पर तुरंत इंटरैक्टिव बेंच। |

## स्क्रीनशॉट

| लाइव AR HUD (लाइट) | डार्क फ़ॉरेस्ट INCI स्कैन | शेल्फ़ A/B तुलना | परिवार और E-नंबर व्याख्याकार |
| :---: | :---: | :---: | :---: |
| ![लाइव HUD लाइट](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![डार्क फ़ॉरेस्ट INCI](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![शेल्फ़ A/B तुलना](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![परिवार व्याख्याकार](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### नेटिव Android सुपरपावर
- **क्विक सेटिंग्स टाइल (`QuickLabelCheckTileService`)**: Android में कहीं से भी सीधे लाइव ऑफ़लाइन AR लेबल स्कैनिंग शुरू करें।
- **स्टैटिक ऐप शॉर्टकट (`shortcuts.xml`)**: सीधे *Scan Food*, *Scan Cosmetic INCI* या *Switch Profile* पर जाएँ।
- **Android शेयर टारगेट (`ACTION_SEND`)**: किसी भी ऐप से उत्पाद फ़ोटो (`image/*`) या पेस्ट की गई सामग्री सूची (`text/plain`) को सीधे LabelRay के AR हाइलाइटर और संरचित पार्सर में साझा करें।

---

## गोपनीयता गारंटी

| गारंटी | LabelRay व्यवहार |
| :--- | :--- |
| **नेटवर्क एक्सेस (`foss`)** | ओपन-सोर्स `foss` फ़्लेवर में **शून्य `INTERNET` अनुमति** — तकनीकी रूप से पूर्ण ऑफ़लाइन |
| **ऑफ़लाइन निष्पादन** | OCR, बारकोड डिकोडिंग और **4,550+ खोजे जाने योग्य शब्द (703 मानक प्रविष्टियाँ)** FTS5 शब्दकोश खोज **100% डिवाइस पर** |
| **विज्ञापन और ट्रैकर** | **शून्य विज्ञापन, शून्य विज्ञापन SDK, शून्य एनालिटिक्स, शून्य टेलीमेट्री** |
| **खाता और लॉगिन दीवार** | **शून्य अनिवार्य साइन-अप** — सीधे लाइव स्कैनर और फ़ोटो बेंच में खुलता है |
| **डेटा स्वामित्व और क्लाउड ऑथ** | स्कैन इतिहास और स्थानीय प्रोफ़ाइल निजी रहते हैं। वैकल्पिक Google साइन-इन या ईमेल/पासवर्ड प्रमाणीकरण (`label-ray-6znuw` टेनेंट + `label-ray` नामित Firestore डेटाबेस) लॉग आउट पुष्टि, दो-चरणीय खाता हटाने, स्थानीय JSON बैकअप/रीस्टोर और इन-ऐप गोपनीयता नीति एवं सेवा की शर्तों के साथ क्लाउड पारिवारिक प्रोफ़ाइल सिंक सक्षम करता है। |

---

## मुफ़्त बनाम Pro सुविधाएँ

LabelRay बिना किसी विज्ञापन के लचीले मुफ़्त और Pro प्लान (मासिक, वार्षिक, आजीवन) प्रदान करता है। समर्पित **सदस्यता और प्लान प्रबंधन** स्क्रीन से प्लान प्रबंधित करें, या सेटिंग्स के नीचे संक्षिप्त **डेवलपर / प्रीव्यू** अनुभाग का उपयोग करके कभी भी दोनों स्तरों का परीक्षण करें।

| क्षमता | मुफ़्त | Pro (100% डिवाइस पर) |
| :--- | :---: | :---: |
| लाइव CameraX AR लाल / एम्बर / हरा बाउंडिंग बॉक्स (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | हाँ | हाँ |
| 4,550+ खोजे जाने योग्य ऑफ़लाइन E100–E1521, एलर्जन और INCI शब्द (703 मानक प्रविष्टियाँ, Room FTS5) | हाँ | हाँ |
| आहार और INCI प्रीसेट (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + कस्टम अवॉइड सूची | हाँ | हाँ |
| स्थानीय बारकोड मेमोरी, स्कैन इतिहास और इंटरैक्टिव फ़ोटो/सैंपल लेबल बेंच | हाँ | हाँ |
| क्विक सेटिंग्स टाइल, स्टैटिक ऐप शॉर्टकट और Android शेयर टारगेट (`image/*`, `text/plain`) | हाँ | हाँ |
| संरचित मल्टी-फ़ील्ड पार्सर (सामग्री, क्रॉस-कॉन्टैक्ट वाक्य, एलर्जन और पोषण पंक्तियाँ) | — | हाँ |
| एक ही स्कैन में प्रति-सदस्य ट्रिगर विवरण के साथ मल्टी-मेंबर पारिवारिक प्रोफ़ाइल | — | हाँ |
| E-नंबर और रासायनिक पर्यायों की सरल भाषा में व्याख्या | — | हाँ |
| आमने-सामने शेल्फ़ A/B तुलना (ट्रिगर, `May Contain` वाक्य और मैक्रो अंतर) | — | हाँ |
| बैच पैंट्री ऑडिट एक्सपोर्ट (Markdown, CSV, Android शेयर शीट द्वारा प्रिंट योग्य PDF) | — | हाँ |

---

## डुअल-फ़्लेवर आर्किटेक्चर (`foss` vs `play`)

LabelRay [`app/build.gradle.kts`](../../app/build.gradle.kts) में `distribution` डाइमेंशन पर दो Gradle प्रोडक्ट फ़्लेवर में वितरण निर्भरताओं को साफ़ अलग रखता है:

- **`foss` (`app/src/foss/`)**: **F-Droid**, **IzzyOnDroid** और **GitHub Releases** के लिए 100% ओपन-सोर्स बिल्ड। इसमें Apache-2.0 **Tesseract4Android** (`4.9.0`, `settings.gradle.kts` में JitPack को केवल `cz.adaptech.tesseract4android` तक सीमित) और बंडल किया गया अंग्रेज़ी `tesseract-ocr/tessdata_fast` डेटा (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4,113,088` बाइट्स) + **ZXing Core** (`3.5.3`, Apache-2.0) तथा `FossLocalAccountRepository` उपयोग होता है; इसमें कोई Google Play सेवाएँ नहीं, कोई ट्रैकर नहीं, `android:allowBackup="false"` और `dependenciesInfo { includeInApk = false; includeInBundle = false }` शामिल है।
- **`play` (`app/src/play/`)**: Google Play बिल्ड जो बंडल **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** और वैकल्पिक **Android Credential Manager + Firebase Auth / Firestore** प्रोफ़ाइल सिंक (`src/play/google-services.json` या `GOOGLE_WEB_CLIENT_ID` से `default_web_client_id` प्राप्त करते हुए और अनकॉन्फ़िगर या टेस्ट स्थिति में स्वतः Local Google Sign-In Preview पर फ़ॉलबैक करते हुए) का उपयोग करता है और पूरी तरह `app/src/play/` के अंतर्गत अलग रखा गया है।

---

## सोर्स से बिल्ड करें और लाइसेंस

**Apache License 2.0** ([`LICENSE`](../../LICENSE)) के अंतर्गत लाइसेंस प्राप्त। बंडल किए गए फ़ॉन्ट (`Plus Jakarta Sans`, `JetBrains Mono`) SIL OFL 1.1 के तहत लाइसेंस प्राप्त हैं। **JDK 17** और **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`) आवश्यक हैं।

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

पुनरुत्पादनीय ओपन-सोर्स रिलीज़ APK बनाने के लिए:

```bash
./gradlew assembleFossRelease
```

---

## गैर-चिकित्सीय सूचनात्मक अस्वीकरण

> **महत्वपूर्ण:** LabelRay किराने और कॉस्मेटिक्स के लिए एक सूचनात्मक और संगठनात्मक सहायक है — यह **कोई** चिकित्सा उपकरण, क्लिनिकल एलर्जी परीक्षण या धार्मिक प्रमाणन प्राधिकरण नहीं है। डिवाइस पर OCR सटीकता चमक, मुड़ी पैकेजिंग, क्षतिग्रस्त प्रिंट या प्रकाश से प्रभावित हो सकती है, और निर्माता बिना सूचना दिए उत्पाद फ़ॉर्मूलेशन बदल सकते हैं। **उपभोग या उपयोग से पहले हमेशा भौतिक उत्पाद पैकेजिंग की जाँच करें**, विशेष रूप से गंभीर एलर्जी या एनाफिलेक्सिस के लिए।
