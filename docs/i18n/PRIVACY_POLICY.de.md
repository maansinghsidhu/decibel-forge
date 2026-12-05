# DecibelForge — Datenschutzerklärung

**Stand:** 2026-12-03 · **Paket-ID:** `io.appfactory.decibelforge`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Keine Aufnahme oder Speicherung von Rohaudio
Mikrofon-Audiopuffer werden ausschließlich im Arbeitsspeicher für Echtzeit-SPL-, 1/3-Oktav-FFT-Spektrum- und RT60-Messungen verarbeitet. Rohaudio wird **niemals aufgezeichnet, auf dem Datenträger gespeichert oder übertragen**.

## 2. Keine Werbung und keine Tracker
DecibelForge enthält **keine Werbe-SDKs**, **keine Verhaltensanalyse** und **keine Tracking-Bibliotheken von Drittanbietern**.

## 3. Open-Source-Offline-Modus (`foss`-Variante)
Der Open-Source-Build `foss` (über F-Droid, IzzyOnDroid und GitHub Releases) deklariert **keine `INTERNET`-Berechtigung**. Aufgezeichnete skalare Sitzungen (`LAeq`, `LMax`, `LMin`, `L90`, Überschreitungszeitstempel und dominante Frequenzbänder), Kalibrierungs-Offsets und JSON/CSV/PDF-Exporte verbleiben ausschließlich auf Ihrem Gerät.

## 4. Optionale Cloud-Synchronisierung (`play`-Variante)
Eine Kontoanmeldung ist streng freiwillig. Wenn Sie sich in der Google-Play-Version über Google oder E-Mail anmelden, werden nur skalare Sitzungszusammenfassungen und Geräteeinstellungen in Ihrem isolierten DecibelForge-Cloud-Bereich (Firestore-Datenbank `decibel-forge`) gesichert. Sie können sich jederzeit mit einem Tipp abmelden oder Ihr Cloud-Konto samt Sicherungen unter **Setup** dauerhaft löschen.

## 5. Kontrolle über lokale Daten & Portabilität
Sie behalten jederzeit die volle Kontrolle über Ihre Daten:
- Exportieren Sie Sitzungen und Einstellungen als JSON oder signierte CSV/JSON/PDF-Berichte direkt auf Ihrem Gerät.
- Leeren Sie zwischengespeicherte Exportdateien mit einem Tipp, ohne gespeicherte Sitzungen zu beeinträchtigen.
- Löschen Sie Ihr Cloud-Konto jederzeit dauerhaft direkt in der App.

## 6. Hinweis zur Kalibrierung & Informationszweck
DecibelForge bietet akustische Schätzwerkzeuge für Ausbildung, Studioeinrichtung und informative Geräuschüberwachung. Smartphone-MEMS-Mikrofone variieren je nach Hersteller und Alterung; kalibrieren Sie vor behördlichen oder arbeitsschutzrechtlichen Messungen stets gegen einen externen Klasse-1/2-94-dB-SPL-Kalibrator.

## 7. Datenschutzerklärung des Herausgebers & Kontolöschungsportal
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
