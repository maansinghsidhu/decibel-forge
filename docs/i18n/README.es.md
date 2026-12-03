# DecibelForge (`io.appfactory.decibelforge`)

**Sonómetro dB SPL calibrado con ponderación A/C/Z, analizador de espectro RTA 1/3 de octava de 28 bandas y dosímetro de ruido privado — 100 % sin conexión, código abierto y cero anuncios.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## Capacidades principales

### Plan Gratis (100 % sin conexión, generoso y sin anuncios)
- **Sonómetro dB SPL calibrado A / C / Z**: Captura PCM a 44,1 kHz en Kotlin puro + FFT Radix-2 Cooley-Tukey de 4096 puntos y ponderación exacta IEC 61672-1 con integración temporal Rápida / Lenta / Impulso.
- **Arco VU analógico amortiguado y forma de onda en vivo**: Dial personalizado en Compose `Canvas` con aguja naranja, marcador de pico y osciloscopio en tiempo real.
- **RTA 1/3 de octava de 28 bandas (31,5 Hz – 16 kHz)**: Bandas IEC 61260 con marcadores de pico reiniciables y toque para inspeccionar cada banda.
- **Estadísticas acústicas y exposición segura**: `LAeq`, `LMax`, `LMin` y `L90` junto con límites de exposición segura NIOSH (85 dBA / intercambio 3 dB) y OSHA (90 dBA / 5 dB).
- **Calibración personalizada y generador de laboratorio**: Compensación de ganancia de micrófono de `±15,0 dB` y perfiles acústicos deterministas.
- **Superpoderes nativos de Android**: Mosaico de Ajustes Rápidos (*Medición dB rápida*), widget Jetpack Glance en pantalla de inicio, accesos directos estáticos y notificación en primer plano.

### Kit Acústico Pro
- **Registrador prolongado de sesiones e incidentes**: Línea temporal en Room DB de muestras `LAeq` y marcadores de exceso — **nunca se graba ni guarda audio sin procesar**.
- **Acústica de sala RT60 y buscador de ondas estacionarias**: Regresión lineal `T20` / `T30` -> `RT60` por palmada con cálculo teórico de modos axiales y coincidencia con picos FFT.
- **Alertas personalizadas por umbral dB**: Límite configurable de `40–125 dB` con vibración háptica y registro de eventos.
- **Exportación de reportes firmados (PDF / CSV / JSON)**: Gráficos vectoriales PDF sin conexión, series CSV y reportes JSON con metadatos de calibración y resumen de verificación **SHA-256**.

---

## Garantía sin conexión y privacidad

| Garantía | Implementación |
|---|---|
| **Cero dependencia de red** | La app principal declara **cero permiso `INTERNET`** — todo el DSP, Room, cálculo RT60 y exportación PDF/CSV/JSON se ejecutan 100 % en el dispositivo. |
| **Cero almacenamiento de audio** | El registrador solo guarda métricas dB escalares e índices de banda dominante; los búferes PCM se descartan tras la FFT. |
| **Cero anuncios o rastreadores** | La variante `foss` no contiene bibliotecas propietarias, Google Play Services ni analíticas. |

---

## Arquitectura de doble variante (`foss` vs `play`)

| Variante | Propósito | Dependencias y aislamiento |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid y GitHub Releases | 100 % código abierto, APK reproducible, solo perfil local y cero permisos de red. |
| `play` | Google Play Store AAB/APK | Auth opcional con Google/Correo (Credential Manager + Firebase Auth por tenant), respaldo aislado en Firestore (`decibel-forge`), eliminación de cuenta en dos pasos y modo offline si no está aprovisionado. |

## Licencia

Distribuido bajo la [Licencia Apache 2.0](../../LICENSE).
