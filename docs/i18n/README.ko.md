# DecibelForge (`io.appfactory.decibelforge`)

**보정된 A/C/Z 가중 dB SPL 측정기, 28밴드 1/3옥타브 RTA 스펙트럼 분석기 및 프라이버시 우선 소음 선량계 — 100% 오프라인, 오픈소스, 광고 제로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

---

## 주요 기능

### 무료 티어 (100% 오프라인, 넉넉한 기능, 광고 없음)
- **보정된 A / C / Z 가중 dB SPL 측정기**: Pure Kotlin 44.1 kHz PCM 캡처 + 4096-pt Radix-2 Cooley-Tukey FFT, 정확한 IEC 61672-1 주파수 가중치 및 Fast / Slow / Impulse 시간 적분.
- **스프링 댐핑 아날로그 VU 아크 & 실시간 파형**: 안전 주황색 바늘, 피크 홀드 마커, 임계값 눈금, 라이브 오실로스코프 리본을 갖춘 커스텀 Compose `Canvas` 다이얼.
- **28밴드 1/3옥타브 RTA (31.5 Hz – 16 kHz)**: 리셋 가능한 피크 홀드 마커와 탭 대역 점검을 지원하는 IEC 61260 밴드.
- **음향 통계 & 안전 노출**: 실시간 `LAeq`, `LMax`, `LMin`, `L90` 백분위수와 NIOSH(85 dBA / 3 dB 교환율) 및 OSHA(90 dBA / 5 dB 교환율) 노출 한도.
- **맞춤 보정 & 실험실 신호 생성기**: `±15.0 dB` 마이크 게인 오프셋 및 결정론적 음향 프로필.
- **네이티브 Android 슈퍼파워**: 빠른 설정 타일(*빠른 dB 측정*), Jetpack Glance 홈 화면 위젯, 정적 앱 바로가기, 포그라운드 로깅 알림.

### Pro 음향 툴킷
- **장시간 음향 세션 & 인시던트 로거**: `LAeq` 샘플과 초과 인시던트 마커의 Room DB 타임라인 — **원본 오디오는 절대 녹음되거나 저장되지 않습니다**.
- **실내 음향 RT60 & 정재파 분석기**: 박수 감쇠 `T20` / `T30` -> `RT60` 선형 회귀와 이론적 축 방향 룸 모드 및 FFT 공진 매칭.
- **맞춤 dB 임계값 경고 트리거**: 촉각 햅틱 알림 및 이벤트 로깅이 포함된 `40–125 dB` 초과 임계값 설정.
- **서명된 보고서 내보내기 (PDF / CSV / JSON)**: 보정/가중치 메타데이터와 **SHA-256 검증 다이제스트**가 찍힌 오프라인 벡터 PDF 차트, CSV 시계열 및 JSON 보고서.

---

## 오프라인 & 프라이버시 보장

| 보장 항목 | 구현 방식 |
|---|---|
| **네트워크 의존성 제로** | 핵심 앱은 **`INTERNET` 권한을 선언하지 않음** — 모든 DSP, Room 로깅, RT60 수학 및 PDF/CSV/JSON 내보내기가 100% 로컬에서 실행됩니다. |
| **원본 오디오 저장 제로** | 세션 로거는 스칼라 dB 지표와 주 주파수 대역 인덱스만 저장하며, 원시 PCM 버퍼는 FFT 처리 직후 폐기됩니다. |
| **광고 및 추적기 제로** | `foss` 플레이버에는 독점 라이브러리, Google Play 서비스, 분석 도구가 전혀 포함되어 있지 않습니다. |

---

## 듀얼 플레이버 아키텍처 (`foss` vs `play`)

| 플레이버 | 용도 | 종속성 및 격리 |
|---|---|---|
| `foss` | F-Droid, IzzyOnDroid & GitHub Releases | 100% 오픈소스, 재현 가능 APK, 로컬 프로필 전용, 네트워크 권한 제로. |
| `play` | Google Play Store AAB/APK | 선택적 Google/이메일 인증(Credential Manager + 테넌트 격리 Firebase Auth), 전용 Firestore 클라우드 동기화(`decibel-forge`), 2단계 계정 삭제. |

## 라이선스

[Apache License 2.0](../../LICENSE)에 따라 라이선스가 부여됩니다.
