# DecibelForge — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.decibelforge`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Zero registrazione o salvataggio di audio grezzo
I buffer audio del microfono vengono elaborati esclusivamente in memoria per misurazioni in tempo reale di SPL, spettro FFT a 1/3 d'ottava e decadimento RT60. L'audio grezzo **non viene mai registrato, salvato su disco o trasmesso**.

## 2. Zero pubblicità e zero traccianti
DecibelForge non contiene **alcun SDK pubblicitario**, **alcuna analisi comportamentale** e **alcuna libreria di tracciamento di terze parti**.

## 3. Modalità offline open source (Variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`**. Le sessioni scalari registrate (`LAeq`, `LMax`, `LMin`, `L90`, orari di superamento e bande dominanti), le calibrazioni e le esportazioni JSON/CSV/PDF restano esclusivamente sul dispositivo.

## 4. Sincronizzazione cloud opzionale (Variante `play`)
L'accesso è strettamente facoltativo. Se scegli di accedere con Google o E-mail nella versione Google Play, solo i riepiloghi scalari delle sessioni e le preferenze vengono salvati nel tuo spazio cloud isolato di DecibelForge (database Firestore `decibel-forge`). Puoi uscire con un tocco o eliminare definitivamente il tuo account cloud e i backup in qualsiasi momento da **Config**.

## 5. Controllo dell'archiviazione locale e portabilità
Hai il pieno controllo sui tuoi dati in ogni momento:
- Esporta sessioni e preferenze in JSON o report firmati CSV/JSON/PDF direttamente sul dispositivo.
- Svuota i file temporanei in cache con un tocco senza alterare le sessioni salvate.
- Elimina definitivamente il tuo account cloud direttamente dentro l'app.

## 6. Avviso su calibrazione e uso informativo
DecibelForge fornisce strumenti di stima acustica per scopi educativi, configurazione studio e monitoraggio sonoro informativo. I microfoni MEMS degli smartphone variano per produttore e usura; calibra sempre con un calibratore acustico esterno Classe 1/Classe 2 da 94 dB SPL prima di utilizzare le letture per conformità normative o lavorative.

## 7. Informativa sulla Privacy dell'Editore e Portale Eliminazione Account
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
