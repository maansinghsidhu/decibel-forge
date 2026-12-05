# DecibelForge — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-03 · **ID de package :** `io.appfactory.decibelforge`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Zéro enregistrement ou stockage d'audio brut
Les tampons audio du microphone sont traités exclusivement en mémoire pour les mesures en temps réel SPL, spectre FFT 1/3 d'octave et décroissance RT60. L'audio brut n'est **jamais enregistré, écrit sur disque ni transmis**.

## 2. Zéro publicité et zéro traceur
DecibelForge ne contient **aucun SDK publicitaire**, **aucune analyse comportementale** et **aucune bibliothèque de suivi tierce**.

## 3. Mode hors ligne open source (Variante `foss`)
La version open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) ne déclare **aucune permission `INTERNET`**. Les sessions scalaires enregistrées (`LAeq`, `LMax`, `LMin`, `L90`, horodatages de dépassement et bandes dominantes), les corrections de calibration et les exports JSON/CSV/PDF restent exclusivement sur votre appareil.

## 4. Synchronisation cloud facultative (Variante `play`)
La connexion à un compte est strictement facultative. Si vous choisissez de vous connecter avec Google ou par e-mail dans la version Google Play, seuls les résumés de sessions et les préférences d'instrument sont sauvegardés dans votre espace isolé DecibelForge (base Firestore `decibel-forge`). Vous pouvez vous déconnecter en un geste ou supprimer définitivement votre compte et vos sauvegardes à tout moment depuis **Réglages**.

## 5. Contrôle du stockage local et portabilité
Vous gardez un contrôle total sur vos données :
- Exportez vos sessions et préférences en JSON ou rapports signés CSV/JSON/PDF directement sur votre appareil.
- Videz les fichiers d'export en cache en un appui sans affecter les sessions enregistrées.
- Supprimez définitivement votre compte cloud directement depuis l'application.

## 6. Avertissement de calibration et usage informatif
DecibelForge fournit des outils d'estimation acoustique à des fins éducatives, de réglage studio et de suivi sonore informatif. Les microphones MEMS des smartphones varient selon le fabricant et le vieillissement ; calibrez toujours avec un calibreur acoustique externe Classe 1/Classe 2 à 94 dB SPL avant toute utilisation réglementaire ou professionnelle.

## 7. Politique de confidentialité de l'éditeur et portail de suppression de compte
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
