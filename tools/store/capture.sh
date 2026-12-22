#!/usr/bin/env bash
# Renders what the store screenshots are made of, in every store language, into tools/store/build/raw.
#
#   ANDROID_SERIAL=emulator-5554 tools/store/capture.sh           # everything
#   ANDROID_SERIAL=emulator-5554 tools/store/capture.sh widgets   # only some parts: screens, widgets
#
# Instrumented tests render the real screens and the real widget with chosen content, whatever the size, the language
# and the home screen of the device. The data of the app is kept.

set -euo pipefail

: "${ANDROID_SERIAL:?set ANDROID_SERIAL to the device to use}"
export ANDROID_SERIAL

here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
root=$(cd "${here}/../.." && pwd)
locales=("en-US" "fr-FR")

[ $# -gt 0 ] || set -- screens widgets
tasks=()
for part in "$@"; do
  case "${part}" in
    screens) tasks+=(:tracking:assembleDebugAndroidTest) ;;
    widgets) tasks+=(:h2go-app:assembleDebug :h2go-app:assembleDebugAndroidTest) ;;
    *) echo "unknown part \"${part}\", expected: screens, widgets" >&2; exit 1 ;;
  esac
done

# Runs a test class, then collects the images it wrote in the private files of the package it tests.
function render {
  local test_class=$1 test_package=$2 package=$3 locale raw output
  # am instrument succeeds even when the test fails: only its report tells.
  output=$(adb shell am instrument -w -e storeCapture true -e class "${test_class}" \
    "${test_package}/androidx.test.runner.AndroidJUnitRunner")
  grep -q "^OK (" <<< "${output}" || { echo "${output}" >&2; exit 1; }
  for locale in "${locales[@]}"; do
    raw="${here}/build/raw/${locale}"
    mkdir -p "${raw}"
    adb exec-out run-as "${package}" tar -cf - -C "files/store/${locale}" . | tar -xf - -C "${raw}"
  done
  adb shell run-as "${package}" rm -r files/store
  adb uninstall "${test_package}" >/dev/null
}

function capture_screens {
  local tests="net.opatry.h2go.tracking.test"
  adb install -r -t "${root}/tracking/build/outputs/apk/androidTest/debug/tracking-debug-androidTest.apk" >/dev/null
  # The test package of a library holds the library itself.
  render net.opatry.h2go.tracking.ui.StoreScreenCaptureTest "${tests}" "${tests}"
}

function capture_widgets {
  local package="net.opatry.h2go.debug"
  adb install -r "${root}/h2go-app/build/outputs/apk/debug/h2go-app-debug.apk" >/dev/null
  adb install -r -t "${root}/h2go-app/build/outputs/apk/androidTest/debug/h2go-app-debug-androidTest.apk" >/dev/null
  render net.opatry.h2go.app.widget.StoreWidgetCaptureTest "${package}.test" "${package}"
}

(cd "${root}" && ./gradlew "${tasks[@]}" --console=plain -q)
for part in "$@"; do
  "capture_${part}"
  echo "rendered ${part}"
done
