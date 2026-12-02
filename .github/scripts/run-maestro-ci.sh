#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
"$HOME/.maestro/bin/maestro" --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb shell settings put global hide_error_dialogs 1 || true
adb shell settings put global anr_show_background 0 || true
adb install -r "$APK"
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
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p io.appfactory.decibelforge -c android.intent.category.LAUNCHER 1
  sleep 4
fi

find . -maxdepth 1 -name '*.png' -exec mv {} maestro-artifacts/ \; || true
adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

exit "$MAESTRO_EXIT"
