#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
test_dir="$(mktemp -d "${TMPDIR:-/tmp}/room-adb-tests.XXXXXX")"
trap 'rm -rf "$test_dir"' EXIT
src="$root/launcher/app/src/main/java/com/room/tv"
javac -encoding UTF-8 -d "$test_dir/classes" "$src/RoomAdbClient.java" "$src/RoomAdbIdentity.java" "$root/launcher/app/src/test/java/com/room/tv/RoomAdbTestMain.java"
java -cp "$test_dir/classes" com.room.tv.RoomAdbTestMain
