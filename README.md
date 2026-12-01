# Room

An Android TV home screen with a browser editor hosted by the TV itself.

Public website: **https://www.useroom.app** (`useroom.app` redirects there).
[Privacy Policy](https://www.useroom.app/privacy) · [Terms of Use](https://www.useroom.app/terms).
`web/site.json` is the shared website origin for public metadata and APK builds.

## Try Room on your TV

Room is a free, ad-free Home screen for Android TV and Google TV (Android 8+).
Choose themes, add photos and arrange favourite apps from your phone or laptop
on the same home Wi-Fi. Your layout and photos stay on the TV. Room's Home has
no advertising; streaming apps keep their own ads.

- [Install the Google Play beta](https://www.useroom.app/install): join beta
  access, opt in on Play, then use the direct store listing. Closed-test builds
  aren't discoverable by searching Play.
- [Customise your first theme](https://www.useroom.app/guides/customise-android-tv)
  before choosing Room as your default Home.
- [Compatibility and limits](https://www.useroom.app/compatibility) ·
  [Connection help](https://www.useroom.app/guides/phone-cannot-find-tv) ·
  [Switch back](https://www.useroom.app/guides/change-default-launcher#switch-back).

The homepage has an interactive browser theme preview. It illustrates the look;
it is not a physical-TV capture or a connection to your TV.

## Contribute and support

See [CONTRIBUTING.md](CONTRIBUTING.md) for development, bug reports and theme
contributions, and [SECURITY.md](SECURITY.md) for private vulnerability reporting.
Keep the MIT and third-party notices in source and distributions.

Room remains free to use. If you'd like to support development,
[buy Akshay a coffee](https://buymeacoffee.com/akshaysolanki). No donation is
required for beta access. The website also shows optional support after setup
when `ROOM_SUPPORT_URL` is configured. See [the open-source launch checklist](docs/OPEN-SOURCE-LAUNCH.md)
and [recruitment/demo copy](docs/GROWTH.md).

For GitHub/Vercel configuration, signed APK/AAB builds and downloads, see
[publishing Room](docs/PUBLISHING.md). Build scripts do not publish anything.

## Use it locally

Install `artifacts/room.apk` and open Room. On a phone or laptop on the same WiFi,
open the website and choose **Find my TV**, then select your TV. You can also open
`http://room.local:4317` directly. Bonjour gives additional TVs distinct local
names, such as `room-1.local`; TV IDs stay separate from these negotiated names.

Discovery and edits stay on the local network. No TV address directory, account,
pairing code or cloud relay is used. Room Studio shows the local address and a QR
using the numeric address for local builds. Production HTTPS QR links open
connection guidance first, carrying the TV address only in a browser fragment.
Connection help stays in a popup.
Anyone on the private network can edit while browser editing is enabled, unless
Kids Home requires parent access. Use **Editor settings** on the TV to turn
browser editing or local discovery off.

Each TV hosts its editor and stores its current layout and themes independently.
The editor has **Home**, **Themes**, **Apps** and **Settings**. Internet is not needed
for local editing or installed themes. Browser local-network permissions and
router multicast/client-isolation policies can affect automatic discovery;
see [connection details](docs/WEBSITE-CONNECTION.md).

## Develop and build

```sh
cd web
npm ci
npm run dev
```

Next.js serves the public landing page at `/`, TV connection at `/studio`,
downloads at `/downloads/room.apk`, and public metadata at:

* `/api/public/themes`: versioned theme metadata and download/preview links
* `/api/public/release`: APK identity, version, size, SHA256 and download link

A Google Play closed beta is available through the installation guide. The
public release API describes separately configured website APK distribution;
`playStoreUrl: null` there does not mean there is no Play beta. The public site distributes themes and builds; the browser
still opens the TV’s own address for editing. Static catalogs do not need Neon.
The optional SQLite/Neon API and simulator remain separate development code for
future account/cloud work and are not used by the APK.

```sh
npm --prefix web run check
npm --prefix web run build:tv
bash scripts/build-launcher.sh
```

The APK application ID and full Java namespace are **`com.room.tv`**. Read the
version from `launcher/version.properties`. It is Java with native Android views; switching languages would not remove
main thread work or network overhead. Android 8+ is supported; the Play release
compiles and targets API 36. SDK settings are shared in `launcher/android.properties`.

`build:tv` minifies the React bundle, generates compressed assets and packages
fonts and wallpapers for offline use. Run it before any Android build. The Gradle
script runs JVM tests, lint and assembly. If Gradle cannot run in a restricted
local environment, `python3 scripts/build-android-local.py` assembles a signed
local debug APK using the installed Android SDK and already cached AndroidX
artifacts. That fallback does not run Gradle lint or the full JUnit suite.

Room opens its editor QR and address before asking you to change Home. Optional
remote button helpers are offered from **Room Studio → Remote button helpers**
when you choose them. You can consent before opening Android Accessibility settings; declining stops both
helpers and prevents automatic restoration until you consent again.

## Performance

The editor initializes with one session request. App discovery is cached for
30 seconds rather than loading package labels on each refresh. Static assets are
cached in memory on the TV and in the browser, with ETags and gzip transport.
Appearance changes update the existing native screen, including wallpapers,
colors, greeting, clock, date, statistics, glow and dock opacity. Changes to app
arrangement, columns or motion rebuild the screen. Wallpaper decoding runs off
the UI thread; wallpapers are static and kept offline after download.

On the test network the editor JavaScript transfer decreased from 789,207 bytes
uncompressed to about 84,700 bytes compressed. A measured transfer decreased
from 465 ms to 54 ms. These are individual asset measurements, not whole app
startup benchmarks. See `docs/TV-TEST-2026-11-11.md` for device verification.

## Themes, cleanup and recovery

Four basic color themes and ten library packs include Alpine and Dunes image
wallpapers. Add themes from the APK or browser gallery. The editor can import,
export or download version 1 JSON themes. Packs support three colors, glow,
dock opacity and an optional static wallpaper. Bundled wallpaper IDs are
`alpine` and `dunes`; new wallpapers can use a direct HTTPS JPEG, PNG or WebP URL.
Images download once into private TV storage. Theme JSON is limited to 24 KB,
32 installed packs, and images to 2 MB, 4096 pixels per edge and 12 megapixels.
Scripts and executable theme features are rejected. Redirects, credentials and
query strings are not accepted for downloads. Debug builds also allow private
IPv4 HTTP links for local testing. Installed themes work offline.

Apps lists installed packages on Android TV / Google TV (Android 8+), including
preinstalled and disabled apps. Categories use Android metadata or known app IDs;
unclassified apps appear under Unknown. Essential services, Home/Settings handlers,
keyboards, TV inputs and Room remain protected. Optional preinstalled apps are
adjustable. Model-specific reviewed lists supply suggestions rather than limiting
which apps appear. This does not establish a measured compatibility percentage.
App changes need Android debugging authorization for Room’s private key; layout
edits do not. The current transport uses legacy network ADB on port 5555. The
browser cannot send arbitrary shell commands or obtain ADB keys. Every app change
records its exact prior state for Undo; restoration preserves external changes.

An optional editor PIN protects all website mutations, independently of Kids Home.
Manage the PIN in Settings > General. Kids Home and per-app membership live in Apps.
Unlocks last 15 minutes in the current browser and can be revoked from the top bar.

Only the current layout is stored. Cleanup keeps a separate restore journal so
the TV remote can restore package changes. The default Home flow also lets you
return to the previous launcher.

Apps includes Storage and Files tabs. Storage shows available space, optional
per-app storage statistics (with explicit Usage Access), Android-managed cache
trimming, downloaded themes and unused Room photos. File browsing uses the TV’s
authorized local ADB connection, without an all-files Android permission. It covers
shared TV storage and mounted USB volumes, excludes Android app directories and
symlinks, and pages directory contents. Deletion requires a PIN-authorized review,
checks that selected files have not changed, and removes only files or empty
folders. File and photo deletion is permanent. No files are uploaded to Room’s
website. App settings open on the TV for uninstalling or managing app data.

Room’s home screen has no advertising. Optional DNS preferences include AdGuard
standard, family and a custom provider. Android Private DNS still requires TV or
router setup; saving a preference alone does not enable filtering. Status is
reported by Android. DNS cannot reliably remove streaming ads or lock apps.

## Checks and licences

```sh
npm --prefix web test
bash scripts/test-local-server.sh
bash scripts/test-adb-client.sh
npm --prefix web run build
```

Direct TV tests cover access without a cookie, multiple LAN clients, Host and
Origin checks, stale writes, HTTP limits, and native/web schema agreement.
`ROOM_JSON_JAR` can point to a cached org.json JAR for these standalone JVM tests.
Android provides org.json in the APK. Full Gradle checks require a working Gradle
environment.

Required MIT notices and font licences remain in the source and APK. See
[upstream attribution](docs/UPSTREAM.md), [image assets](docs/IMAGE-ASSETS.md),
[local testing](docs/LOCAL-TESTING.md) and `LICENSE`.

The website and offline TV editor share Room SVG/ICO favicons and an Apple touch
icon. Edit `web/public/favicon.svg` and run `npm --prefix web run build:icons` to
regenerate the raster formats, then rebuild the TV editor before building an APK.
