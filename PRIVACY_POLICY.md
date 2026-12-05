# LabelRay — Privacy Policy

**Last Updated:** 2026-12-02 · **Package IDs:** `com.labelray` (Google Play) · `io.appfactory.labelray` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Scanning First
Camera OCR, barcode decoding, ingredient matching, and the 4,550+ searchable term catalog run **100% on your device**. Camera frames and scanned ingredient photos never leave your phone.

## 2. Zero Ads & Zero Trackers
LabelRay contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Saved scans, dietary family profiles, and JSON backups stay exclusively in local device storage.

## 4. Optional Cloud Sync & Firebase Scope (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google (Credential Manager) or Email/Password in the Google Play build, authentication uses the isolated `label-ray-i9q1d` Firebase Auth tenant and only your dietary family profiles (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) sync to your isolated `label-ray` named Cloud Firestore database. The `play` flavor uses Firebase Authentication and Cloud Firestore only — it does **not** bundle Firebase Crashlytics, Firebase Analytics, or Firebase Remote Config. You can log out with one tap or permanently delete your cloud account and synced profile data anytime from **Settings** (with two-step re-authentication) or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#label-ray). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#label-ray).

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export your local profiles and scan history as JSON directly from **Settings**.
- Clear cached scan history with one tap.
- Permanently delete your local or cloud account directly inside the app.

## 6. Non-Medical Disclaimer
LabelRay is an informational and organizational grocery/cosmetic aid — **not** a medical device, clinical allergy test, or religious certification authority. Always verify the physical product packaging before consumption or use, especially for severe allergies.
