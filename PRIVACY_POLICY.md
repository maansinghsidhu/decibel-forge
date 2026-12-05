# DecibelForge — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.decibelforge` (Google Play) · `io.appfactory.decibelforge` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Zero Raw Audio Recording or Storage
Microphone audio buffers are processed strictly in memory for real-time SPL, 1/3-octave FFT spectrum, and RT60 decay measurements. Raw audio is **never recorded, saved to disk, or transmitted**.

## 2. Zero Ads & Zero Trackers
DecibelForge contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Logged scalar sessions (`LAeq`, `LMax`, `LMin`, `L90`, exceedance timestamps, and dominant frequency bands), calibration offsets, and JSON/CSV/PDF exports stay exclusively on your device.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, only scalar session summaries and instrument preferences are backed up to your isolated DecibelForge cloud workspace (`decibel-forge` Firestore database). You can log out with one tap or permanently delete your cloud account and synced backups anytime from **Setup** or via the [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge).

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export your sessions and preferences as JSON or signed CSV/JSON/PDF reports directly on your device.
- Clear cached export files with one tap without affecting saved sessions.
- Permanently delete your cloud account directly inside the app or online at the [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge).

## 6. Calibration & Informational Disclaimer
DecibelForge provides acoustic estimation tools for educational, studio setup, and informational sound monitoring. Smartphone MEMS microphones vary by hardware and aging; always calibrate against an external Class 1/Class 2 94 dB SPL acoustic calibrator before relying on readings for regulatory or occupational compliance.

## 7. Publisher Privacy Policy & Web Account Deletion
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
