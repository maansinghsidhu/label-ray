# LabelRay

> **مُظلِّل واقع معزز بالكاميرا الحية دون اتصال لملصقات مكونات الأغذية ومستحضرات التجميل — بلا إعلانات، بلا متتبعات، وبلا تسجيل إلزامي.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**معرّف الحزمة:** `io.appfactory.labelray` · **الإصدار:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **البنية:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## الهوية البصرية والواجهات

يجمع LabelRay بين جمالية **الصيدلية النباتية وشاشة البقالة عالية الوضوح** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) والقراءة الفورية في أجزاء من الثانية تحت إضاءة المتاجر الساطعة أو ممرات مستحضرات التجميل الخافتة:

| الوضع الفاتح — الرق النباتي الدافئ | الوضع الداكن — غابة الأردواز العميقة | شاشة الواقع المعزز الحية ومنصة الصور |
| :--- | :--- | :--- |
| خلفية رق غير مبيّض (`#FAF8F3`) وكتان صيدلاني (`#F3EFE4`) مع حبر الصنوبر الداكن (`#111A16`) لقراءة نهارية واضحة. | خلفية غابة الأردواز (`#0F1714`) وبطاقات طحلب الأردواز (`#1A2822`) مع إطارات AR بالزمردي المضيء (`#34D399`) والكهرماني (`#FBBF24`). | إطارات الشكل + اللون (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`)، وقراءات أرقام جدولية `JetBrains Mono` (`tnum`) لأرقام E والمغذيات، ومنصة تفاعلية فورية عند تعذر استخدام الكاميرا. |

## لقطات الشاشة

| شاشة AR الحية (فاتح) | مسح INCI الغابة الداكنة | مقارنة A/B على الرف | العائلة وشارح أرقام E |
| :---: | :---: | :---: | :---: |
| ![شاشة حية فاتحة](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![INCI الغابة الداكنة](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![مقارنة A/B](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![شارح العائلة](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### قدرات أندرويد الأصلية
- **مربع الإعدادات السريعة (`QuickLabelCheckTileService`)**: ابدأ المسح الحي للملصقات بالواقع المعزز دون اتصال من أي مكان في أندرويد.
- **اختصارات التطبيق الثابتة (`shortcuts.xml`)**: انتقل مباشرة إلى *Scan Food* أو *Scan Cosmetic INCI* أو *Switch Profile*.
- **هدف المشاركة في أندرويد (`ACTION_SEND`)**: شارك صور المنتجات (`image/*`) أو قوائم المكونات المنسوخة (`text/plain`) من أي تطبيق مباشرة إلى مُظلِّل الواقع المعزز والمحلل المنظم في LabelRay.

---

## ضمان الخصوصية

| الضمان | سلوك LabelRay |
| :--- | :--- |
| **الوصول للشبكة (`foss`)** | **صفر أذونات `INTERNET`** في نسخة `foss` مفتوحة المصدر — دون اتصال بحكم البنية |
| **التنفيذ دون اتصال** | يعمل OCR وفك رموز الباركود والبحث في فهرس FTS5 لـ **أكثر من 4,550 مصطلحًا (703 مدخلات قياسية)** **100% على الجهاز** |
| **الإعلانات والمتتبعات** | **بلا إعلانات، بلا حزم إعلانية، بلا تحليلات، وبلا تتبع** |
| **جدار الحساب وتسجيل الدخول** | **بلا تسجيل إلزامي** — يفتح التطبيق مباشرة على الماسح الحي ومنصة الصور |
| **ملكية البيانات والمصادقة السحابية** | يبقى سجل المسح والملفات المحلية خاصًا. يتيح تسجيل الدخول الاختياري عبر Google أو البريد/كلمة المرور (مستأجر `label-ray-6znuw` + قاعدة Firestore المسماة `label-ray`) مزامنة ملفات العائلة سحابيًا مع تأكيد تسجيل الخروج، وحذف الحساب على خطوتين، والنسخ الاحتياطي/الاستعادة بصيغة JSON محليًا، وسياسة الخصوصية وشروط الاستخدام داخل التطبيق. |

---

## المزايا المجانية مقابل Pro

يوفر LabelRay خططًا مرنة للمجاني وPro (شهري، سنوي، مدى الحياة) دون أي إعلانات. أدر الخطط عبر شاشة **إدارة الاشتراك والخطط** المخصصة، أو اختبر المستويين في أي وقت عبر قسم **المطور / المعاينة** القابل للطي أسفل الإعدادات.

| الإمكانية | المجاني | Pro (100% على الجهاز) |
| :--- | :---: | :---: |
| إطارات AR حية عبر CameraX بالأحمر / الكهرماني / الأخضر (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | نعم | نعم |
| أكثر من 4,550 مصطلحًا دون اتصال لأرقام E100–E1521 ومسببات الحساسية وINCI (703 مدخلات قياسية، Room FTS5) | نعم | نعم |
| فلاتر غذائية وINCI جاهزة (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + قائمة تجنب مخصصة | نعم | نعم |
| ذاكرة باركود محلية، سجل مسح، ومنصة تفاعلية للصور والملصقات التجريبية | نعم | نعم |
| مربع الإعدادات السريعة، الاختصارات الثابتة، وهدف المشاركة في أندرويد (`image/*`, `text/plain`) | نعم | نعم |
| محلل متعدد الحقول منظم (المكونات، عبارات التلوث المتقاطع، مسببات الحساسية، وسطور التغذية) | — | نعم |
| ملفات عائلية متعددة الأفراد مع تفصيل التنبيهات لكل فرد في مسحة واحدة | — | نعم |
| شارح أرقام E والمرادفات الكيميائية بلغة مبسطة | — | نعم |
| مقارنة A/B جنبًا إلى جنب على الرف (التنبيهات، عبارات `May Contain` وفروق المغذيات) | — | نعم |
| تصدير دفعي لتدقيق المؤن (Markdown، CSV، PDF قابل للطباعة عبر Android Share Sheet) | — | نعم |

---

## بنية النسختين (`foss` مقابل `play`)

يعزل LabelRay اعتماديات التوزيع بوضوح عبر نكهتي بناء Gradle في بُعد `distribution` داخل [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: بناء مفتوح المصدر بنسبة 100% لـ **F-Droid** و**IzzyOnDroid** و**GitHub Releases**. يستخدم **Tesseract4Android** برخصة Apache-2.0 (`4.9.0`، مع تقييد JitPack صارمًا على `cz.adaptech.tesseract4android` في `settings.gradle.kts`) مع بيانات تدريب الإنجليزية المدمجة `tesseract-ocr/tessdata_fast` (`app/src/foss/assets/tessdata/eng.traineddata`، Apache-2.0، `4,113,088` بايت) + **ZXing Core** (`3.5.3`، Apache-2.0) و`FossLocalAccountRepository` دون خدمات Google Play أو متتبعات، مع `android:allowBackup="false"` و`dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: بناء Google Play يعتمد على **ML Kit Text Recognition v2** و**ML Kit Barcode Scanning** والمزامنة الاختيارية للملفات عبر **Android Credential Manager + Firebase Auth / Firestore** (حيث يستخرج `default_web_client_id` من `src/play/google-services.json` أو `GOOGLE_WEB_CLIENT_ID`، ويعود تلقائيًا إلى Local Google Sign-In Preview عند عدم التهيئة أو أثناء الاختبار) ومعزول تمامًا تحت `app/src/play/`.

---

## البناء من المصدر والترخيص

مرخص بموجب **Apache License 2.0** ([`LICENSE`](../../LICENSE)). الخطوط المدمجة (`Plus Jakarta Sans`، `JetBrains Mono`) مرخصة بموجب SIL OFL 1.1. يتطلب **JDK 17** و**Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

لبناء ملف APK مفتوح المصدر القابل لإعادة الإنتاج:

```bash
./gradlew assembleFossRelease
```

---

## إخلاء مسؤولية معلوماتي غير طبي

> **تنبيه مهم:** LabelRay أداة مساعدة معلوماتية وتنظيمية للتسوق ومستحضرات التجميل — وهو **ليس** جهازًا طبيًا ولا اختبار حساسية سريريًا ولا جهة اعتماد ديني. قد تتأثر دقة OCR على الجهاز بالوهج أو انحناء العبوة أو تلف الطباعة أو الإضاءة، وقد يغيّر المصنّعون تركيبات المنتجات دون إشعار مسبق. **تحقق دائمًا من عبوة المنتج الفعلية قبل الاستهلاك أو الاستخدام**، خصوصًا في حالات الحساسية الشديدة أو الصدمة التحسسية.
