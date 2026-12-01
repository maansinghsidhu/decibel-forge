# DecibelForge (`io.appfactory.decibelforge`) — Product & Engineering Spec

- **Slug**: `decibel-forge`
- **Cluster**: Precision Acoustic & Engineering Instruments
- **Tagline**: Calibrated A/C/Z-weighted dB SPL meter, live FFT spectrum analyzer & privacy-first noise dosimeter.
- **Primary ASO Keyword**: `decibel meter no ads offline`
- **Secondary ASO Keywords**: `sound level meter calibrated android`, `audio frequency spectrum analyzer rta`, `noise logger decibel dosimeter`, `room acoustics spl meter`

## Design Archetype & Visual Identity
Braun / Teenage Engineering Precision Acoustic Instrument — matte anodized charcoal (#121417) / studio drafting-paper (#F2F3F5) surfaces, safety-orange VU needle (#FF5500) & phosphor-amber FFT grid (#F59E0B), JetBrains Mono precision readouts, spring-damped analog VU arc, and threshold haptic detents.

## Native Android Superpower
Quick Settings Tile ('Instant dB Check') + Glance Widget ('Last Session Peak / LAeq') + Foreground Notification live dB readout during long acoustic logging.

## Core Hardware / Algorithmic Engine
Pure-Kotlin AudioRecord PCM 16-bit capture (44.1kHz) + Radix-2 FFT + IEC 61672 A/C/Z frequency-weighting filter bank + LAeq/LMax/LMin/L90 statistical engine + microphone gain calibration offset + deterministic simulated signal mode for emulator/CI testing.

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Real-time calibrated A, C, and Z-weighted dB SPL meter with analog VU arc + live scrolling waveform
- Live 1/3-octave RTA frequency spectrum analyzer (31.5Hz–16kHz) with peak-hold markers
- LAeq (equivalent continuous level), Min, Max, and OSHA/NIOSH safe-exposure time indicator
- Custom microphone calibration offset (+/- 15 dB) and zero ads or forced subscriptions
- Quick Settings Tile for instant ambient noise checks

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Long-Duration Acoustic Session & Incident Logger (Room DB timestamped dB timeline + peak event markers, zero raw audio stored by default for privacy)
- Room Acoustic RT60 Clap-Decay & Standing-Wave Resonance Peak Finder for home studios & hi-fi setup
- Custom dB Threshold Alert Triggers with haptic/visual exceedance counters
- Signed Acoustic Incident Report Export (PDF chart + CSV time-series with calibration & weighting metadata)

## Required Maestro E2E Flows
- `.maestro/launch-and-meter-weighting.yaml`
- `.maestro/rta-spectrum-and-calibration.yaml`
- `.maestro/pro-preview-and-session-log.yaml`
