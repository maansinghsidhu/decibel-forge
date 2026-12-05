# DecibelForge — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.decibelforge`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Zero Gravação ou Armazenamento de Áudio Bruto
Os buffers de áudio do microfone são processados exclusivamente na memória para medições em tempo real de SPL, espectro FFT de 1/3 de oitava e decaimento RT60. Áudio bruto **nunca é gravado, salvo em disco ou transmitido**.

## 2. Zero Anúncios e Zero Rastreadores
O DecibelForge não contém **nenhum SDK de anúncios**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline Open-Source (Variante `foss`)
A compilação `foss` de código aberto (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**. Sessões escalares registradas (`LAeq`, `LMax`, `LMin`, `L90`, timestamps de excedência e bandas dominantes), calibrações e exportações JSON/CSV/PDF ficam apenas no seu aparelho.

## 4. Sincronização Opcional na Nuvem (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail na versão da Google Play, apenas resumos escalares de sessões e preferências do instrumento são salvos no seu espaço isolado do DecibelForge na nuvem (banco Firestore `decibel-forge`). Você pode sair com um toque ou excluir permanentemente sua conta e backups a qualquer momento em **Ajustes**.

## 5. Controle de Armazenamento Local e Portabilidade
Você tem controle total sobre seus dados a qualquer momento:
- Exporte sessões e preferências em JSON ou relatórios assinados CSV/JSON/PDF diretamente no aparelho.
- Limpe arquivos temporários em cache com um toque sem afetar as sessões salvas.
- Exclua permanentemente sua conta na nuvem diretamente dentro do app.

## 6. Aviso de Calibração e Uso Informativo
O DecibelForge fornece ferramentas de estimativa acústica para fins educacionais, ajuste de estúdio e monitoramento informativo. Microfones MEMS de smartphones variam conforme fabricante e desgaste; calibre sempre com um calibrador acústico externo Classe 1/Classe 2 de 94 dB SPL antes de usar leituras para conformidade ocupacional ou regulatória.

## 7. Política de Privacidade da Publicadora e Portal de Exclusão de Conta
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
