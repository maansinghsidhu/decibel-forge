# DecibelForge — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.decibelforge`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 生音声の録音・保存ゼロ
マイク音声バッファはリアルタイムのSPL、1/3オクターブFFTスペクトラム、RT60減衰計測のためにメモリ上でのみ処理されます。生音声が**録音されたり、ストレージに保存されたり、外部へ送信されたりすることは一切ありません**。

## 2. 広告ゼロ・トラッカーゼロ
DecibelForgeには**広告SDK**、**行動解析**、**サードパーティ製トラッキングライブラリ**が一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` フレーバー）
オープンソース版 `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releasesで配布）は **`INTERNET` 権限を一切宣言しません**。記録されたスカラーセッション（`LAeq`、`LMax`、`LMin`、`L90`、超過タイムスタンプ、卓越周波数帯域）、校正オフセット、およびJSON/CSV/PDF出力はすべて端末内にのみ保存されます。

## 4. 任意のクラウド同期（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play版でGoogleまたはメールでログインすることを選択した場合、スカラー値のセッション概要と計測器設定のみが分離されたDecibelForge専用クラウド領域（Firestoreデータベース `decibel-forge`）にバックアップされます。**設定**画面からいつでもワンタップでログアウトしたり、クラウドアカウントと同期バックアップを完全に削除したりできます。

## 5. ローカルストレージ管理とデータポータビリティ
ユーザーは常に自分のデータを完全に管理できます。
- セッションや設定をJSON形式または署名付きCSV/JSON/PDFレポートとして端末内に直接エクスポートできます。
- 保存済みセッションに影響を与えることなく、ワンタップでキャッシュ済みエクスポートファイルを削除できます。
- アプリ内から直接クラウドアカウントを永久削除できます。

## 6. 校正および参考利用に関する免責事項
DecibelForgeは教育、スタジオ調整、および参考用の音量モニタリングを目的とした音響推定ツールです。スマートフォンのMEMSマイクは機種や経年劣化により特性が異なるため、労働安全や法規制への適合確認に使用する場合は、必ず外部のClass 1/Class 2 94 dB SPL音響校正器で校正してください。

## 7. 公開元プライバシーポリシーおよびアカウント削除ポータル
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
