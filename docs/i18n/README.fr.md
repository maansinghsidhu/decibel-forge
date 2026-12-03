# DecibelForge (`io.appfactory.decibelforge`)

**Sonomètre dB SPL calibré A/C/Z, analyseur de spectre RTA 1/3 d'octave à 28 bandes & dosimètre de bruit respectueux de la vie privée — 100 % hors ligne, open source et zéro publicité.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## Capacités principales

### Offre Gratuite (100 % hors ligne, complète et sans pub)
- **Sonomètre dB SPL calibré A / C / Z** : Capture PCM 44,1 kHz en pur Kotlin + FFT Radix-2 4096 points et pondération exacte CEI 61672-1 (Rapide / Lent / Impulsion).
- **Arc VU analogique amorti & oscillogramme en direct** : Cadran Compose `Canvas` sur mesure avec aiguille, marqueur de crête et oscilloscope temps réel.
- **RTA 1/3 d'octave 28 bandes (31,5 Hz – 16 kHz)** : Bandes CEI 61260 avec marqueurs de crête réinitialisables et inspection tactile par bande.
- **Statistiques acoustiques & exposition sûre** : `LAeq`, `LMax`, `LMin` et `L90` associés aux limites NIOSH (85 dBA / 3 dB) et OSHA (90 dBA / 5 dB).
- **Calibration personnalisée & générateur de laboratoire** : Correction micro `±15,0 dB` et profils acoustiques déterministes.
- **Superpouvoirs natifs Android** : Tuile Paramètres rapides, widget Jetpack Glance sur l'écran d'accueil, raccourcis statiques et notification au premier plan.

### Boîte à outils acoustique Pro
- **Enregistreur longue durée & incidents** : Chronologie Room DB des échantillons `LAeq` et dépassements — **aucun audio brut n'est jamais enregistré ni stocké**.
- **Acoustique de salle RT60 & ondes stationnaires** : Régression linéaire `T20` / `T30` -> `RT60` par claquement avec calcul théorique des modes axiaux et correspondance FFT.
- **Alertes de seuil dB personnalisées** : Seuil configurable `40–125 dB` avec retour haptique et compteur d'événements.
- **Export de rapports signés (PDF / CSV / JSON)** : Graphiques PDF vectoriels hors ligne, séries CSV et rapports JSON horodatés avec signature **SHA-256**.

---

## Garantie hors ligne & confidentialité

| Garantie | Implémentation |
|---|---|
| **Zéro dépendance réseau** | L'application ne déclare **aucune permission `INTERNET`** — DSP, Room, RT60 et exports PDF/CSV/JSON s'exécutent à 100 % en local. |
| **Zéro stockage audio brut** | L'enregistreur ne conserve que des métriques scalaires en dB et les indices de bandes dominantes ; les tampons PCM sont détruits après la FFT. |
| **Zéro publicité ni traceur** | La variante `foss` est exempte de bibliothèques propriétaires, de Google Play Services et de toute télémétrie. |

---

## Architecture double variante (`foss` vs `play`)

| Variante | Usage | Dépendances & isolation |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid & GitHub Releases | 100 % open source, APK reproductible, profil local uniquement et zéro permission réseau. |
| `play` | Google Play Store AAB/APK | Connexion facultative Google/E-mail (Credential Manager + Firebase Auth isolé), sauvegarde Firestore dédiée (`decibel-forge`) et suppression de compte en deux étapes. |

## Licence

Distribué sous [Licence Apache 2.0](../../LICENSE).
