# DecibelForge (`io.appfactory.decibelforge`)

**Kalibriertes A/C/Z-bewertetes dB-SPL-Messgerät, 28-Band 1/3-Oktav-RTA-Spektrumanalysator & datenschutzfreundliches Lärm-Dosimeter — 100 % offline, Open Source und ohne Werbung.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## Hauptfunktionen

### Kostenlose Version (100 % offline, umfangreich & werbefrei)
- **Kalibrierter A / C / Z-dB-SPL-Messer**: Pure-Kotlin 44,1 kHz PCM-Erfassung + 4096-Pkt. Radix-2 FFT und exakte IEC 61672-1 Bewertung mit Fast / Slow / Impuls Zeitkonstanten.
- **Federnd gedämpfte analoge VU-Skala & Live-Wellenform**: Eigenes Compose-`Canvas`-Instrument mit Spitzenwertzeiger und Live-Oszilloskop.
- **28-Band 1/3-Oktav-RTA (31,5 Hz – 16 kHz)**: IEC 61260 Bänder mit rücksetzbaren Peak-Hold-Markern und Bandinspektion per Tipp.
- **Akustik-Statistik & sichere Exposition**: `LAeq`, `LMax`, `LMin` und `L90` mit NIOSH- (85 dBA / 3 dB) und OSHA-Grenzwerten (90 dBA / 5 dB).
- **Präzise Kalibrierung & Laborgenerator**: `±15,0 dB` Mikrofon-Gain-Offset und deterministische Akustikprofile.
- **Native Android-Funktionen**: Schnelleinstellungs-Kachel, Jetpack Glance Startbildschirm-Widget, statische App-Shortcuts und Vordergrund-Logger-Benachrichtigung.

### Pro Akustik-Toolkit
- **Langzeit-Sitzungs- & Vorfall-Logger**: Room-DB-Verlauf aus `LAeq`-Stichproben und Überschreitungsmarkern — **es wird niemals Rohaudio aufgenommen oder gespeichert**.
- **Raumakustik RT60 & Raummoden-Finder**: Klatsch-Abfall `T20` / `T30` -> `RT60`-Regression inklusive theoretischer Axialmoden und FFT-Resonanzabgleich.
- **Eigene dB-Schwellenwert-Alarme**: Konfigurierbare `40–125 dB` Grenze mit haptischem Alarm und Ereigniszähler.
- **Signierter Berichtsexport (PDF / CSV / JSON)**: Offline-Vektor-PDF-Diagramme, CSV-Zeitreihen und JSON-Berichte mit **SHA-256**-Prüfsumme.

---

## Offline- & Datenschutzgarantie

| Garantie | Umsetzung |
|---|---|
| **Keine Netzwerkabhängigkeit** | Die Haupt-App deklariert **keine `INTERNET`-Berechtigung** — DSP, Room, RT60 und Exporte laufen 100 % lokal. |
| **Keine Rohaudio-Speicherung** | Der Logger speichert nur skalare dB-Werte und dominante Frequenzband-Indizes; PCM-Puffer werden sofort nach der FFT verworfen. |
| **Keine Werbung oder Tracker** | Die `foss`-Variante enthält keine proprietären Bibliotheken, keine Google Play Services und keine Analytik. |

---

## Dual-Flavor-Architektur (`foss` vs. `play`)

| Flavor | Zweck | Abhängigkeiten & Isolation |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid & GitHub Releases | 100 % Open Source, reproduzierbare APK, nur lokales Profil, keine Netzwerkberechtigungen. |
| `play` | Google Play Store AAB/APK | Optionaler Google/E-Mail-Login (Credential Manager + Tenant-isolierte Firebase Auth), dedizierte Firestore-Sync (`decibel-forge`) und zweistufige Kontolöschung. |

## Lizenz

Lizenziert unter der [Apache-Lizenz 2.0](../../LICENSE).
