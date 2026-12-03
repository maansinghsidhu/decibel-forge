# DecibelForge (`io.appfactory.decibelforge`)

**Decibelímetro dB SPL calibrado com ponderação A/C/Z, analisador de espectro RTA 1/3 de oitava com 28 bandas e dosímetro de ruído com foco em privacidade — 100% offline, código aberto e zero anúncios.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## Principais Recursos

### Plano Gratuito (100% Offline, Completo e Sem Anúncios)
- **Medidor dB SPL Calibrado A / C / Z**: Captura PCM 44,1 kHz em Kotlin puro + FFT Radix-2 de 4096 pontos e ponderação exata IEC 61672-1 com integração Fast / Slow / Impulse.
- **Arco VU Analógico e Forma de Onda ao Vivo**: Mostrador customizado em Compose `Canvas` com ponteiro amortecido, marcador de pico e osciloscópio em tempo real.
- **RTA 1/3 de Oitava com 28 Bandas (31,5 Hz – 16 kHz)**: Bandas IEC 61260 com marcadores de pico reajustáveis e inspeção por toque.
- **Estatísticas Acústicas e Exposição Segura**: `LAeq`, `LMax`, `LMin` e `L90` com limites seguros NIOSH (85 dBA / 3 dB) e OSHA (90 dBA / 5 dB).
- **Calibração Personalizada e Gerador de Laboratório**: Ajuste de ganho `±15,0 dB` e perfis determinísticos de laboratório.
- **Recursos Nativos Android**: Bloco de Configurações Rápidas, widget Jetpack Glance na tela inicial, atalhos estáticos e notificação de serviço em primeiro plano.

### Kit Acústico Pro
- **Registrador de Sessões e Incidentes**: Linha do tempo no Room DB com amostras `LAeq` e marcadores de excedência — **zero áudio bruto é gravado ou armazenado**.
- **Acústica de Sala RT60 e Ondas Estacionárias**: Regressão linear `T20` / `T30` -> `RT60` por palma com modos axiais teóricos e correspondência de picos FFT.
- **Alertas de Limite Personalizados**: Gatilho configurável de `40–125 dB` com feedback tátil e registro de eventos.
- **Exportação de Relatórios Assinados (PDF / CSV / JSON)**: Gráficos vetoriais PDF offline, CSV e JSON com metadados de calibração e resumo **SHA-256**.

---

## Garantia Offline e de Privacidade

| Garantia | Implementação |
|---|---|
| **Zero Dependência de Rede** | O app principal não declara permissão `INTERNET` — todo DSP, Room, RT60 e exportação PDF/CSV/JSON roda 100% localmente. |
| **Zero Armazenamento de Áudio** | O registrador salva apenas métricas escalares em dB e índices de frequência dominante; buffers PCM são descartados após a FFT. |
| **Zero Anúncios ou Rastreadores** | A variante `foss` não contém bibliotecas proprietárias, Google Play Services nem telemetria. |

---

## Arquitetura Dual-Flavor (`foss` vs `play`)

| Variante | Finalidade | Dependências e Isolamento |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid e GitHub Releases | 100% open-source, APK reproduzível, perfil local apenas e zero permissões de rede. |
| `play` | Google Play Store AAB/APK | Login opcional com Google/E-mail (Credential Manager + Firebase Auth por tenant), sincronização isolada no Firestore (`decibel-forge`) e exclusão de conta em duas etapas. |

## Licença

Licenciado sob a [Licença Apache 2.0](../../LICENSE).
