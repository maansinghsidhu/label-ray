# LabelRay

> **Resaltador AR con cámara en vivo y sin conexión para etiquetas de ingredientes alimentarios y cosméticos — cero anuncios, cero rastreadores, cero registro obligatorio.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**ID de paquete:** `io.appfactory.labelray` · **Versión:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Identidad Visual y Superficies

LabelRay combina una estética de **Boticario Botánico y HUD de Supermercado de Alta Legibilidad** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) con lectura instantánea bajo fluorescentes intensos o pasillos cosméticos con poca luz:

| Modo Claro — Pergamino Botánico Cálido | Modo Oscuro — Bosque Pizarra Profundo | HUD AR en Vivo y Banco de Fotos |
| :--- | :--- | :--- |
| Lienzo pergamino sin blanquear (`#FAF8F3`) y lino de botica (`#F3EFE4`) con tinta pino profundo (`#111A16`) para una lectura diurna nítida. | Lienzo bosque pizarra (`#0F1714`) y tarjetas musgo-pizarra (`#1A2822`) con cuadros AR Esmeralda Señal (`#34D399`) y Ocre Ámbar (`#FBBF24`). | Cuadros por forma + color (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), cifras tabulares `JetBrains Mono` (`tnum`) para números E/macros y banco interactivo cuando no hay cámara. |

## Capturas de Pantalla

| HUD AR en Vivo (Claro) | Escaneo INCI Bosque Oscuro | Comparación A/B en Estantería | Familia y Explicador de Números E |
| :---: | :---: | :---: | :---: |
| ![HUD en Vivo Claro](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![INCI Bosque Oscuro](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Comparación A/B](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Explicador Familiar](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Superpoderes Nativos de Android
- **Mosaico de Ajustes Rápidos (`QuickLabelCheckTileService`)**: Abre directamente el escaneo AR de etiquetas sin conexión desde cualquier pantalla de Android.
- **Accesos Directos Estáticos (`shortcuts.xml`)**: Salta directo a *Scan Food*, *Scan Cosmetic INCI* o *Switch Profile*.
- **Destino de Compartir de Android (`ACTION_SEND`)**: Comparte fotos de productos (`image/*`) o listas de ingredientes pegadas (`text/plain`) desde cualquier app directo al resaltador AR y analizador estructurado de LabelRay.

---

## Garantía de Privacidad

| Garantía | Comportamiento de LabelRay |
| :--- | :--- |
| **Acceso a Red (`foss`)** | **Cero permiso `INTERNET`** en la variante de código abierto `foss` — sin conexión por diseño |
| **Ejecución Sin Conexión** | OCR, decodificación de códigos de barras y búsqueda FTS5 de **más de 4.550 términos (703 entradas canónicas)** **100 % en el dispositivo** |
| **Anuncios y Rastreadores** | **Cero anuncios, cero SDK publicitarios, cero analíticas, cero telemetría** |
| **Muro de Cuenta e Inicio de Sesión** | **Cero registro obligatorio** — abre directamente en el escáner en vivo y banco de fotos |
| **Propiedad de Datos y Auth en la Nube** | El historial y los perfiles locales siguen siendo privados. El inicio de sesión opcional con Google o Correo/Contraseña (tenant `label-ray-6znuw` + base de datos Firestore `label-ray`) permite sincronizar perfiles familiares en la nube con confirmación de cierre de sesión, eliminación de cuenta en dos pasos, respaldo/restauración JSON local y Política de Privacidad y Términos de Servicio integrados. |

---

## Funciones Gratis vs. Pro

LabelRay ofrece planes flexibles Gratis y Pro (Mensual, Anual, Vitalicio) sin anuncios. Gestiona los planes en la pantalla dedicada de **Gestión de Suscripción y Planes**, o prueba ambos niveles en cualquier momento desde la sección desplegable **Desarrollador / Vista Previa** al final de Ajustes.

| Capacidad | Gratis | Pro (100 % en el dispositivo) |
| :--- | :---: | :---: |
| Cuadros AR CameraX en vivo Rojo / Ámbar / Verde (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Sí | Sí |
| Más de 4.550 términos offline de E100–E1521, alérgenos e INCI (703 entradas canónicas, Room FTS5) | Sí | Sí |
| Preajustes dietéticos e INCI (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + lista personalizada | Sí | Sí |
| Memoria local de códigos de barras, historial y banco interactivo de fotos/muestras | Sí | Sí |
| Mosaico de Ajustes Rápidos, Accesos Directos Estáticos y Destino de Compartir (`image/*`, `text/plain`) | Sí | Sí |
| Analizador multicampo estructurado (ingredientes, trazas, alérgenos y valores nutricionales) | — | Sí |
| Perfiles familiares múltiples con desglose de alertas por miembro en un solo barrido | — | Sí |
| Explicador en lenguaje claro de números E y sinónimos químicos | — | Sí |
| Comparación A/B lado a lado (alertas, cláusulas `May Contain` y deltas nutricionales) | — | Sí |
| Exportación por lotes de auditoría de despensa (Markdown, CSV, PDF imprimible vía Share Sheet) | — | Sí |

---

## Arquitectura Dual-Flavor (`foss` vs `play`)

LabelRay aísla limpiamente las dependencias de distribución en dos product flavors de Gradle en la dimensión `distribution` dentro de [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Compilación 100 % código abierto para **F-Droid**, **IzzyOnDroid** y **GitHub Releases**. Usa **Tesseract4Android** Apache-2.0 (`4.9.0`, JitPack limitado estrictamente a `cz.adaptech.tesseract4android` en `settings.gradle.kts`) con datos entrenados en inglés `tesseract-ocr/tessdata_fast` integrados (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4.113.088` bytes) + **ZXing Core** (`3.5.3`, Apache-2.0) y `FossLocalAccountRepository` sin Google Play Services, sin rastreadores, `android:allowBackup="false"` y `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: Compilación de Google Play con **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** y sincronización opcional de perfiles mediante **Android Credential Manager + Firebase Auth / Firestore** (resolviendo `default_web_client_id` desde `src/play/google-services.json` o `GOOGLE_WEB_CLIENT_ID`, con respaldo automático a Local Google Sign-In Preview cuando no está configurado o en pruebas) estrictamente aislado bajo `app/src/play/`.

---

## Compilar Desde el Código Fuente y Licencia

Licenciado bajo **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Las tipografías incluidas (`Plus Jakarta Sans`, `JetBrains Mono`) tienen licencia SIL OFL 1.1. Requiere **JDK 17** y **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Para compilar el APK de lanzamiento reproducible de código abierto:

```bash
./gradlew assembleFossRelease
```

---

## Aviso Informativo No Médico

> **Importante:** LabelRay es una ayuda informativa y organizativa para compras y cosmética — **no** es un dispositivo médico, prueba clínica de alergias ni autoridad de certificación religiosa. La precisión del OCR en el dispositivo puede verse afectada por reflejos, envases curvos, impresión dañada o iluminación, y los fabricantes pueden modificar fórmulas sin previo aviso. **Verifica siempre el envase físico del producto antes de consumirlo o usarlo**, especialmente en caso de alergias graves o anafilaxia.
