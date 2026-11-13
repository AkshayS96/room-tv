#!/usr/bin/env bash
set -euo pipefail
project_root="$(cd "$(dirname "$0")/.." && pwd)"
# The default public origin comes from web/site.json; the environment can override it.
: "${ROOM_RELEASE_ASSET_BASE_URL:?Set the public HTTPS R2/CDN releases base}"
: "${ROOM_SIGNING_KEYSTORE:?Set the distribution keystore path}"
: "${ROOM_SIGNING_ALIAS:?Set the signing alias}"
: "${ROOM_SIGNING_STORE_PASSWORD:?Set the keystore password}"
: "${ROOM_SIGNING_KEY_PASSWORD:?Set the key password}"
python3 "$project_root/scripts/check-source.py"
npm --prefix "$project_root/web" run build:tv
cd "$project_root/launcher"
./gradlew --no-daemon --no-configuration-cache testReleaseUnitTest lintRelease assembleRelease bundleRelease
python3 "$project_root/scripts/prepare-release.py" app/build/outputs/apk/release/app-release.apk --asset-base "$ROOM_RELEASE_ASSET_BASE_URL"
printf 'Play bundle prepared: %s\n' "$project_root/launcher/app/build/outputs/bundle/release/app-release.aab"
