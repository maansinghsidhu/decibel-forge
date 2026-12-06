# DecibelForge — Deep QA Button, Feature & 13-Language Visual Audit Report

**App**: DecibelForge (`io.appfactory.decibelforge` FOSS / `com.decibelforge` Play)  
**Branch / PR**: `feat/deep-qa-button-i18n-audit` → PR #7 (`https://github.com/maansinghsidhu/decibel-forge/pull/7`)  
**Verified CI Run**: `https://github.com/maansinghsidhu/decibel-forge/actions/runs/47628074548` (**100% Green** — Stage 1: `3m21s`, Stage 2: `18m56s`)  
**Emulator Environment**: GitHub Actions KVM API 33 (`pixel_6`, `google_apis`, `x86_64`) + Maestro E2E (`5/5` flows passed, `0` failures in `640.65s`)

---

## 1. Executive Summary

- **Zero Stubs / Zero Fake-Green Tests**: Audited all domain, data, platform, and Compose UI tests (`testFossDebugUnitTest`, `testPlayDebugUnitTest`, `spotlessCheck`, `detekt`, `lintFossDebug`), dual-flavor R8 release builds (`assembleFossRelease`, `assemblePlayRelease`), FOSS binary purity (`aapt2` + `dexdump` confirming zero `INTERNET` permission and zero GMS/Firebase/Billing classes), and 5 real-APK Maestro E2E flows on KVM API 33.
- **33 Button/Feature Screenshots Verified**: Inspected `buttons_contact_sheet.png` and all 33 individual PNGs in `maestro-artifacts/buttons/`.
- **26 Locale Screenshots Verified Across All 13 Languages**: Inspected `i18n_contact_sheet.png` and all 26 individual PNGs (`<locale>_01_home.png` + `<locale>_02_settings.png`) with zero `FATAL EXCEPTION` crashes in `adb logcat`.

---

## 2. Bugs & Visual Defects Found and Fixed During Audit

| # | Area | Defect Found | Root Cause & Fix | Verification |
|---|---|---|---|---|
| 1 | `LogsViewModel` | Switching sessions or deleting a session left the previous session's `Verified ... SHA256` export badge visible and suppressed the `"Session deleted"` banner. | Cleared `lastExport` (and `statusMessage` on switch) in `selectSession` and `deleteSession`. | `AppRootUiTest` + `21_logs_session_deleted.png` |
| 2 | `RoomAcousticsAnalyzer` & `RoomAcousticsScreen` | `resolveRt60` returned a hardcoded `0.35f` (`"Controlled Studio / Desk"`) when `t20Sec` and `t30Sec` found no decay slope (e.g., flat ambient noise during Live Mic Capture). | Returned `0f` when no valid decay slope exists, classified `rt60 <= 0f` as `"Insufficient Decay Samples"`, and updated `localizedRoomCharacter`. | `RoomAcousticsAndExportTest` + `26_room_rt60_live_capture.png` |
| 3 | `RoomAcousticsScreen` | Room preset chips (`Vocal Booth`, `Studio`, `Living Room`) hardcoded `selected = false` and never highlighted the active preset. | Added `matchesPreset(...)` check against `state.dimensions` so tapping a preset highlights it. | `23_room_preset_booth.png` |
| 4 | `AnalogVuGaugeCanvas` | Needle pivot hub overlapped the decimal point of the `displayLarge` dBA readout (`60:7`). | Increased gauge height to `252.dp` and shifted arc/hub center upward (`0.54f`), separating hub cleanly above the numeric readout. | Visually verified across all 13 `*_01_home.png` screenshots |
| 5 | `AuthViewModel` & `strings.xml` | 3 fallback auth error strings (`Unable to complete Google sign-in.`, `Authentication failed...`, `Could not send password reset email.`) were hardcoded in English. | Added `auth_error_google_signin`, `auth_error_auth_failed`, `auth_error_reset_send` across all 13 `strings.xml` files and wired `errorMessageRes`. | `validate_i18n.py` + `LocalizationTest` |
| 6 | Compose Dialogs & Maestro | `AlertDialog` renders in a separate `Dialog` window outside `Scaffold`, hiding `testTag` resource IDs from Maestro UIAutomator. | Added `Modifier.semantics { testTagsAsResourceId = true }` to `ProPreviewPromptDialog`, `LegalDocumentDialog`, `LanguagePickerDialog`, `AccountDialogs`, and `ForgotPasswordDialog`. | Maestro `01`, `03`, `05` all passed |
| 7 | German (`de`) & Long Romance Locales (`es`, `pt-BR`, `fr`) | Visual audit of initial i18n screenshots showed `Protokol...` / `Einstell...` clipping in `de` bottom bar, `Lokale Sicherung exportieren (JS...` clipping, and `AJUSTES DEL INSTRUMEN...` clipping in `es` / `pt-BR`. | Shortened `de` nav labels (`Verlauf`, `Optionen`) and `settings_foss_export` (`Lokales Backup exportieren (JSON)`), and allowed `maxLines = 2` on screen headers, subtitles, and FOSS backup button. | Re-inspected `de_01_home.png`, `de_02_settings.png`, `es_02_settings.png`, `pt-BR_02_settings.png`, `fr_01_home.png` |

