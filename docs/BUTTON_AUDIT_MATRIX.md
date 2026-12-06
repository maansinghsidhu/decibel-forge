# DecibelForge — Complete Button, Feature & Screen Audit Matrix

**App**: DecibelForge (`io.appfactory.decibelforge` FOSS / `com.decibelforge` Play)  
**Audit Date**: 2026-12-06  
**Scope**: 100% of screens, navigation controls, buttons, toggles, chips, sliders, text inputs, dialogs, and native Android superpowers.

---

## 1. Top-Level Navigation & Native Android Superpowers

| ID | Surface / Control | Test Tag / Trigger | Expected Real Function | Code Status |
|---|---|---|---|---|
| N01 | Bottom Bar / Rail: Meter tab | `nav_meter` | Navigates to `DecibelRoute.METER` preserving state | Wired & Verified |
| N02 | Bottom Bar / Rail: RTA tab | `nav_rta` | Navigates to `DecibelRoute.RTA` preserving state | Wired & Verified |
| N03 | Bottom Bar / Rail: Logs tab | `nav_logs` | Navigates to `DecibelRoute.LOGS` preserving state | Wired & Verified |
| N04 | Bottom Bar / Rail: Room tab | `nav_room` | Navigates to `DecibelRoute.ROOM` preserving state | Wired & Verified |
| N05 | Bottom Bar / Rail: Setup tab | `nav_settings` | Navigates to `DecibelRoute.SETTINGS` preserving state | Wired & Verified |
| N06 | Glance Home Widget | `DecibelGlanceWidget` | Displays live/latest LAeq, peak, cal offset; tap opens `MainActivity` | Wired & Verified |
| N07 | Quick Settings Tile | `QuickMeterTileService` | Shows tile subtitle `LAeq / Peak`; tap opens `MainActivity` on `meter` route | Wired & Verified |
| N08 | App Shortcuts (`shortcuts.xml`) | `shortcut_meter`, `shortcut_rta`, `shortcut_room` | Deep-links into Meter, RTA, or Room tab via `decibelforge.route` extra | Wired & Verified |
| N09 | Foreground Logger Notification | `AcousticLoggingService` | Live LAeq/Peak/Alerts notification with `Stop & Save` action intent | Wired & Verified |

---

## 2. Meter Screen (`MeterScreen.kt`)

| ID | Control | Test Tag | Expected Real Function | Code Status |
|---|---|---|---|---|
| M01 | Signal Source Quick Chip | `quick_source_toggle` | Toggles between `MICROPHONE` (`MIC`) and `SIMULATED` (`LAB`) in DataStore | Wired & Verified |
| M02 | Enable Mic Button (Notice Banner) | `grant_mic_btn` | Launches `RECORD_AUDIO` runtime permission dialog & refreshes monitor | Wired & Verified |
| M03 | Frequency Weighting `dBA` | `weighting_A` | Switches IEC 61672 weighting to A-weighted (`dBA`) with haptic & persistence | Wired & Verified |
| M04 | Frequency Weighting `dBC` | `weighting_C` | Switches IEC 61672 weighting to C-weighted (`dBC`) with haptic & persistence | Wired & Verified |
| M05 | Frequency Weighting `dBZ` | `weighting_Z` | Switches IEC 61672 weighting to Z-weighted (`dBZ`) with haptic & persistence | Wired & Verified |
| M06 | Time Weighting `FAST` | `time_weighting_FAST` | Sets 125 ms exponential time constant | Wired & Verified |
| M07 | Time Weighting `SLOW` | `time_weighting_SLOW` | Sets 1.0 s exponential time constant | Wired & Verified |
| M08 | Time Weighting `IMPULSE` | `time_weighting_IMPULSE` | Sets 35 ms rise / 1.5 s decay impulse constant | Wired & Verified |
| M09 | Reset Stats Button | `reset_stats_btn` | Resets `LAeq`, `LMax`, `LMin`, `L90`, exceedance count, and RTA peak holds | Wired & Verified |
| M10 | Log Session / Stop & Save Button | `toggle_logging_btn` | Free: opens `ProPreviewPromptDialog`. Pro: starts/stops live session & saves to Room | Wired & Verified |
| M11 | Pro Prompt: View Pro Plans | `pro_dialog_open_settings` | Dismisses dialog & navigates to `SubscriptionScreen` | Wired & Verified |
| M12 | Pro Prompt: Close | `pro_dialog_close_btn` | Dismisses `ProPreviewPromptDialog` | Tag Added |
| M13 | 1/3 RTA Shortcut Button | `meter_open_rta_btn` | Switches directly to RTA tab | Wired & Verified |
| M14 | dB Scale / Hide Scale Toggle | `toggle_reference_scale_btn` | Expands/collapses the 20–120 dBA NIOSH reference anchor list | Tag Added |

