# DecibelForge (`io.appfactory.decibelforge`)

**校准 A/C/Z 计权分贝声级计、28 频段 1/3 倍频程 RTA 频谱分析仪与隐私优先噪声剂量计 — 100% 离线、开源、零广告。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## 核心能力

### 免费版（100% 离线、功能完整、零广告）
- **校准 A / C / Z 计权分贝声级计**：纯 Kotlin 44.1 kHz PCM 采集 + 4096 点基-2 Cooley-Tukey FFT，严格遵循 IEC 61672-1 频率计权与快/慢/脉冲时间积分。
- **弹簧阻尼模拟 VU 弧形表盘与实时波形**：自定义 Compose `Canvas` 表盘，带安全橙指针、峰值保持标记、阈值刻度与实时示波器。
- **28 频段 1/3 倍频程 RTA（31.5 Hz – 16 kHz）**：IEC 61260 频段，支持可重置峰值保持标记与点按查看频段详情。
- **声学统计与安全暴露评估**：实时 `LAeq`、`LMax`、`LMin` 和 `L90` 统计，结合 NIOSH（85 dBA / 3 dB 交换率）与 OSHA（90 dBA / 5 dB 交换率）限值。
- **自定义校准与实验室信号发生器**：支持 `±15.0 dB` 麦克风增益微调及确定性测试声学配置。
- **原生 Android 特性**：快捷设置磁贴（*快速分贝检测*）、Jetpack Glance 桌面微件、静态应用快捷方式及前台记录通知。

### Pro 声学工具包
- **长时声学记录与事件日志**：Room 数据库记录 `LAeq` 时序样本与超限事件标记 — **绝不录制或保存任何原始音频**。
- **房间声学 RT60 与驻波模态分析**：拍手衰减 `T20` / `T30` -> `RT60` 线性回归，结合理论轴向房间模态计算与实测 FFT 共振峰匹配。
- **自定义分贝阈值警报**：可调 `40–125 dB` 超限阈值，支持触觉震动提醒与事件记录。
- **签名报告导出（PDF / CSV / JSON）**：离线生成矢量 PDF 图表、CSV 时序及 JSON 报告，附带校准元数据与 **SHA-256 校验摘要**。

---

## 离线与隐私保障

| 保障项 | 实现方式 |
|---|---|
| **零网络依赖** | 核心应用不声明 **`INTERNET` 权限** — 所有 DSP、Room 日志、RT60 计算及 PDF/CSV/JSON 导出均 100% 本地执行。 |
| **零原始音频存储** | 会话记录仅保留标量 dB 指标与主频段索引；原始 PCM 缓冲区在 FFT 计算后立即丢弃。 |
| **零广告与追踪器** | `foss` 变体不包含任何专有库、Google Play 服务或分析遥测。 |

---

## 双风味架构（`foss` 与 `play`）

| 风味 | 用途 | 依赖与隔离 |
|---|---|---|
| `foss` | F-Droid、IzzyOnDroid 与 GitHub Releases | 100% 开源、可复现 APK、仅本地档案、零网络权限。 |
| `play` | Google Play 商店 AAB/APK | 可选 Google/邮箱登录（Credential Manager + 租户隔离 Firebase Auth）、独立 Firestore 云同步（`decibel-forge`）及两步账号删除。 |

## 许可证

基于 [Apache License 2.0](../../LICENSE) 开源。
