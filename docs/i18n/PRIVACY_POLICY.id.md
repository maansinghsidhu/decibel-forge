# DecibelForge — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.decibelforge`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Nol Perekaman atau Penyimpanan Audio Mentah
Buffer audio mikrofon diproses murni di memori untuk pengukuran SPL real-time, spektrum FFT 1/3-oktaf, dan peluruhan RT60. Audio mentah **tidak pernah direkam, disimpan ke disk, atau dikirimkan**.

## 2. Nol Iklan & Nol Pelacak
DecibelForge tidak mengandung **SDK periklanan**, **analitik perilaku**, maupun **pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) mendeklarasikan **nol izin `INTERNET`**. Sesi skalar tercatat (`LAeq`, `LMax`, `LMin`, `L90`, waktu pelampauan, dan pita dominan), offset kalibrasi, serta ekspor JSON/CSV/PDF tetap eksklusif di perangkat Anda.

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Masuk ke akun sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email di versi Google Play, hanya ringkasan sesi skalar dan preferensi instrumen yang dicadangkan ke ruang kerja cloud DecibelForge terisolasi Anda (database Firestore `decibel-forge`). Anda dapat keluar dengan satu ketukan atau menghapus permanen akun cloud dan cadangan kapan saja dari **Setelan**.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda memegang kendali penuh atas data Anda kapan saja:
- Ekspor sesi dan preferensi sebagai JSON atau laporan bertanda tangan CSV/JSON/PDF langsung di perangkat Anda.
- Bersihkan file ekspor tembolok dengan satu ketukan tanpa memengaruhi sesi tersimpan.
- Hapus akun cloud Anda secara permanen langsung dari dalam aplikasi.

## 6. Penafian Kalibrasi & Informasi
DecibelForge menyediakan alat estimasi akustik untuk pendidikan, penyiapan studio, dan pemantauan suara informatif. Mikrofon MEMS ponsel cerdas bervariasi menurut perangkat keras dan usia; selalu kalibrasi dengan kalibrator akustik eksternal Kelas 1/Kelas 2 94 dB SPL sebelum mengandalkan pembacaan untuk kepatuhan kerja.

## 7. Kebijakan Privasi Penerbit & Portal Penghapusan Akun
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
