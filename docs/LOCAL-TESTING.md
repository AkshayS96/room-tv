# Local testing

Use Android 8 or later. JDK 17 and Android SDK/build tools 34 are required.
For the optimized local build, run `npm --prefix web run build:tv`, then
`python3 scripts/build-android-local.py --release --local-signing` from the
project root. This runs R8, uses the development signing key explicitly and
checks the packaged manifest and APK signature. The SDK build uses locally
cached AndroidX dependencies; it does not run full Gradle lint or JUnit.
`scripts/build-launcher.sh` is the older Gradle debug workflow, not the optimized
release workflow. Distribution builds omit `--local-signing` and require the
four `ROOM_SIGNING_*` environment variables documented by the build script.

Install `artifacts/room.apk` with a TV APK installer or an authorized
ADB connection. The application ID and Java namespace are `com.room.tv`.
Room Studio also appears as a separate app entry. Its QR contains only the TV
URL. Open that address from any browser on the same private IPv4 network. There
is no pairing code, browser approval, cookie requirement or sign in. Every local
client can edit unless an optional editor PIN is configured. App
changes also need Android's authorized cleanup connection. Host/Origin checks
and bounded requests still apply. The server
rejects public source addresses and hostnames outside its own TV IP or currently advertised Bonjour hostname.

Each TV has an independent address and layout. The website probes known local Room hostnames, then checks peer hints supplied by a reachable TV’s Bonjour listener. No backend directory is involved. Open a second TV in another tab using its verified card or QR. Router guest isolation or multicast filtering can prevent discovery.

## TV checklist

1. Open Room, then launch Room Studio from the app grid. Verify the TV address
   and a QR with that exact address. No temporary code should appear.
2. Open the editor in a browser with no cookies. It should immediately show
   Customize. Repeat on a second device on the LAN.
3. Apply colors, a greeting, clock/date changes or a wallpaper. Appearance updates
   should keep the native activity and remote focus. Arrangement/column changes
   currently rebuild the screen. Check the saved and applied revisions.
4. Keep the native TV Settings shortcut available separately from Room Studio.
   The focused app title appears above the grid, without duplicate labels below.
5. Open Themes, add Alpine or Dunes, preview and apply. Verify the real TV image.
   Test importing a JSON theme and downloading a compatible HTTPS pack containing
   a wallpaper URL. Images are bounded to 2 MB, 4096 pixels per edge, 12 megapixels.
   Debug builds additionally support private IPv4 HTTP sources for local tests.
6. Verify that only the current layout is stored and no layout history is created. Preserve the user’s configuration during tests.
7. On the TV, open Room Studio → Editor settings. Turn browser editing
   off and verify its port closes. Turn it back on and reopen the same address.
8. Stop the computer’s Next.js server. The TV editor, installed themes and layout
   must still work. Restart Room and verify the saved configuration persists.
9. Test remote app launch, return Home, sleep, network loss and reconnecting.
   The local server lives in the launcher process; Android may stop it while
   another app is open or the TV sleeps. Open Room again. Scan again if IP changes.

The server tries ports 4317 through 4327. Installation alone does not change the
firmware’s default Home. The TV’s Set as default home screen button opens supported Home
settings. Preserve the previous launcher until default Home behavior is verified.

## Cleanup and DNS

Apps uses installed package metadata across Android TV / Google TV models. It
shows optional, preinstalled, disabled and essential packages. Only essential
services are locked; a system flag alone does not lock an app. Reviewed model
profiles supply optional suggestions. No app is changed automatically. App controls
use Room’s own no-backup ADB identity and Android’s authorization; layout editing
needs no ADB. The current transport uses legacy TCP ADB on port 5555.

Use the disposable `app.roomtv.fixture` package in a debug build to test default
state 0 → disabled-user 3 → restored default state 0. Never enable pre-existing
disabled system packages for tests. Remove the fixture and completed test record
afterward. Verify package states and default Home remain unchanged. Native and
web recovery share the same durable cleanup journal.

Cleanup plans last five minutes and are bound to the source LAN address. There
is no secret browser identity in this mode. Devices sharing an IP share that
plan owner. Stale package state, unknown packages, arbitrary commands, missing
restore records and replayed plans are rejected.

DNS preferences are separate from actual Android Private DNS state. Saving a
preset does not enable filtering. Complete TV or router setup, then check the
reported status. DNS cannot reliably remove streaming ads or lock apps.

## Website, APIs and checks

`npm --prefix web run dev` serves the public site, the TV connection redirect at `/studio`,
APK download and `/api/public/themes` plus `/api/public/release`. Theme metadata
is public and cached. The release endpoint includes an APK SHA256. A Play Store
link is intentionally null until a listing exists. No site has been published.

