# LabelRay

> **식품 및 화장품 성분표를 위한 오프라인 실시간 카메라 AR 하이라이터 — 광고 제로, 트래커 제로, 필수 가입 제로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LabelRay_(Play_Flavor)-15803D?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.labelray)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.labelray/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-2F4F44?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.labelray)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-111A16?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-2F4F44)](../../LICENSE)

**패키지 ID:** `io.appfactory.labelray` · **버전:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **기술 스택:** Kotlin, Jetpack Compose, Material 3, CameraX, Room FTS5, DataStore, Tesseract4Android / ML Kit

---

## 시각적 정체성 및 화면 구성

LabelRay는 **보태니컬 약국 & 고가독성 마트 HUD** 미학([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md))을 결합해 강한 마트 형광등 아래나 어두운 화장품 매대에서도 순식간에 성분을 읽을 수 있도록 설계되었습니다:

| 라이트 모드 — 따뜻한 보태니컬 파치먼트 | 다크 모드 — 딥 슬레이트 포레스트 | 실시간 AR & 사진 작업대 HUD |
| :--- | :--- | :--- |
| 표백하지 않은 양피지 캔버스(`#FAF8F3`)와 약국 리넨(`#F3EFE4`) 위에 짙은 소나무 잉크(`#111A16`)를 사용해 주간 가독성을 높였습니다. | 깊은 슬레이트 포레스트(`#0F1714`)와 이끼 슬레이트 카드(`#1A2822`) 위에 선명한 시그널 에메랄드(`#34D399`) 및 앰버 오커(`#FBBF24`) AR 상자를 배치했습니다. | 도형 + 색상 경계 상자(`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`), `JetBrains Mono` 고정폭 숫자(`tnum`) 기반 E-넘버/매크로 표시, 카메라 미사용 시 즉시 동작하는 대화형 작업대 제공. |

## 스크린샷

| 실시간 AR HUD (라이트) | 다크 포레스트 INCI 스캔 | 매대 A/B 비교 | 가족 & E-넘버 해설기 |
| :---: | :---: | :---: | :---: |
| ![실시간 HUD 라이트](../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_live_hud_light.png) | ![다크 포레스트 INCI](../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_dark_forest_inci.png) | ![매대 A/B 비교](../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_shelf_ab_compare.png) | ![가족 해설기](../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_family_e_number_explainer.png) |

### 네이티브 Android 슈퍼파워
- **빠른 설정 타일(`QuickLabelCheckTileService`)**: Android 어디서든 오프라인 실시간 AR 라벨 스캔을 즉시 실행합니다.
- **정적 앱 바로가기(`shortcuts.xml`)**: *Scan Food*, *Scan Cosmetic INCI*, *Switch Profile*로 바로 이동합니다.
- **Android 공유 타깃(`ACTION_SEND`)**: 다른 앱에서 제품 사진(`image/*`)이나 복사한 성분 텍스트(`text/plain`)를 LabelRay의 AR 하이라이터와 구조화 파서로 즉시 공유합니다.

---

## 개인정보 보호 보장

| 보장 항목 | LabelRay 동작 방식 |
| :--- | :--- |
| **네트워크 접근(`foss`)** | 오픈소스 `foss` 플레이버에서 **`INTERNET` 권한 제로** — 구조적으로 완전 오프라인 |
| **오프라인 실행** | OCR, 바코드 디코딩, **4,550개 이상 검색어(703개 표준 항목)** FTS5 용어집 조회를 **100% 기기 내에서 처리** |
| **광고 및 트래커** | **광고 제로, 광고 SDK 제로, 분석 제로, 원격 측정 제로** |
| **계정 및 로그인 장벽** | **필수 가입 제로** — 실행 즉시 실시간 스캐너와 사진 작업대가 열립니다 |
| **데이터 소유권 및 클라우드 인증** | 스캔 기록과 로컬 프로필은 비공개로 유지됩니다. 선택형 Google 로그인 또는 이메일/비밀번호 인증(`label-ray-6znuw` 테넌트 + `label-ray` Firestore DB)으로 클라우드 가족 프로필 동기화, 로그아웃 확인, 2단계 계정 삭제, 로컬 JSON 백업/복원, 앱 내 개인정보 처리방침 및 이용약관을 지원합니다. |

---

## 무료 vs. Pro 기능

LabelRay는 광고 없는 유연한 무료 및 Pro 요금제(월간, 연간, 평생)를 제공합니다. 전용 **구독 및 요금제 관리** 화면에서 관리하거나, 설정 하단의 접이식 **개발자 / 미리보기** 섹션에서 언제든 두 등급을 테스트할 수 있습니다.