---

## 3. Button & Feature Verification Matrix (Maestro E2E Screenshots)

| Screenshot | Flow / Controls Exercised | Observed Functional Result |
|---|---|---|
| `01_meter_launch_dba.png` | Cold launch (`clearState: true`) | `DecibelForge` header, `27.7 dBA`, `FAST (125MS)`, `dBA` active, `FREE TIER` pill |
| `02_meter_weighting_dbz.png` | `weighting_C` → `weighting_Z` | Unit label & live readout switched to `dBC` then `30.3 dBZ` |
| `03_meter_time_impulse.png` | `time_weighting_SLOW` → `time_weighting_IMPULSE` | Time constant badge updated to `IMPULSE (35MS)` |
| `04_meter_source_lab.png` | `time_weighting_FAST` + `quick_source_toggle` + `reset_stats_btn` | Switched to `LAB` (`CAL +0.0 dB • LAB SIGNAL GEN`, `60.2 dBA`) & reset stats |
| `05_meter_pro_gate_dialog.png` | `toggle_logging_btn` (Free tier) | Opened `ProPreviewPromptDialog` (`Close` & `View Pro Plans`) |
| `06_meter_exposure_scale.png` | `toggle_reference_scale_btn` | Expanded 20–120 dBA NIOSH/OSHA reference scale (`Hide Scale` shown) |
| `07_meter_to_rta.png` | `meter_open_rta_btn` | Navigated directly to `1/3-OCTAVE RTA` tab |
| `08_rta_initial.png` | `nav_rta` | 28-band RTA canvas rendered, `+0.0 dB` calibration offset |
| `09_rta_band_inspected.png` | `rta_weighting_C` + tap on `rta_canvas` | Selected `800 Hz` band (`800 Hz: 10.0 dB (Peak 25.0)`) |
| `10_rta_cal_plus.png` | `clear_peaks_btn` + `cal_plus_btn` (×2) | Offset incremented `+0.0 dB` → `+0.5 dB` → `+1.0 dB` |
| `11_rta_profile_concert.png` | `cal_minus_btn`, `cal_reset_btn`, `profile_CONCERT_PEAK` | Offset zeroed; `Live Venue (~98 dBA)` rendered `96.6 dBA / 98.4 dBC / 98.7 dBZ` |
| `12_rta_profile_office.png` | `profile_CALIBRATION_TONE_1KHZ`, `profile_QUIET_STUDIO`, `source_mic_btn`, `source_simulated_btn`, `profile_OFFICE_CONVERSATION` | All 6 Lab profiles + Mic/Lab toggles switched cleanly (`60.5 dBA`) |
| `13_logs_free_export_gate.png` | `nav_logs` + `export_csv_btn` (Free tier) | Opened `Signed Acoustic Report Export` Pro gate dialog |
| `14_meter_logging_active.png` | Pro unlocked (`plan_YEARLY`) → `toggle_logging_btn` | Red `Stop & Save (1s)` button + live exceedance/timeline indicator |
| `15_meter_log_saved.png` | `toggle_logging_btn` (Stop & Save) | Saved `'Field Acoustic Log'` to Room DB with green confirmation notice |
| `16_logs_pro_new_session.png` | `nav_logs` | New `Field Acoustic Log` visible at top of Logs list |
| `17_logs_export_csv.png` | `export_csv_btn` | Generated CSV + `Verified decibelforge_sess-*.csv` + SHA-256 badge |
| `18_logs_export_json.png` | `export_json_btn` | Generated signed JSON (`Verified decibelforge_sess-*.json`) |
| `19_logs_export_pdf.png` | `export_pdf_btn` | Generated multi-section PDF (`Verified decibelforge_sess-*.pdf`) |
| `20_logs_export_share_sheet.png` | `export_share_btn` | Launched real Android `ACTION_SEND` chooser for the PDF |
| `21_logs_session_deleted.png` | `session_card_1` + `delete_session_btn` | Cleared export badge, deleted session, displayed `Session deleted` banner |
| `22_room_free_locked.png` | `nav_room` (Free tier) | Displayed dimensions, presets, Pro lock card, and RT60 benchmarks |
| `23_room_preset_booth.png` | `room_preset_booth` | Highlighted `Vocal Booth` chip, set `2.4 × 2.0 × 2.3`, computed `L1 71.5 Hz` |
| `24_room_custom_dimensions.png` | `room_preset_living`, `room_preset_studio`, `room_length_input` (`7.0`) | Updated axial modes live (`L1 24.5 Hz`) |
| `25_room_rt60_clap_result.png` | Pro unlock (`plan_LIFETIME`) → `run_rt60_test_btn` | Computed `RT60 0.46s`, `T20 0.46s`, `R² 1.00`, decay curve & axial modes |
| `26_room_rt60_live_capture.png` | `run_live_clap_btn` | Captured 25 live frames; reported `0.00s` & `Insufficient Decay Samples` |
| `27_settings_free.png` | `nav_settings` | `Free Tier Active`, FOSS privacy guarantee, `foss_local_backup_btn` verified |
| `28_subscription_plans.png` | `open_subscription_btn` + `plan_MONTHLY`/`YEARLY`/`LIFETIME` + `subscription_restore_btn` + Terms/Privacy dialogs | Selected all 3 plans, tested Restore status & Legal dialogs |
| `29_subscription_pro_active.png` | `subscription_upgrade_btn` | Unlocked `DecibelForge Pro Active` (`Lifetime`) |
| `30_settings_threshold.png` | `threshold_plus_btn` (`90 dB`) → `threshold_minus_btn` (`85 dB`) + `threshold_haptics_switch` | Threshold adjusted & persisted; haptics switch toggled |
| `31_settings_theme_light.png` | `theme_LIGHT` | Switched live to `Drafting Paper` light palette |
| `32_settings_language_picker.png` | `theme_SYSTEM`, `theme_DARK`, `dynamic_color_switch`, `peak_hold_switch`, `language_section_card` | Opened 14-option (`System Default` + 13 locales) picker cleanly |
| `33_settings_pro_preview_off.png` | `export_local_backup_btn`, `clear_cache_btn` → `confirm_clear_cache_btn`, Privacy/Terms/Share/Licenses, `developer_section_toggle`, `pro_preview_switch` | Verified backup & cache purge, legal dialogs, dynamic color, and Pro → Free downgrade |

