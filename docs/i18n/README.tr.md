# DecibelForge (`io.appfactory.decibelforge`)

**Kalibre edilmiş A/C/Z ağırlıklı dB SPL ölçer, 28 bantlı 1/3 oktav RTA spektrum analizörü ve gizlilik odaklı gürültü dozimetresi — %100 çevrimdışı, açık kaynak ve sıfır reklam.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

---

## Temel Yetenekler

### Ücretsiz Plan (%100 Çevrimdışı, Kapsamlı ve Reklamsız)
- **Kalibre A / C / Z Ağırlıklı dB SPL Ölçer**: Saf Kotlin 44.1 kHz PCM yakalama + 4096 noktalı Radix-2 Cooley-Tukey FFT ve kesin IEC 61672-1 frekans ağırlıklandırması ile Fast / Slow / Impulse entegrasyonu.
- **Yay Sönümlü Analog VU Yayı ve Canlı Dalga Formu**: Güvenlik turuncusu ibre, tepe-tutma işaretçisi ve canlı osiloskop şeridine sahip özel Compose `Canvas` kadranı.
- **28 Bantlı 1/3 Oktav RTA (31.5 Hz – 16 kHz)**: Sıfırlanabilir tepe-tutma işaretçileri ve dokunarak inceleme sunan IEC 61260 bantları.
- **Akustik İstatistikler ve Güvenli Maruziyet**: NIOSH (85 dBA / 3 dB değişim) ve OSHA (90 dBA / 5 dB değişim) sınırlarıyla canlı `LAeq`, `LMax`, `LMin` ve `L90`.
- **Özel Kalibrasyon ve Lab Sinyal Üreteci**: `±15.0 dB` mikrofon kazanç sapması ve deterministik akustik profiller.
- **Yerel Android Süper Güçleri**: Hızlı Ayarlar Karesi (*Anlık dB Kontrolü*), Jetpack Glance ana ekran widget'ı, statik uygulama kısayolları ve ön plan kayıt bildirimi.

### Pro Akustik Araç Seti
- **Uzun Süreli Oturum ve Olay Kaydedici**: Room DB zaman çizelgesinde `LAeq` örnekleri ve aşım işaretleri — **hiçbir ham ses asla kaydedilmez veya saklanmaz**.
- **Oda Akustiği RT60 ve Duran Dalga Bulucu**: Alkış sönümü `T20` / `T30` -> `RT60` doğrusal regresyonu, teorik eksenel oda modları ve FFT rezonans eşleştirme.
- **Özel dB Eşik Uyarı Tetikleyicileri**: Dokunsal titreşimli `40–125 dB` aşım eşiği.
- **İmzalı Rapor Dışa Aktarımı (PDF / CSV / JSON)**: Kalibrasyon üst verileri ve **SHA-256 doğrulama özeti** ile damgalı çevrimdışı vektör PDF grafikleri, CSV ve JSON raporları.

---

## Çevrimdışı ve Gizlilik Garantisi

| Garanti | Uygulama |
|---|---|
| **Sıfır Ağ Bağımlılığı** | Çekirdek uygulama **`INTERNET` izni bildirmez** — tüm DSP, Room kaydı, RT60 matematiği ve PDF/CSV/JSON dışa aktarımları %100 yerel çalışır. |
| **Sıfır Ham Ses Depolama** | Oturum kaydedici yalnızca skaler dB metriklerini ve baskın frekans bandı indekslerini saklar; ham PCM tamponları FFT sonrası hemen atılır. |
| **Sıfır Reklam veya İzleyici** | `foss` sürümü hiçbir özel kütüphane, Google Play Hizmetleri veya analitik içermez. |

---

## Çift Sürümlü Mimari (`foss` ve `play`)

| Sürüm | Amaç | Bağımlılıklar ve İzolasyon |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid ve GitHub Releases | %100 açık kaynak, yeniden üretilebilir APK, yalnızca yerel profil, sıfır ağ izni. |
| `play` | Google Play Store AAB/APK | İsteğe bağlı Google/E-posta girişi (Credential Manager + kiracı izole Firebase Auth), ayrılmış Firestore senkronizasyonu (`decibel-forge`) ve iki adımlı hesap silme. |

## Lisans

[Apache License 2.0](../../LICENSE) altında lisanslanmıştır.
