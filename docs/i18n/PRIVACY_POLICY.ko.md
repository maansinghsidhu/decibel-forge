# DecibelForge — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.decibelforge`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 원본 오디오 녹음 및 저장 제로
마이크 오디오 버퍼는 실시간 SPL, 1/3옥타브 FFT 스펙트럼 및 RT60 감쇠 측정을 위해 오직 메모리 내에서만 처리됩니다. 원본 오디오는 **절대 녹음되거나 디스크에 저장되거나 외부로 전송되지 않습니다**.

## 2. 광고 제로 및 추적기 제로
DecibelForge는 **광고 SDK**, **행동 분석**, **서드파티 추적 라이브러리**를 전혀 포함하지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 기록된 스칼라 세션(`LAeq`, `LMax`, `LMin`, `L90`, 초과 타임스탬프 및 주 주파수 대역), 보정 오프셋 및 JSON/CSV/PDF 내보내기는 오직 기기 내에만 보관됩니다.

## 4. 선택적 클라우드 동기화 (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일로 로그인하기로 선택하면 스칼라 세션 요약과 계측기 설정만 격리된 DecibelForge 클라우드 작업 공간(`decibel-forge` Firestore 데이터베이스)에 백업됩니다. **설정**에서 언제든 한 번의 탭으로 로그아웃하거나 클라우드 계정과 동기화된 백업을 영구 삭제할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
언제든 데이터를 완전히 제어할 수 있습니다:
- 기기에서 직접 세션 및 설정을 JSON 또는 서명된 CSV/JSON/PDF 보고서로 내보낼 수 있습니다.
- 저장된 세션에 영향을 주지 않고 한 번의 탭으로 캐시된 내보내기 파일을 비울 수 있습니다.
- 앱 내부에서 직접 클라우드 계정을 영구 삭제할 수 있습니다.

## 6. 보정 및 정보 제공 고지
DecibelForge는 교육, 스튜디오 세팅 및 정보용 소음 모니터링을 위한 음향 추정 도구를 제공합니다. 스마트폰 MEMS 마이크는 제조사 및 노후화에 따라 달라질 수 있으므로, 법적 또는 산업안전 준수용으로 측정값을 활용하기 전에는 반드시 외부 Class 1/Class 2 94 dB SPL 음향 교정기로 보정하시기 바랍니다.

## 7. 게시자 개인정보 처리방침 및 계정 삭제 포털
- [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#decibel-forge)
- [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#decibel-forge)