---

## 3. 1/3-Octave RTA & Calibration Screen (`RtaScreen.kt`)

| ID | Control | Test Tag | Expected Real Function | Code Status |
|---|---|---|---|---|
| R01 | Clear Peaks Button | `clear_peaks_btn` | Resets RTA 28-band peak-hold markers to current spectrum levels | Wired & Verified |
| R02 | RTA Weighting Chips (`dBA`/`dBC`/`dBZ`) | `rta_weighting_A/C/Z` | Updates active frequency weighting across Meter & RTA | Tag Added |
| R03 | RTA Spectrum Canvas Band Tap | `rta_canvas` | Selects tapped 1/3-octave band & shows band Hz/level/peak in readout | Tag Added on Readout |
| R04 | Calibration Offset Slider | `calibration_slider` | Adjusts mic offset across `-15.0..+15.0 dB` snapped to `0.5 dB` | Wired & Verified |
| R05 | Calibration `-0.5 dB` Button | `cal_minus_btn` | Decrements calibration offset by `0.5 dB` & persists to DataStore | Wired & Verified |
| R06 | Calibration `Zero` Button | `cal_reset_btn` | Resets calibration offset to `+0.0 dB` & persists | Wired & Verified |
| R07 | Calibration `+0.5 dB` Button | `cal_plus_btn` | Increments calibration offset by `0.5 dB` & persists | Wired & Verified |
| R08 | Signal Input: Live Microphone | `source_mic_btn` | Sets signal source to `MICROPHONE` | Wired & Verified |
| R09 | Signal Input: Lab Signal Gen | `source_simulated_btn` | Sets signal source to `SIMULATED` | Wired & Verified |
| R10 | Lab Profile Chips (6 profiles) | `profile_QUIET_STUDIO`, `profile_OFFICE_CONVERSATION`, `profile_TRAFFIC_STREET`, `profile_CONCERT_PEAK`, `profile_CALIBRATION_TONE_1KHZ`, `profile_IMPULSE_CLAP_DECAY` | Switches to `SIMULATED` and activates acoustic profile (36–98 dBA / 1 kHz 94 dB / Clap) | Wired & Verified |

---

## 4. Acoustic Logs Screen (`LogsScreen.kt`)

| ID | Control | Test Tag | Expected Real Function | Code Status |
|---|---|---|---|---|
| L01 | Session List Row Card | `session_card_<idx>` | Selects session, loads timeline/incidents/metrics in detail card, clears stale export badge | **Fixed** (stale `lastExport` cleared on switch) |
| L02 | Delete Session Button | `delete_session_btn` | Deletes selected session from Room DB, clears export badge, displays deletion banner | **Fixed** (stale `lastExport` cleared on delete) |
| L03 | Export CSV Button | `export_csv_btn` | Free: Pro dialog. Pro: writes SHA-256 signed CSV & shows verified badge | Wired & Verified |
| L04 | Export JSON Button | `export_json_btn` | Free: Pro dialog. Pro: writes SHA-256 signed JSON & shows verified badge | Wired & Verified |
| L05 | Export PDF Button | `export_pdf_btn` | Free: Pro dialog. Pro: writes multi-section PDF via `PdfDocument` & shows verified badge | Wired & Verified |
| L06 | Share Exported Artifact Button | `export_share_btn` | Launches Android `ACTION_SEND` chooser for exported file via `FileProvider` | Tag Added |

