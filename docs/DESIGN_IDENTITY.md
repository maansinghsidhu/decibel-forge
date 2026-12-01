# Design Identity — DecibelForge

- **Archetype**: **Tactile Instrument** (Braun / Teenage Engineering Precision Acoustic Analyzer)
- **Brand Mood**: Anodized hardware laboratory precision — calm matte surfaces, crisp hairline grids, tactile physical switches, zero decorative bloat, and immediate acoustic telemetry on launch.
- **Primary & Accent Palette (Light / Dark)**:
  - **Darkroom (Default)**: Matte anodized charcoal background (`#121417`), machined slate cards (`#1B1F24` / `#232830`), safety-orange VU needle & primary action (`#FF5500` with `#121417` ink at 6.5:1 contrast), phosphor-amber FFT/RTA bars (`#F59E0B`), calibrated safe-zone emerald (`#22C55E`), and high-legibility silver-white text (`#F1F3F5`).
  - **Studio Drafting Paper (Light)**: Drafting paper canvas (`#F2F3F5`), crisp white instrument plates (`#FFFFFF`), deep safety-orange (`#D94300` with `#FFFFFF` ink at 4.7:1 contrast), warm amber (`#B45309`), and carbon-black telemetry (`#121417`).
  - **Material You Dynamic Color**: Optional toggle in Settings (defaults to `false` so the signature Braun/TE palette remains unmistakable).
- **Typography Pairing**:
  - **Display & Chrome**: Geometric Sans (`FontFamily.SansSerif`, semi-bold uppercase micro-labels with `+0.08em` tracking for hardware bezel legends).
  - **Telemetry & Precision Readouts**: `FontFamily.Monospace` with `fontFeatureSettings = "tnum"` (tabular numerals) across every dB SPL gauge, LAeq/LMax/LMin/L90 readout, Hz frequency label, RT60 seconds, and timer so digits never jitter horizontally at 10–15 Hz updates.
- **Signature Micro-Interaction & Haptics**:
  - Custom Compose `Canvas` **Spring-Damped Analog VU Arc Gauge** (`spring(dampingRatio = 0.65f, stiffness = 240f)`) with graduated IEC dB ticks, safety-orange needle, peak-hold wedge, and threshold arc.
  - Custom `Canvas` **28-Band 1/3-Octave RTA Spectrum Analyzer** (31.5 Hz – 16 kHz) with phosphor-amber bars, peak-hold caps, and interactive band inspection.
  - Tactile haptic detents (`HapticFeedbackType.TextHandleMove` on weighting/calibration adjustments, `HapticFeedbackType.LongPress` on threshold exceedance triggers).
- **Native Android Superpowers**:
  - **Quick Settings Tile (`QuickMeterTileService`)**: "Instant dB Check" tile launching straight into live ambient SPL telemetry.
  - **Jetpack Glance Home Screen Widget (`DecibelGlanceWidget`)**: Displays latest session LAeq, Peak dB, and active calibration offset with 1-tap launch.
  - **Foreground Notification (`AcousticLoggingService`)**: Live LAeq / Peak / Exceedance notification with inline Stop action during Pro long-duration logging.
  - **Static App Shortcuts (`shortcuts.xml`)**: Direct shortcuts to Meter, 1/3-Octave RTA, and Room RT60 Audit.
