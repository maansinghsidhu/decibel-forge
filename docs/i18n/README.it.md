# DecibelForge (`io.appfactory.decibelforge`)

**Fonometro dB SPL calibrato con ponderazione A/C/Z, analizzatore di spettro RTA 1/3 d'ottava a 28 bande e dosimetro di rumore orientato alla privacy — 100% offline, open source e zero pubblicità.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## Funzionalità principali

### Livello Gratuito (100% offline, completo e senza pubblicità)
- **Fonometro dB SPL calibrato A / C / Z**: Acquisizione PCM 44,1 kHz in puro Kotlin + FFT Radix-2 a 4096 punti e ponderazione esatta IEC 61672-1 con integrazione Fast / Slow / Impulse.
- **Arco VU analogico smorzato e forma d'onda dal vivo**: Quadrante Compose `Canvas` personalizzato con ago, marcatore di picco e oscilloscopio live.
- **RTA 1/3 d'ottava a 28 bande (31,5 Hz – 16 kHz)**: Bande IEC 61260 con marcatori peak-hold azzerabili e ispezione al tocco.
- **Statistiche acustiche ed esposizione sicura**: `LAeq`, `LMax`, `LMin` e `L90` con limiti NIOSH (85 dBA / 3 dB) e OSHA (90 dBA / 5 dB).
- **Calibrazione personalizzata e generatore da laboratorio**: Offset microfono `±15,0 dB` e profili acustici deterministici.
- **Funzionalità native Android**: Riquadro Impostazioni rapide, widget Jetpack Glance su schermata Home, scorciatoie statiche e notifica in primo piano.

### Toolkit Acustico Pro
- **Registratore sessioni lunghe e incidenti**: Sequenze `LAeq` e marcatori di superamento su Room DB — **nessun audio grezzo viene mai registrato o salvato**.
- **Acustica stanza RT60 e onde stazionarie**: Regressione lineare `T20` / `T30` -> `RT60` da battito con calcolo dei modi assiali e abbinamento picchi FFT.
- **Avvisi di soglia dB personalizzati**: Soglia configurabile `40–125 dB` con feedback aptico e conteggio eventi.
- **Esportazione report firmati (PDF / CSV / JSON)**: Grafici vettoriali PDF offline, serie CSV e report JSON con metadati e firma **SHA-256**.

---

## Garanzia offline e privacy

| Garanzia | Implementazione |
|---|---|
| **Zero dipendenza dalla rete** | L'app principale non dichiara il permesso `INTERNET` — DSP, Room, calcolo RT60 ed export PDF/CSV/JSON avvengono al 100% localmente. |
| **Zero archiviazione audio** | Il registratore salva solo metriche scalari dB e indici di banda dominante; i buffer PCM vengono scartati subito dopo la FFT. |
| **Zero pubblicità o traccianti** | La variante `foss` non include librerie proprietarie, Google Play Services né telemetria. |

---

## Architettura a doppia variante (`foss` vs `play`)

| Variante | Scopo | Dipendenze e isolamento |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid e GitHub Releases | 100% open source, APK riproducibile, solo profilo locale e zero permessi di rete. |
| `play` | Google Play Store AAB/APK | Accesso opzionale Google/E-mail (Credential Manager + Firebase Auth per tenant), sincronizzazione isolata Firestore (`decibel-forge`) ed eliminazione account in due passaggi. |

## Licenza

Distribuito sotto [Licenza Apache 2.0](../../LICENSE).
