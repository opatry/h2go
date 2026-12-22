#!/usr/bin/env bash
# Captures what the store screenshots are made of, in every store language, into tools/store/build/raw.
#
#   ANDROID_SERIAL=emulator-5554 tools/store/capture.sh           # everything
#   ANDROID_SERIAL=emulator-5554 tools/store/capture.sh widgets   # only some parts: screens, widgets
#
# "screens" installs the debug build and clears its data on that device, so the serial is always explicit.
# "widgets" renders the real widget with an instrumented test, whatever the home screen and size of the device.
# APK=<path> captures the screens of an existing build instead of building one. Needs Android 13 or later
# (per-app languages).

set -euo pipefail

: "${ANDROID_SERIAL:?set ANDROID_SERIAL to the device to use: its H2Go debug data will be cleared}"
export ANDROID_SERIAL

here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
root=$(cd "${here}/../.." && pwd)
package="net.opatry.h2go.debug"
apk=${APK:-"${root}/h2go-app/build/outputs/apk/debug/h2go-app-debug.apk"}
locales=("en-US" "fr-FR")

[ $# -gt 0 ] || set -- screens widgets
for part in "$@"; do
  case "${part}" in
    screens | widgets) ;;
    *) echo "unknown part \"${part}\", expected: screens, widgets" >&2; exit 1 ;;
  esac
done

sdk=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
[ "${sdk}" -ge 33 ] || { echo "Android 13 (API 33) or later is needed, this device has API ${sdk}" >&2; exit 1; }

gestures="com.android.internal.systemui.navbar.gestural"
had_gestures=0
screen=""
texts=""

# Waits for a screen with other texts than the last one. uiautomator itself waits until the screen is still.
function wait_for_new_screen {
  local previous=${texts}
  for _ in $(seq 1 10); do
    screen=$(adb exec-out uiautomator dump /dev/tty 2>/dev/null || true)
    texts=$(grep -F "package=\"${package}\"" <<< "${screen}" | grep -o 'text="[^"]\{1,\}"' || true)
    [ -n "${texts}" ] && [ "${texts}" != "${previous}" ] && return 0
    sleep 0.5
  done
  echo "the next screen never came" >&2
  exit 1
}

# Every onboarding step moves on with its lowest button: finding it by position works in any language and screen size.
function tap_lowest_button {
  local point
  point=$(python3 -c '
import re, sys
bounds = [tuple(map(int, b)) for b in re.findall(r"clickable=\"true\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", sys.stdin.read())]
x0, y0, x1, y1 = max(bounds, key=lambda b: b[3])
print((x0 + x1) // 2, (y0 + y1) // 2)' <<< "${screen}")
  # shellcheck disable=SC2086
  adb shell input tap ${point}
}

function restore_device {
  "${root}/fastlane/prepare_store_screenshots.sh" false >/dev/null
  adb shell cmd statusbar send-disable-flag none
  [ "${had_gestures}" -gt 0 ] || adb shell cmd overlay disable "${gestures}"
}

function capture_screens {
  if [ -z "${APK:-}" ]; then
    (cd "${root}" && ./gradlew :h2go-app:assembleDebug --console=plain -q)
  fi
  adb install -r "${apk}" >/dev/null

  had_gestures=$(adb shell cmd overlay list | grep -cF "[x] ${gestures}" || true)

  trap restore_device EXIT
  "${root}/fastlane/prepare_store_screenshots.sh" true >/dev/null
  # System notifications stay visible in demo mode.
  adb shell cmd statusbar send-disable-flag notification-icons
  adb shell cmd overlay enable "${gestures}"

  local locale raw
  for locale in "${locales[@]}"; do
    raw="${here}/build/raw/${locale}"
    mkdir -p "${raw}"
    adb shell pm clear "${package}" >/dev/null
    adb shell cmd locale set-app-locales "${package}" --locales "${locale}"
    adb shell am start -W -n "${package}/net.opatry.h2go.app.MainActivity" >/dev/null
    wait_for_new_screen
    adb exec-out screencap -p > "${raw}/welcome.png"
    tap_lowest_button
    wait_for_new_screen
    adb exec-out screencap -p > "${raw}/preferences.png"
    echo "captured ${locale}"
  done
}

function capture_widgets {
  local tests="${package}.test" locale raw output
  (cd "${root}" && ./gradlew :h2go-app:assembleDebug :h2go-app:assembleDebugAndroidTest --console=plain -q)
  adb install -r "${root}/h2go-app/build/outputs/apk/debug/h2go-app-debug.apk" >/dev/null
  adb install -r -t "${root}/h2go-app/build/outputs/apk/androidTest/debug/h2go-app-debug-androidTest.apk" >/dev/null
  # am instrument succeeds even when the test fails: only its report tells.
  output=$(adb shell am instrument -w -e storeCapture true \
    -e class net.opatry.h2go.app.widget.StoreWidgetCaptureTest "${tests}/androidx.test.runner.AndroidJUnitRunner")
  adb uninstall "${tests}" >/dev/null
  grep -q "^OK (1 test)" <<< "${output}" || { echo "${output}" >&2; exit 1; }
  for locale in "${locales[@]}"; do
    raw="${here}/build/raw/${locale}"
    mkdir -p "${raw}"
    adb exec-out run-as "${package}" tar -cf - -C "files/store/${locale}" . | tar -xf - -C "${raw}"
    echo "rendered ${locale} widgets"
  done
  adb shell run-as "${package}" rm -r files/store
}

for part in "$@"; do "capture_${part}"; done
