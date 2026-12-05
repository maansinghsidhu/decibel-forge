# DecibelForge — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.decibelforge`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Cero grabación o almacenamiento de audio sin procesar
Los búferes de audio del micrófono se procesan estrictamente en memoria para mediciones en tiempo real de SPL, espectro FFT de 1/3 de octava y decaimiento RT60. El audio sin procesar **nunca se graba, guarda en disco ni transmite**.

## 2. Cero anuncios y cero rastreadores
DecibelForge no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo sin conexión de código abierto (Variante `foss`)
La compilación `foss` de código abierto (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`**. Las sesiones escalares registradas (`LAeq`, `LMax`, `LMin`, `L90`, marcas de exceso y bandas dominantes), compensaciones de calibración y exportaciones JSON/CSV/PDF permanecen exclusivamente en tu dispositivo.

## 4. Sincronización opcional en la nube (Variante `play`)
El inicio de sesión es estrictamente opcional. Si decides iniciar sesión con Google o Correo en la versión de Google Play, solo se respaldan tus resúmenes de sesiones escalares y preferencias en tu espacio aislado de DecibelForge en la nube (base de datos Firestore `decibel-forge`). Puedes cerrar sesión con un toque o eliminar permanentemente tu cuenta y respaldos en cualquier momento desde **Ajustes**.

## 5. Control de almacenamiento local y portabilidad de datos
Tienes control total sobre tus datos en todo momento:
- Exporta tus sesiones y preferencias como JSON o reportes firmados CSV/JSON/PDF directamente en tu dispositivo.
- Limpia los archivos de exportación en caché con un toque sin afectar las sesiones guardadas.
- Elimina permanentemente tu cuenta en la nube directamente desde la app.

## 6. Aviso de calibración y uso informativo
DecibelForge ofrece herramientas de estimación acústica para fines educativos, ajuste de estudios y monitoreo informativo del sonido. Los micrófonos MEMS de teléfonos varían según el fabricante y el desgaste; calibra siempre con un calibrador acústico externo Clase 1/Clase 2 de 94 dB SPL antes de usar lecturas con fines normativos o laborales.

## 7. Política de Privacidad del Editor y Portal de Eliminación de Cuenta
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
