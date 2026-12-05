# DecibelForge — 隐私政策

**最后更新：** 2026-12-03 · **软件包 ID：** `io.appfactory.decibelforge`

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 零原始音频录制或存储
麦克风音频缓冲区仅在内存中处理，用于实时计算 SPL、1/3 倍频程 FFT 频谱和 RT60 混响衰减。原始音频**绝不会被录制、写入磁盘或传输**。

## 2. 零广告与零追踪器
DecibelForge 不包含**任何广告 SDK**、**任何行为分析**以及**任何第三方追踪库**。

## 3. 开源离线模式（`foss` 变体）
开源 `foss` 版本（通过 F-Droid、IzzyOnDroid 和 GitHub Releases 分发）**不声明任何 `INTERNET` 权限**。记录的标量会话（`LAeq`、`LMax`、`LMin`、`L90`、超限时间戳及主频段）、校准偏移量和 JSON/CSV/PDF 导出均仅保存在您的设备本地。

## 4. 可选云端同步（`play` 变体）
账号登录完全可选。如果您选择在 Google Play 版本中使用 Google 或邮箱登录，仅标量会话摘要与仪器偏好会备份至您的隔离 DecibelForge 云工作区（`decibel-forge` Firestore 数据库）。您可以随时在**设置**中一键退出登录，或永久删除云端账号及同步备份。

## 5. 本地存储控制与数据可移植性
您始终对自己的数据拥有完全控制权：
- 直接在设备上将您的会话与设置导出为 JSON 或签名 CSV/JSON/PDF 报告。
- 一键清理缓存的导出临时文件，不影响已保存的会话。
- 直接在应用内永久删除您的云端账号。

## 6. 校准与信息性免责声明
DecibelForge 提供用于教育、工作室调试与参考性声音监测的声学估算工具。智能手机 MEMS 麦克风因硬件型号与老化情况而异；在用于法规或职业健康合规评估前，请务必使用外部 1 级/2 级 94 dB SPL 声学校准器进行校准。

## 7. 发布方隐私政策与账号删除门户
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