---

## 5. Room Acoustics Screen (`RoomAcousticsScreen.kt`)

| ID | Control | Test Tag | Expected Real Function | Code Status |
|---|---|---|---|---|
| RM01 | Room Length Input (`L (m)`) | `room_length_input` | Updates room length & recomputes axial standing-wave modes | Wired & Verified |
| RM02 | Room Width Input (`W (m)`) | `room_width_input` | Updates room width & recomputes axial standing-wave modes | Wired & Verified |
| RM03 | Room Height Input (`H (m)`) | `room_height_input` | Updates room height & recomputes axial standing-wave modes | Wired & Verified |
| RM04 | Preset: Vocal Booth | `room_preset_booth` | Sets `2.4 × 2.0 × 2.3 m`, highlights active chip, recomputes modes | **Fixed** (active chip highlight + tag) |
| RM05 | Preset: Studio | `room_preset_studio` | Sets `4.8 × 3.6 × 2.7 m`, highlights active chip, recomputes modes | **Fixed** (active chip highlight + tag) |
| RM06 | Preset: Living Room | `room_preset_living` | Sets `6.0 × 4.5 × 2.9 m`, highlights active chip, recomputes modes | **Fixed** (active chip highlight + tag) |
| RM07 | Free Tier Unlock Button | `room_pro_unlock_btn` | Navigates to `SubscriptionScreen` | Wired & Verified |
| RM08 | Pro: Clap Impulse Test | `run_rt60_test_btn` | Runs RT60 T20/T30 regression on simulated 0.46s clap decay + matches axial peaks | Wired & Verified |
| RM09 | Pro: Live Mic Capture | `run_live_clap_btn` | Captures 25 live frames (1s) and runs RT60 regression (honestly reports `0.00s` / Insufficient Decay if no impulse) | **Fixed** (`resolveRt60` no longer fakes `0.35s` on flat audio) |

---

## 6. Instrument Setup / Settings Screen (`SettingsScreen.kt` & Dialogs)