*(Play-flavor optional `AuthScreen`, Sign-In/Sign-Up/Reset, Cloud Sync, Logout, and 2-step + Re-auth Account Deletion are verified by `AppRootUiTest` and `AccountAuthAndSubscriptionTest` under `testPlayDebugUnitTest` and `testFossDebugUnitTest`.)*

---

## 4. 13-Language Real Emulator Visual Verification

All 13 locales passed `scripts/validate_i18n.py`, `LocalizationTest`, and the KVM API 33 `cmd locale set-app-locales` sweep with zero crashes and zero untranslated UI chrome:

| Locale | Language | Screenshots Inspected | RTL / Typography / Overflow Verdict |
|---|---|---|---|
| `en` | English | `en_01_home.png`, `en_02_settings.png` | Pass — Baseline Darkroom layout crisp, zero clipping |
| `es` | Español | `es_01_home.png`, `es_02_settings.png` | Pass — `AJUSTES DEL INSTRUMENTO` wraps cleanly on 2 lines; nav `Medidor \| RTA \| Registros \| Sala \| Ajustes` |
| `pt-BR` | Português (Brasil) | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | Pass — `AJUSTES DO INSTRUMENTO` wraps cleanly; zero overflow |
| `fr` | Français | `fr_01_home.png`, `fr_02_settings.png` | Pass — `Sonomètre \| RTA \| Journaux \| Pièce \| Réglages` clean, zero truncation |
| `de` | Deutsch | `de_01_home.png`, `de_02_settings.png` | Pass — `Pegel \| RTA \| Verlauf \| Raum \| Optionen` & `Lokales Backup exportieren (JSON)` fit cleanly |
| `it` | Italiano | `it_01_home.png`, `it_02_settings.png` | Pass — `Fonometro \| RTA \| Registri \| Stanza \| Config` crisp, zero overlap |
| `ja` | 日本語 | `ja_01_home.png`, `ja_02_settings.png` | Pass — Crisp Japanese glyphs, zero clipping |
| `ko` | 한국어 | `ko_01_home.png`, `ko_02_settings.png` | Pass — Crisp Hangul glyphs, zero clipping |
| `zh-CN` | 简体中文 | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | Pass — Crisp Simplified Chinese glyphs, zero clipping |
| `hi` | हिन्दी | `hi_01_home.png`, `hi_02_settings.png` | Pass — Clean Devanagari rendering with proper line height |
| `id` | Bahasa Indonesia | `id_01_home.png`, `id_02_settings.png` | Pass — `Meter \| RTA \| Log \| Ruangan \| Setelan` clean (`values-in` resolved via `id`) |
| `tr` | Türkçe | `tr_01_home.png`, `tr_02_settings.png` | Pass — `Ölçer \| RTA \| Kayıtlar \| Oda \| Ayarlar` clean, diacritics crisp |
| `ar` | العربية (RTL) | `ar_01_home.png`, `ar_02_settings.png` | Pass — Full RTL mirroring (`المقياس` right-most, badges/switches/sliders mirrored, numeric `dBA` kept LTR) |
