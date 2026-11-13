#!/usr/bin/env bash
set -euo pipefail
project_root="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$project_root/artifacts"
npm --prefix "$project_root/web" run build:tv
cd "$project_root/launcher"
if [ -n "${GRADLE_BIN:-}" ]; then
  "$GRADLE_BIN" --no-daemon testDebugUnitTest lintDebug assembleDebug
else
  ./gradlew --no-daemon testDebugUnitTest lintDebug assembleDebug
fi
cp app/build/outputs/apk/debug/app-debug.apk "$project_root/artifacts/room-preview.apk"
printf 'Preview APK: %s\n' "$project_root/artifacts/room-preview.apk"