| ID | Control | Test Tag | Expected Real Function | Code Status |
|---|---|---|---|---|
| S01 | Status Banner Dismiss | `settings_status_dismiss_btn` | Clears transient status banner | Tag Added |
| S02 | FOSS Export Local Backup | `foss_local_backup_btn` | Writes `decibelforge_backup.json` & opens share chooser | Wired & Verified |
| S03 | Play: Sign In / Create Account | `account_auth_btn` | Navigates to `AuthScreen` | Wired & Verified |
| S04 | Play: Sync Now | `sync_now_btn` | Syncs sessions & prefs to Firestore | Wired & Verified |
| S05 | Play: Log Out + Confirm | `logout_btn` / `confirm_logout_btn` | Signs out & resets local sync metadata | Wired & Verified |
| S06 | Play: Delete Account Flow | `delete_account_btn` / `delete_step1_continue_btn` / `delete_step2_confirm_btn` / `reauth_confirm_btn` | 2-step + re-auth account & cloud data deletion | Wired & Verified |
| S07 | Play: Account Portal Links | `account_privacy_portal_btn`, `account_delete_portal_btn` | Opens privacy policy / delete-account web URLs | Wired & Verified |
| S08 | Upgrade & Compare / Manage Plan | `open_subscription_btn` | Navigates to `SubscriptionScreen` | Wired & Verified |
| S09 | Threshold Slider | `threshold_slider` | Sets alert threshold `40–125 dB` | Wired & Verified |
| S10 | Threshold `-5 dB` / `+5 dB` | `threshold_minus_btn` / `threshold_plus_btn` | Adjusts threshold by ±5 dB & persists | Wired & Verified |
| S11 | Threshold Haptics Switch | `threshold_haptics_switch` | Toggles tactile warning on exceedance | Tag Added |
| S12 | Theme Chips (`DARK`/`LIGHT`/`SYSTEM`) | `theme_DARK`, `theme_LIGHT`, `theme_SYSTEM` | Switches Material 3 theme immediately & persists | Wired & Verified |
| S13 | Dynamic Color Switch | `dynamic_color_switch` | Toggles Material You wallpaper colors & persists | Wired & Verified |
| S14 | Peak-Hold Markers Switch | `peak_hold_switch` | Toggles RTA spectrum peak-hold bars & persists | Tag Added |
| S15 | Language Picker Card & Options | `language_section_card`, `locale_option_<tag>`, `language_picker_cancel_btn` | Opens 13-language dialog; applies per-app locale via `LocaleManager` | Tag Added |
| S16 | Local Backup Button | `export_local_backup_btn` | Writes `decibelforge_backup.json` & launches share sheet | Wired & Verified |
| S17 | Clear Cache + Confirm | `clear_cache_btn` / `confirm_clear_cache_btn` | Deletes cached files in `exports/` & `cacheDir`, preserves DB sessions | Wired & Verified |
| S18 | Privacy Policy / Terms / Licenses | `privacy_policy_btn`, `terms_of_service_btn`, `about_licenses_btn`, `legal_close_btn` | Opens localized legal document dialog & external links | Tag Added |
| S19 | Star / Share / Report Buttons | `about_star_btn`, `about_share_btn`, `about_feedback_btn` | Opens repo/Play listing, system share sheet, or issue/feedback intent | Tag Added |
| S20 | Developer Preview Accordion & Switch | `developer_section_toggle`, `pro_preview_switch` | Expands Dev Tools (Debug or FOSS) & toggles Free ↔ Pro preview tier | Wired & Verified |

---

## 7. Subscription & Auth Sub-Screens

| ID | Control | Test Tag | Expected Real Function | Code Status |
|---|---|---|---|---|
| SUB01 | Back Button | `subscription_back_btn` | Clears transient subscription msg & pops back stack | Wired & Verified |
| SUB02 | Plan Cards (`MONTHLY`/`YEARLY`/`LIFETIME`) | `plan_MONTHLY`, `plan_YEARLY`, `plan_LIFETIME` | Selects Pro plan option | Wired & Verified |
| SUB03 | Unlock / Upgrade Button | `subscription_upgrade_btn` | Activates Pro tier & shows confirmation message | Wired & Verified |
| SUB04 | Restore Button | `subscription_restore_btn` | Refreshes entitlements & displays status message | Wired & Verified |
| SUB05 | Manage Plan (Play) | `subscription_manage_btn` | Opens Google Play subscriptions URL | Wired & Verified |
| SUB06 | Terms / Privacy Links | `subscription_terms_btn`, `subscription_privacy_btn` | Opens `LegalDocumentDialog` | Tag Added |
| AU01 | Auth Back / Continue Offline | `auth_back_btn`, `auth_continue_offline_btn` | Pops back to Settings without mandatory sign-in | Wired & Verified |
| AU02 | Google Sign-In Button | `auth_google_btn` | Launches Credential Manager Google OAuth (Play) | Wired & Verified |
| AU03 | Auth Mode Toggle | `auth_mode_SIGN_IN`, `auth_mode_CREATE_ACCOUNT` | Switches between Sign In & Create Account fields | Wired & Verified |
| AU04 | Email / Password / Name Inputs + Visibility | `auth_name_input`, `auth_email_input`, `auth_password_input`, `auth_toggle_password_visibility` | Validates inputs & toggles password mask | **Fixed** (localized fallback error strings) |
| AU05 | Forgot Password + Reset Dialog | `auth_forgot_password_btn`, `reset_password_email_input`, `reset_password_confirm_btn` | Sends Firebase password reset email | Wired & Verified |
| AU06 | Email Auth Submit | `auth_submit_btn` | Signs in or creates account & pops back on success | Wired & Verified |
