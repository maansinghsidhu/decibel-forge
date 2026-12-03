# DecibelForge (`io.appfactory.decibelforge`)

**Pengukur dB SPL berbobot A/C/Z terkalibrasi, penganalisis spektrum RTA 1/3-oktaf 28-pita & dosimeter kebisingan yang mengutamakan privasi — 100% offline, sumber terbuka, dan nol iklan.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## Kemampuan Utama

### Tingkat Gratis (100% Offline, Lengkap & Bebas Iklan)
- **Pengukur dB SPL Berbobot A / C / Z Terkalibrasi**: Tangkapan PCM 44.1 kHz Kotlin murni + Radix-2 Cooley-Tukey FFT 4096-titik serta pembobotan IEC 61672-1 dan integrasi waktu Fast / Slow / Impulse.
- **Busur VU Analog Teredam Pegas & Bentuk Gelombang Langsung**: Dial Compose `Canvas` kustom dengan penanda peak-hold dan osiloskop langsung.
- **RTA 1/3-Oktaf 28-Pita (31.5 Hz – 16 kHz)**: Pita IEC 61260 dengan penanda peak-hold yang dapat direset dan inspeksi ketuk.
- **Statistik Akustik & Paparan Aman**: `LAeq`, `LMax`, `LMin`, dan `L90` langsung dengan batas NIOSH (85 dBA / 3 dB) & OSHA (90 dBA / 5 dB).
- **Kalibrasi Kustom & Generator Sinyal Lab**: Offset penguatan mikrofon `±15.0 dB` dan profil akustik deterministik.
- **Fitur Asli Android**: Ubin Pengaturan Cepat (*Cek dB Instan*), widget layar utama Jetpack Glance, pintasan aplikasi statis, dan notifikasi perekaman latar depan.

### Toolkit Akustik Pro
- **Pencatat Sesi & Insiden Durasi Panjang**: Linimasa Room DB untuk sampel `LAeq` dan penanda pelampauan — **nol audio mentah pernah direkam atau disimpan**.
- **Akustik Ruangan RT60 & Pencari Gelombang Berdiri**: Regresi linier `T20` / `T30` -> `RT60` dengan perhitungan mode aksial ruangan dan pencocokan puncak resonansi FFT.
- **Pemicu Peringatan Ambang dB Kustom**: Batas `40–125 dB` yang dapat dikonfigurasi dengan umpan balik haptik.
- **Ekspor Laporan Bertanda Tangan (PDF / CSV / JSON)**: Grafik vektor PDF offline, deret waktu CSV, dan laporan JSON bertanda **SHA-256**.

---

## Jaminan Offline & Privasi

| Jaminan | Implementasi |
|---|---|
| **Nol Ketergantungan Jaringan** | Aplikasi inti **tidak mendeklarasikan izin `INTERNET`** — semua DSP, Room, RT60, dan ekspor PDF/CSV/JSON berjalan 100% lokal. |
| **Nol Penyimpanan Audio Mentah** | Pencatat hanya menyimpan metrik skalar dB dan indeks pita dominan; buffer PCM dibuang segera setelah FFT. |
| **Nol Iklan atau Pelacak** | Varian `foss` bebas dari pustaka berpemilik, Layanan Google Play, maupun analitik. |

---

## Arsitektur Dual-Flavor (`foss` vs `play`)

| Varian | Tujuan | Dependensi & Isolasi |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid & GitHub Releases | 100% sumber terbuka, APK dapat direproduksi, profil lokal saja, nol izin jaringan. |
| `play` | Google Play Store AAB/APK | Auth Google/Email opsional (Credential Manager + Firebase Auth terisolasi), sinkronisasi Firestore khusus (`decibel-forge`), dan penghapusan akun dua langkah. |

## Lisensi

Dilisensikan di bawah [Apache License 2.0](../../LICENSE).
