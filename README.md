# DecibelForge (`io.appfactory.decibelforge`)

![DecibelForge Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="decibel-forge screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="decibel-forge screenshot 2" /> |
<!-- SCREENSHOTS:END -->

**Calibrated A/C/Z-weighted dB SPL meter, 28-band 1/3-octave RTA spectrum analyzer & privacy-first noise dosimeter — 100% offline, open source, and zero ads.**

- **App Website & Privacy Policy:** [maansinghsidhu.github.io/northfield-software-ltd/apps/decibel-forge.html](https://maansinghsidhu.github.io/northfield-software-ltd/apps/decibel-forge.html)
- **Download FOSS APK:** [GitHub Releases](https://github.com/maansinghsidhu/decibel-forge/releases)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

---

## Key Capabilities

### Free Tier (100% Offline, Generous & Ad-Free)
- **Calibrated A / C / Z-Weighted dB SPL Meter**: Pure-Kotlin 44.1 kHz PCM capture + 4096-pt Radix-2 Cooley-Tukey FFT + exact IEC 61672-1 frequency weighting and Fast / Slow / Impulse time integration.
- **Spring-Damped Analog VU Arc & Live Waveform**: Custom Compose `Canvas` dial with safety-orange needle, peak-hold marker, threshold tick, and live oscilloscope ribbon.
- **28-Band 1/3-Octave RTA (31.5 Hz – 16 kHz)**: IEC 61260 bands with phosphor-amber levels, resettable peak-hold markers, and tap-to-inspect band telemetry.
- **Acoustic Statistics & Safe Exposure**: Running `LAeq`, `LMax`, `LMin`, and `L90` percentiles paired with NIOSH (85 dBA / 3 dB exchange) & OSHA (90 dBA / 5 dB exchange) exposure limits.
- **Custom Calibration & Lab Signal Generator**: `±15.0 dB` microphone gain offset and deterministic acoustic profiles (`Quiet Studio`, `Office Speech`, `Urban Traffic`, `Live Venue`, `1 kHz Ref Tone`, `Room Clap Impulse`).
- **Native Android Superpowers**: Quick Settings Tile (*Instant dB Check*), Jetpack Glance Home Screen Widget (*Last Session LAeq / Peak*), static App Shortcuts, and Foreground Logging Notification.

### Pro Acoustic Toolkit
- **Long-Duration Acoustic Session & Incident Logger**: Room DB timeline of `LAeq` samples and exceedance incident markers — **zero raw audio is ever recorded or stored**.
- **Room Acoustics RT60 & Standing-Wave Finder**: Clap-decay `T20` / `T30` -> `RT60` linear regression paired with theoretical axial room mode calculation and measured FFT resonance matching.
- **Custom dB Threshold Alert Triggers**: Configurable `40–125 dB` exceedance threshold with tactile haptic alerts and event logging.
- **Signed Report Export (PDF / CSV / JSON)**: Offline vector PDF timeline charts, CSV time-series, and JSON reports stamped with calibration/weighting metadata and a **SHA-256 verification digest**.

---

## Offline & Privacy Guarantee

| Guarantee | Implementation |
|---|---|
| **Zero Network Dependency** | Core app declares **no `INTERNET` permission** — all DSP, Room logging, RT60 math, and PDF/CSV/JSON exports execute 100% locally. |
| **Zero Raw Audio Storage** | Session logger records only scalar dB metrics and dominant frequency band indices; raw PCM buffers are discarded immediately after FFT processing. |
| **Zero Ads or Trackers** | `foss` flavor contains zero proprietary libraries, zero Google Play Services, and zero analytics. |

---

## Dual-Flavor Architecture (`foss` vs `play`)

| Flavor | Purpose | Dependencies & Isolation |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid & GitHub Releases | 100% open-source, reproducible APK (`dependenciesInfo` disabled), local profile only, zero network permissions. |
| `play` | Google Play Store AAB/APK | Optional Google/Email Auth (Credential Manager + tenant-isolated Firebase Auth), isolated Named Firestore Cloud Sync (`decibel-forge`), Play-compliant account deletion, and offline fallback when unprovisioned. |

---

## Build from Source

Requires JDK 17 and Android SDK 35.

```bash
# Run formatting, static analysis, and unit/Robolectric tests
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Build FOSS debug or reproducible release APK
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Build Play release APK (compiles cleanly with or without google-services.json)
./gradlew assemblePlayRelease
```

## License

Licensed under the [Apache License 2.0](LICENSE).
