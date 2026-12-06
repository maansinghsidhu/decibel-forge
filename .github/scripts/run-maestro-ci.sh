#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.decibelforge"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
"$HOME/.maestro/bin/maestro" --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: No fossDebug APK found."
  exit 1
fi
echo "Installing $APK (package: $APP_ID)..."
adb shell settings put global hide_error_dialogs 1 || true
adb shell settings put global anr_show_background 0 || true
adb install -r -g "$APK"

# Verify installed package ID matches APP_ID
if ! adb shell pm list packages | grep -q "package:${APP_ID}$"; then
  echo "ERROR: Expected package $APP_ID is not installed on emulator!"
  adb shell pm list packages | grep decibel || true
  exit 1
fi

# Let cold-booted launcher settle and clear any boot-time ANR dialogs before Maestro starts
sleep 5
adb shell am force-stop com.google.android.apps.nexuslauncher || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 -name '*.yaml' -o -name '*.yml')" ]; then
  "$HOME/.maestro/bin/maestro" test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found."
  MAESTRO_EXIT=1
fi

echo "Collecting Maestro button screenshots..."
find . "$HOME/.maestro" -type f -name '[0-9][0-9]_*.png' ! -path './maestro-artifacts/buttons/*' -exec cp -f {} maestro-artifacts/buttons/ \; || true
if [ -z "$(find maestro-artifacts/buttons -maxdepth 1 -name '*.png')" ]; then
  echo "Fallback: collecting any Maestro PNGs..."
  find . "$HOME/.maestro" -type f -name '*.png' ! -path './maestro-artifacts/i18n/*' ! -path './maestro-artifacts/buttons/*' ! -path './app/*' -exec cp -f {} maestro-artifacts/buttons/ \; || true
fi
ls -la maestro-artifacts/buttons/ || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

echo "=================================================="
echo "Running 13-language real emulator screenshot sweep"
echo "=================================================="
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
CRASH_FOUND=0

for LOCALE in "${LOCALES[@]}"; do
  echo "--- Locale: $LOCALE ---"
  adb logcat -c || true
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  sleep 1
  adb shell am start -W -n "$APP_ID/.MainActivity"
  sleep 3
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  adb shell am start -W -n "$APP_ID/.MainActivity" --es decibelforge.route settings
  sleep 2
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected for locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    CRASH_FOUND=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

echo "Generating contact sheets with Pillow..."
python3 - <<'PY'
import glob
import math
import os
from PIL import Image, ImageDraw, ImageFont

def make_contact_sheet(pattern: str, out_path: str, cols: int = 4, thumb_w: int = 360) -> None:
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No images matched {pattern}; skipping {out_path}")
        return
    sample = Image.open(files[0])
    aspect = sample.height / sample.width
    thumb_h = int(thumb_w * aspect)
    header_h = 34
    pad = 14
    rows = math.ceil(len(files) / cols)
    sheet_w = cols * thumb_w + (cols + 1) * pad
    sheet_h = rows * (thumb_h + header_h) + (rows + 1) * pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (18, 20, 23))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, fpath in enumerate(files):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + header_h + pad)
        label = os.path.basename(fpath)
        draw.text((x + 4, y + 8), label, fill=(255, 160, 64), font=font)
        with Image.open(fpath) as im:
            resized = im.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(resized, (x, y + header_h))

    sheet.save(out_path)
    print(f"Saved {out_path} ({len(files)} images, {sheet_w}x{sheet_h})")

make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=4)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4)
PY

if [ "$CRASH_FOUND" -ne 0 ]; then
  echo "ERROR: Crash detected during 13-language sweep."
  exit 1
fi

if [ -z "$(find maestro-artifacts/buttons -maxdepth 1 -name '*.png')" ]; then
  echo "ERROR: No button screenshots found in maestro-artifacts/buttons/."
  exit 1
fi

exit "$MAESTRO_EXIT"
