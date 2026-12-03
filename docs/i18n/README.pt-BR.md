# LabelRay

> **Marcador AR com câmera ao vivo e offline para rótulos de ingredientes de alimentos e cosméticos — zero anúncios, zero rastreadores, zero cadastro obrigatório.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**ID do Pacote:** `io.appfactory.labelray` · **Versão:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## Identidade Visual e Superfícies

O LabelRay une a estética **Boticário Botânico & HUD de Mercado de Alta Legibilidade** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) à leitura em frações de segundo sob luzes fluorescentes fortes ou corredores de cosméticos pouco iluminados:

| Modo Claro — Pergaminho Botânico Quente | Modo Escuro — Floresta Ardósia Profunda | HUD AR ao Vivo e Bancada de Fotos |
| :--- | :--- | :--- |
| Tela de pergaminho cru (`#FAF8F3`) e linho de boticário (`#F3EFE4`) com tinta pinho escuro (`#111A16`) para leitura diurna nítida. | Tela floresta ardósia (`#0F1714`) e cartões musgo-ardósia (`#1A2822`) com caixas AR Esmeralda Sinal (`#34D399`) e Ocre Âmbar (`#FBBF24`). | Caixas por forma + cor (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), leituras tabulares `JetBrains Mono` (`tnum`) de números E/macros e bancada interativa quando a câmera não estiver disponível. |

## Capturas de Tela

| HUD AR ao Vivo (Claro) | Escaneamento INCI Floresta Escura | Comparação A/B na Prateleira | Família e Explicador de Números E |
| :---: | :---: | :---: | :---: |
| ![HUD ao Vivo Claro](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![INCI Floresta Escura](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![Comparação A/B](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![Explicador Familiar](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### Superpoderes Nativos do Android
- **Bloco de Configurações Rápidas (`QuickLabelCheckTileService`)**: Abra direto o escaneamento AR offline de rótulos de qualquer lugar do Android.
- **Atalhos Estáticos do App (`shortcuts.xml`)**: Acesse diretamente *Scan Food*, *Scan Cosmetic INCI* ou *Switch Profile*.
- **Destino de Compartilhamento Android (`ACTION_SEND`)**: Compartilhe fotos de produtos (`image/*`) ou listas de ingredientes coladas (`text/plain`) de qualquer app direto para o marcador AR e analisador estruturado do LabelRay.

---

## Garantia de Privacidade

| Garantia | Comportamento do LabelRay |
| :--- | :--- |
| **Acesso à Rede (`foss`)** | **Zero permissão `INTERNET`** no sabor open-source `foss` — offline por imposição |
| **Execução Offline** | OCR, decodificação de código de barras e busca FTS5 em **mais de 4.550 termos (703 entradas canônicas)** **100% no dispositivo** |
| **Anúncios e Rastreadores** | **Zero anúncios, zero SDKs de anúncio, zero análises, zero telemetria** |
| **Barreira de Conta e Login** | **Zero cadastro obrigatório** — abre diretamente no scanner ao vivo e bancada de fotos |
| **Posse de Dados e Auth na Nuvem** | Histórico e perfis locais ficam privados. Login opcional com Google ou E-mail/Senha (tenant `label-ray-6znuw` + banco Firestore `label-ray`) habilita sincronização na nuvem de perfis familiares com confirmação de Sair, Excluir Conta em duas etapas, backup/restauração JSON local e Política de Privacidade e Termos de Uso no app. |

---

## Recursos Grátis vs. Pro

O LabelRay oferece planos flexíveis Grátis e Pro (Mensal, Anual, Vitalício) sem anúncios. Gerencie os planos na tela dedicada de **Gerenciamento de Assinatura e Planos**, ou teste os dois níveis a qualquer momento na seção recolhível **Desenvolvedor / Prévia** no fim das Configurações.

| Capacidade | Grátis | Pro (100% no dispositivo) |
| :--- | :---: | :---: |
| Caixas AR CameraX ao vivo Vermelho / Âmbar / Verde (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | Sim | Sim |
| Mais de 4.550 termos offline de E100–E1521, alérgenos e INCI (703 entradas canônicas, Room FTS5) | Sim | Sim |
| Predefinições alimentares e INCI (`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + lista personalizada | Sim | Sim |
| Memória local de códigos de barras, histórico e bancada interativa de fotos/amostras | Sim | Sim |
| Bloco de Configurações Rápidas, Atalhos Estáticos e Destino de Compartilhamento (`image/*`, `text/plain`) | Sim | Sim |
| Analisador multicampo estruturado (ingredientes, contaminação cruzada, alérgenos e linhas nutricionais) | — | Sim |
| Perfis familiares múltiplos com detalhamento de alertas por pessoa em uma única varredura | — | Sim |
| Explicador em linguagem simples de números E e sinônimos químicos | — | Sim |
| Comparação A/B lado a lado (gatilhos, cláusulas `May Contain` e deltas de macros) | — | Sim |
| Exportação em lote de auditoria da despensa (Markdown, CSV, PDF imprimível via Share Sheet) | — | Sim |

---

## Arquitetura Dual-Flavor (`foss` vs `play`)

O LabelRay isola dependências de distribuição em dois product flavors do Gradle na dimensão `distribution` em [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Compilação 100% código aberto para **F-Droid**, **IzzyOnDroid** e **GitHub Releases**. Usa **Tesseract4Android** Apache-2.0 (`4.9.0`, JitPack restrito estritamente a `cz.adaptech.tesseract4android` em `settings.gradle.kts`) com dados treinados em inglês `tesseract-ocr/tessdata_fast` integrados (`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4.113.088` bytes) + **ZXing Core** (`3.5.3`, Apache-2.0) e `FossLocalAccountRepository` sem Google Play Services, sem rastreadores, `android:allowBackup="false"` e `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **`play` (`app/src/play/`)**: Compilação do Google Play usando **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** e sincronização opcional de perfis via **Android Credential Manager + Firebase Auth / Firestore** (resolvendo `default_web_client_id` a partir de `src/play/google-services.json` ou `GOOGLE_WEB_CLIENT_ID`, com fallback automático para Local Google Sign-In Preview quando não configurado ou em testes) estritamente isolado em `app/src/play/`.

---

## Compilação pelo Código-Fonte e Licença

Licenciado sob a **Apache License 2.0** ([`LICENSE`](../../LICENSE)). As fontes incluídas (`Plus Jakarta Sans`, `JetBrains Mono`) são licenciadas sob SIL OFL 1.1. Requer **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Para compilar o APK de lançamento reproduzível de código aberto:

```bash
./gradlew assembleFossRelease
```

---

## Aviso Informativo Não Médico

> **Importante:** O LabelRay é um auxílio informativo e organizacional para compras e cosméticos — **não** é um dispositivo médico, teste clínico de alergia ou autoridade de certificação religiosa. A precisão do OCR no dispositivo pode ser afetada por reflexos, embalagens curvas, impressão danificada ou iluminação, e fabricantes podem alterar formulações sem aviso prévio. **Sempre confira a embalagem física do produto antes de consumir ou usar**, especialmente em casos de alergias graves ou anafilaxia.