The optional SQLite/Neon API and simulator are separate legacy development code;
the APK does not use their pairing endpoints or a computer backend.

```sh
npm --prefix web run check
npm --prefix web test
bash scripts/test-local-server.sh
bash scripts/test-adb-client.sh
npm --prefix web run build
```

Direct TV checks run the APK’s Java API/HTTP parser on the JVM, compare web/native
schemas, and test access without credentials, Host/Origin enforcement, stale
revisions and request limits. Set `ROOM_JSON_JAR` to reuse a cached org.json JAR.
The embedded ADB checks use a fake protocol peer and do not authorize a real TV.

## Current editor flow (0.6.0)

Use the TV-hosted editor, not a browser demo. The website's old /studio URL now
redirects to the TV connection section. Bundled themes are local; Use theme
applies their appearance directly. Home settings contains wallpaper, background
color, layout, font and dock controls. Change wallpaper opens the selected
 theme's photo editor. Uploaded photos are cropped to 16:9 in the browser and
stored on that TV. Albums rotate while Room is visible without saving a new
configuration for each frame. No layout backups or Restore page are retained.
Only the current layout and per-theme customizations are saved. App enable and
disable actions retain their own undo records.

The first APK screen explains setting Room as the default Home screen, with a
Set as default home screen button. Once selected, Room opens its Home screen automatically. Room Studio remains
the entry for editor connection details. Standard Home/role choosers are used where supported; some firmware
needs the existing authorized TV-access setup. On the physical Xiaomi in this
workspace, Room is now the default Home component.

Home switching is available in Room Studio > Editor settings > Switch Home
screen, or the TV editor > Settings > General > Switch Home screen. Selecting
Room as default now opens its Home screen automatically. Selecting another
launcher keeps Room installed and preserves its layout. The previous launcher
is remembered when Room is selected as Home.

The editor PIN protects all website mutations, including when Kids Home is off.
Settings > General manages the PIN; Apps manages Kids Home and membership beside
each launchable optional app. Turning Kids Home off keeps its choices and the PIN.
A disabled app can retain Kids Home membership for when it is enabled again.
Browser unlock lasts 15 minutes; locking revokes that browser token. Room Studio
remains reachable without granting access to protected actions.

Public theme metadata loads through the Next.js /api/public/themes endpoint
when Themes opens in the local editor. The local APK uses the laptop API URL
configured through ROOM_PUBLIC_THEME_API_URL at build time. No production
website, R2 bucket or payment service has been published.

## Local discovery verification (0.9.4)

The installed release build has Bonjour host naming and local peer discovery.
Check `http://room.local:4317/api/discovery`, then the website finder. Only the
TV’s discovery endpoint should be requested; the retired website directory
returns HTTP410. Start Next in development mode to apply UI changes automatically.
The config allows dev resources from the laptop’s LAN interfaces. Localhost
stays unchanged; local-signing APKs allow it for neutral discovery reads only.

JmDNS and SLF4J jars are pinned under launcher/app/libs. The optimized DEX check
verifies enum factories used by EnumMap remain present. This catches a release-
only Android crash that ordinary JVM tests do not exercise.


## Storage and files

Open Apps > Storage or Files in the direct TV editor. Connect TV tools with the
same local debugging authorization as app controls. Show app sizes explicitly
grants Android Usage Access after confirmation; no app-use history is sent out.
Cache cleanup requests an additional 256 MB of available space from Android’s
cache trimmer and reports the observed free-space increase. Zero change is valid.
It never invokes pm clear or resets app data.

The file browser covers /storage/emulated/0 and mounted /storage/XXXX-XXXX USB
volumes. Android app folders, symlinks, traversal and arbitrary roots are denied.
File handles and review plans are bounded, expire after five minutes, and belong
to the requesting LAN address. Each deletion rechecks mode, size, timestamp,
inode and device. Nonempty directories stay intact. Deletion cannot be undone.
Use disposable fixtures to test removals; preserve existing photos and videos.

The JVM file tests exercise real file operations in temporary directories,
including UTF-8 names, shell punctuation, changed-file detection, symlink swaps,
nonempty folders, plan ownership, expiry, replay and directory pagination.


On MiTV-AXSO0 / Android 9, seven device-side fixture checks passed: shared-folder
listing, UTF-8 names and byte sizes, reviewed file deletion, protection of a
nonempty folder, empty-folder removal, volume discovery and fixture cleanup.
The file browser uses cd -P / pwd -P because this firmware’s readlink -f does
not resolve its emulated storage root. No existing user files were removed.