| 기능 | 무료 | Pro (100% 기기 내 처리) |
| :--- | :---: | :---: |
| 실시간 CameraX AR 빨강 / 주황 / 초록 경계 상자 (`▲ AVOID`, `◆ CHECK`, `● SAFE`, `⚠ MAY CONTAIN`) | 지원 | 지원 |
| 4,550개 이상 오프라인 E100–E1521·알레르기·INCI 용어 검색 (703개 표준 항목, Room FTS5) | 지원 | 지원 |
| 식단 및 INCI 프리셋(`Vegan`, `Halal-Check`, `Gluten-Free`, `Nut Allergy`, `Dairy-Free`, `Soy-Free`, `Sesame-Free`, `Seed-Oil Free`, `Fragrance & Sulfate-Free INCI`) + 사용자 제외 목록 | 지원 | 지원 |
| 로컬 바코드 기억, 스캔 기록 및 대화형 사진·샘플 라벨 작업대 | 지원 | 지원 |
| 빠른 설정 타일, 정적 앱 바로가기 및 Android 공유 타깃(`image/*`, `text/plain`) | 지원 | 지원 |
| 구조화 다중 필드 파서 (원재료, 교차 오염 문구, 알레르기 표시 및 영양 줄) | — | 지원 |
| 한 번의 스캔으로 구성원별 주의 성분 내역을 확인하는 다중 가족 프로필 | — | 지원 |
| E-넘버 및 화학적 이명의 알기 쉬운 해설기 | — | 지원 |
| 나란히 비교하는 매대 A/B 비교 (주의 성분, `May Contain` 문구 및 영양 매크로 차이) | — | 지원 |
| 팬트리 점검 일괄 내보내기 (Markdown, CSV, Android 공유 시트 기반 인쇄용 PDF) | — | 지원 |

---

## 듀얼 플레이버 아키텍처 (`foss` vs `play`)

LabelRay는 [`app/build.gradle.kts`](../../app/build.gradle.kts)의 `distribution` 차원에 정의된 두 개의 Gradle 프로덕트 플레이버로 배포 의존성을 깔끔하게 분리합니다:

- **`foss` (`app/src/foss/`)**: **F-Droid**, **IzzyOnDroid**, **GitHub Releases**용 100% 오픈소스 빌드. Apache-2.0 **Tesseract4Android**(`4.9.0`, `settings.gradle.kts`에서 JitPack 범위를 `cz.adaptech.tesseract4android`로 엄격 제한)와 번들된 영어 `tesseract-ocr/tessdata_fast` 학습 데이터(`app/src/foss/assets/tessdata/eng.traineddata`, Apache-2.0, `4,113,088` 바이트) + **ZXing Core**(`3.5.3`, Apache-2.0) 및 `FossLocalAccountRepository`를 사용하며 Google Play 서비스와 트래커가 전혀 없고 `android:allowBackup="false"`, `dependenciesInfo { includeInApk = false; includeInBundle = false }`가 적용됩니다.
- **`play` (`app/src/play/`)**: 번들 **ML Kit Text Recognition v2**, **ML Kit Barcode Scanning** 및 선택형 **Android Credential Manager + Firebase Auth / Firestore** 프로필 동기화(`src/play/google-services.json` 또는 `GOOGLE_WEB_CLIENT_ID`에서 `default_web_client_id`를 해석하며 미구성 상태나 테스트 시 Local Google Sign-In Preview로 자동 폴백)를 `app/src/play/` 아래에 엄격히 격리한 Google Play 빌드입니다.

---

## 소스에서 빌드 및 라이선스

**Apache License 2.0**([`LICENSE`](../../LICENSE))으로 배포됩니다. 번들 글꼴(`Plus Jakarta Sans`, `JetBrains Mono`)은 SIL OFL 1.1 라이선스를 따릅니다. **JDK 17** 및 **Android SDK 35**(`compileSdk = 35`, `minSdk = 26`)가 필요합니다.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

재현 가능한 오픈소스 릴리스 APK 빌드:

```bash
./gradlew assembleFossRelease
```

---

## 비의료 정보 제공 고지

> **중요:** LabelRay는 식료품 및 화장품 선택을 돕는 정보·정리용 보조 도구이며 의료 기기, 임상 알레르기 검사 또는 종교 인증 기관이 **아닙니다**. 기기 내 OCR 정확도는 반사광, 곡면 포장, 인쇄 손상, 조명에 따라 영향을 받을 수 있으며 제조사가 예고 없이 배합을 변경할 수 있습니다. 특히 중증 알레르기나 아나필락시스가 있는 경우 **섭취 또는 사용 전에 반드시 실물 제품 포장을 확인하세요**.
