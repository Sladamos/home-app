#!/usr/bin/env bash
set -euo pipefail

apk="$1"
package="com.sladamos.homeapp.scanner"

adb install "$apk"
adb shell pm grant "$package" android.permission.CAMERA
adb logcat -c
adb shell monkey -p "$package" -c android.intent.category.LAUNCHER 1
sleep 20
adb logcat -d > smoke-logcat.txt
if grep -q "FATAL EXCEPTION" smoke-logcat.txt; then
  grep -A 30 "FATAL EXCEPTION" smoke-logcat.txt
  echo "::error::The phone app crashed after it opened the camera."
  exit 1
fi
if ! adb shell pidof "$package"; then
  echo "::error::The phone app is not running after it opened the camera."
  exit 1
fi
echo "The phone app runs with the camera open."
