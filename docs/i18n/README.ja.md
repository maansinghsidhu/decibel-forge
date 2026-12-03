# DecibelForge (`io.appfactory.decibelforge`)

**A/C/Z特性校正対応dB SPL騒音計、28バンド1/3オクターブRTAスペクトラムアナライザー＆プライバシー重視の音響ドシメーター — 100%オフライン・オープンソース・広告ゼロ。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## 主な機能

### 無料プラン（100%オフライン・広告なし）
- **A / C / Z特性校正対応 dB SPLメーター**: Pure Kotlin 44.1 kHz PCM取得 + 4096点 Radix-2 Cooley-Tukey FFT、IEC 61672-1準拠の周波数重み付けとFast / Slow / Impulse時間重み付け。
- **バネ減衰式アナログVUアーク＆ライブ波形**: Compose `Canvas`による専用ゲージ、ピークホールド表示、リアルタイム波形オシロスコープ。
- **28バンド 1/3オクターブRTA（31.5 Hz – 16 kHz）**: IEC 61260バンド、リセット可能なピークホールドマーカー、タップによる帯域計測。
- **音響統計＆安全暴露ガイド**: `LAeq`、`LMax`、`LMin`、`L90`統計とNIOSH（85 dBA / 3 dB則）・OSHA（90 dBA / 5 dB則）許容基準。
- **精密マイク校正＆ラボ信号ジェネレーター**: `±15.0 dB`のマイクゲイン補正と決定論的ラボ音響プロファイル。
- **Androidネイティブ連携**: クイック設定タイル、Jetpack Glanceホーム画面ウィジェット、アプリアイコンショートカット、フォアグラウンド記録通知。

### Pro 音響ツールキット
- **長時間セッション＆インシデントロガー**: `LAeq`タイムラインと超過イベントをローカルRoom DBに記録 — **生音声は一切録音・保存されません**。
- **室内音響 RT60 ＆ 定在波解析**: クラップ減衰 `T20` / `T30` -> `RT60`線形回帰と理論軸方向ルームモード・FFT共振ピーク照合。
- **カスタムdBしきい値アラート**: `40–125 dB`の上限設定、触覚フィードバック、超過回数記録。
- **署名付きレポート出力（PDF / CSV / JSON）**: 校正メタデータと**SHA-256検証ダイジェスト**を付与したオフラインPDFグラフ・CSV・JSONを出力。

---

## オフライン＆プライバシー保証

| 保証内容 | 実装 |
|---|---|
| **ネットワーク非依存** | コアアプリは**`INTERNET`権限を宣言しません** — すべてのDSP・Room記録・RT60計算・PDF/CSV/JSON出力がローカルで完結します。 |
| **生音声の保存ゼロ** | ロガーは数値dB指標と主要周波数帯域インデックスのみを保存し、PCMバッファはFFT処理後に即座に破棄されます。 |
| **広告・トラッカーゼロ** | `foss`版にはプロプライエタリライブラリ、Google Play Services、解析ツールが一切含まれません。 |

---

## デュアルフレーバー構成（`foss` vs `play`）

| フレーバー | 用途 | 依存関係と分離 |
|---|---|---|
| `foss` | F-Droid、IzzyOnDroid、GitHub Releases | 100%オープンソース、再現可能APK、ローカルプロファイルのみ、通信権限ゼロ。 |
| `play` | Google Play ストア AAB/APK | 任意のGoogle/メール認証（Credential Manager + テナント分離Firebase Auth）、専用Firestore同期（`decibel-forge`）、2段階アカウント削除。 |

## ライセンス

[Apache License 2.0](../../LICENSE) の下で提供されています。
