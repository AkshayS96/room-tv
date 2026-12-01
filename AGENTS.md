# Working on Room

Room is an Android TV / Google TV launcher with a local browser editor. The first
user outcome is a theme successfully applied to their TV. Optimise for a clear,
reversible path from installation to that outcome.

## Product and architecture

- Android 8+; Java and native Android views in `launcher/`. The application ID is
  `com.room.tv`. Version and SDK settings live in `launcher/version.properties`
  and `launcher/android.properties`; read them instead of copying version numbers.
- `web/` is the public Next.js site and source for the offline React TV editor.
  Read `web/AGENTS.md` and the installed Next.js docs before editing web code.
- Each TV hosts its own editor. Discovery and editing stay on the LAN; do not add
  accounts, a cloud TV directory, remote commands or a relay as an onboarding fix.
- `web/site.json` supplies the canonical public origin. Public themes and release
  metadata do not require a database. Legacy cloud APIs are development-only.

## Onboarding and trust

- Let users preview/customise before changing the default Home screen. Keep QR
  and manual-address fallbacks accessible. Never promise universal discovery.
- Themes and layouts need no ADB or accessibility permission. Introduce optional
  remote helpers and advanced app/file access only when relevant. Keep explicit
  consent and decline/revocation paths intact.
- Preserve previous-launcher recovery, exact app-change Undo, Kids Home and editor
  PIN checks. Never uninstall or reset a real TV as part of routine verification.
- Google Group membership, Play test opt-in, installation and a first applied theme
  are separate milestones. Never claim one proves another. Closed-test users need
  direct Play links; never tell them to find an unreleased app by searching Play.
- Public marketing must distinguish Room's ad-free Home from ads inside apps.
  Describe compatibility using observed models/versions and name untested limits.

## Web, SEO and measurement

- Preserve the existing visual system, keyboard access, visible focus, readable
  mobile layouts and honest labels. Do not introduce fake device screenshots.
- Give public pages a useful title, description, self-canonical, social metadata
  and links to relevant help. Update the shared public-page list/sitemap when
  adding indexable pages. Noindex transient setup confirmations and dev tools.
- Keep public analytics restricted to explicit canonical-site paths. Strip queries
  and fragments. Never transmit TV IPs/names, emails, settings, photos, PINs, app
  inventories or editor events. The APK/offline editor stays analytics-free.
- Support links are optional configuration. Never invent a donation URL or expose
  an unpublished repository through a public link.

## Validation and release

- For web changes: `npm --prefix web test`, `npm --prefix web run build`, then
  `npm --prefix web run check`. Browser-check changed flows at desktop and mobile
  widths; use BrowserOS neo when available. Do not add tests that mirror markup.
- For native changes: rebuild the offline editor with `npm --prefix web run
  build:tv`, then use `bash scripts/build-launcher.sh` for Gradle tests/lint/build.
  `python3 scripts/build-android-local.py` is a cached SDK fallback, not equivalent
  to Gradle lint/JUnit or a real TV test. Report exactly which checks ran.
- Relevant security/API changes also need `bash scripts/test-local-server.sh`
  and/or `bash scripts/test-adb-client.sh`. Use cached dependencies when available.
- Follow `docs/PUBLISHING.md`. Verify release signing, checksums and Play/website
  update compatibility before distribution. Do not publish development-signed APKs.
- Before sharing source, run `python3 scripts/check-source.py`, review the actual
  publish set and history, and retain all upstream/dependency/font notices.
  Never commit credentials, signing material, `.env` files or `artifacts/`.
- Report local implementation, deployment, Play release and physical-TV validation
  separately. Passing a build does not establish a live deployment or compatibility.
