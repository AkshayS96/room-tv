#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
test_dir="$(mktemp -d "${TMPDIR:-/tmp}/room-local-tests.XXXXXX")"
trap 'rm -rf "$test_dir"' EXIT
# org.json is Android-provided in the APK; the standalone JVM test needs its public implementation.
json_jar="${ROOM_JSON_JAR:-$test_dir/json.jar}"
if [ ! -f "$json_jar" ]; then
  curl --fail -L -sS https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$json_jar"
fi
node "$root/web/scripts/local-config-fixtures.mjs" "$test_dir/fixtures.json"
src="$root/launcher/app/src/main/java/com/room/tv"
javac -encoding UTF-8 -cp "$json_jar" -d "$test_dir/classes" "$src/RoomThemeSpec.java" "$src/RoomDiscoveryOrigin.java" "$src/RoomConnectionLink.java" "$src/RoomLocalApi.java" "$src/RoomHttpServer.java" "$root/launcher/app/src/test/java/com/room/tv/RoomLocalApiTestMain.java"
java -cp "$test_dir/classes:$json_jar" com.room.tv.RoomLocalApiTestMain "$test_dir/fixtures.json"

javac -encoding UTF-8 -cp "$json_jar" -d "$test_dir/classes" "$src/RoomThemeSpec.java" "$src/RoomCleanupEngine.java" "$src/RoomCleanupProfiles.java" "$root/launcher/app/src/test/java/com/room/tv/RoomCleanupTestMain.java"
java -cp "$test_dir/classes:$json_jar" com.room.tv.RoomCleanupTestMain

javac -encoding UTF-8 -cp "$json_jar" -d "$test_dir/classes" "$src/RoomThemeSpec.java" "$src/RoomLocalApi.java" "$src/RoomState.java" "$root/launcher/app/src/test/java/com/room/tv/RoomStateTestMain.java"
java -cp "$test_dir/classes:$json_jar" com.room.tv.RoomStateTestMain

javac -encoding UTF-8 -cp "$json_jar" -d "$test_dir/classes" "$src/RoomParents.java" "$root/launcher/app/src/test/java/com/room/tv/RoomParentsTestMain.java"
java -cp "$test_dir/classes:$json_jar" com.room.tv.RoomParentsTestMain

javac -encoding UTF-8 -cp "$json_jar" -d "$test_dir/classes" "$src/RoomAppPolicy.java" "$root/launcher/app/src/test/java/com/room/tv/RoomAppPolicyTestMain.java"
java -cp "$test_dir/classes:$json_jar" com.room.tv.RoomAppPolicyTestMain ${ROOM_APP_DUMP:+"$ROOM_APP_DUMP"}

javac -encoding UTF-8 -cp "$json_jar" -d "$test_dir/classes" "$src/RoomFiles.java" "$root/launcher/app/src/test/java/com/room/tv/RoomFilesTestMain.java"
java -cp "$test_dir/classes:$json_jar" com.room.tv.RoomFilesTestMain

mdns_cp="$json_jar:$root/launcher/app/libs/jmdns-3.6.3.jar:$root/launcher/app/libs/slf4j-api-2.0.17.jar:$root/launcher/app/libs/slf4j-nop-2.0.17.jar"
javac -encoding UTF-8 -cp "$mdns_cp" -d "$test_dir/classes" "$src/RoomMdns.java" "$root/launcher/app/src/test/java/com/room/tv/RoomMdnsTestMain.java"
java -cp "$test_dir/classes:$mdns_cp" com.room.tv.RoomMdnsTestMain
