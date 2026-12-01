# Publishing Room

This repository contains the Android launcher and the Next.js website in `web/`.
The website and public theme catalog need no database. TVs host their own editors;
discovery and edits stay on the LAN. Do not enable cloud pairing for deployment.

The production website is **https://www.useroom.app**. The apex `useroom.app`
redirects to `www`; discovery must trust the final origin after that redirect.
`web/site.json` supplies this default to Gradle, the SDK builder, website metadata
and the hosted theme API. `ROOM_PUBLIC_THEME_API_URL` can override it for local
development or a deliberately different release domain.

## Existing GitHub repository

Reuse the existing GitHub repository. For public-source preparation and the
visibility/history review, follow [OPEN-SOURCE-LAUNCH.md](OPEN-SOURCE-LAUNCH.md).
Keep the MIT attribution and dependency/font licences
in distributed apps. Do not commit signing keys, passwords, local databases,
generated editor assets, APKs, AABs, or `artifacts/`. `.gitignore` excludes them.

The documented source repository is [AkshayS96/room-tv](https://github.com/AkshayS96/room-tv).
To get a normal Git checkout in your own terminal:

```sh
gh repo clone AkshayS96/room-tv
cd room-tv
python3 scripts/check-source.py
```

The initial source upload uses GitHub's API because this workspace restricts
writes to `.git`. No signing material or build output is included. Subsequent
commits can use your normal Git workflow. Build workflows are included as templates
in `docs/workflows/`. The current GitHub CLI token has repository access without
the `workflow` scope, so it cannot install active workflow files. To activate them
from your own checkout after granting that scope:

```sh
gh auth refresh -h github.com -s workflow
mkdir -p .github/workflows
git mv docs/workflows/*.yml .github/workflows/
git add .github/workflows
git commit -m "Enable Room build workflows"
git push
```

The check workflow then runs web and Android builds on push and pull requests.

## Vercel website

Import the private repository through Vercel's GitHub integration. Select:

| Setting | Value |
| --- | --- |
| Framework | Next.js |
| Root Directory | `web` |
| Node.js | 24.x |
| Install command | `npm ci` |
| Build command | `npm run build` |
| Output directory | Next.js default |

Vercel's GitHub integration detects Next.js; no `vercel.json` is needed. Set
Root Directory to `web` during import. No Android build runs on Vercel.

Set these environment variables as needed:

| Variable | Value |
| --- | --- |
| `ROOM_PUBLIC_ORIGIN` | Stable public HTTPS website origin, with no path |
| `ROOM_RELEASE_MANIFEST_URL` | Public HTTPS URL of the verified release manifest on R2/CDN |
| `ROOM_THEME_ASSET_BASE_URL` | Optional CDN base containing `theme-library/` and `wallpapers/`; leave empty to use the website |
| `ROOM_SUPPORT_URL` | Real Buy Me a Coffee HTTPS URL; empty hides support links |
| `ROOM_SOURCE_URL` | Public GitHub repository URL after source/history review and publication |
| `ROOM_BETA_CONTACT_EMAIL` | Optional monitored email for assisted tester access, after configuring the process |

Do not add a database or signing secrets to Vercel. The old development cloud API
returns 410 on production. Unconfigured public APK endpoints return 404 rather
than distributing a development-signed APK. Preview deployments do not need the
release variable until a public APK is ready.
The landing page shows **APK coming soon** while that variable is empty.

Vercel Web Analytics is enabled on the project's included Hobby plan. The public
Next.js layout loads `@vercel/analytics/next`; pageview events are restricted to
explicit public content paths on the canonical origin and have query strings/fragments removed before sending.
The optional `/install/complete` page counts self-reported setup confirmations;
it does not verify installations. No custom events or TV/editor activity are sent.
The APK's offline editor has no analytics integration. Re-deploy after installing
or changing the SDK so Vercel can serve its analytics routes.

Choose the final website domain before signing the first public APK. Build with
`ROOM_PUBLIC_THEME_API_URL=https://www.useroom.app/api/public/themes`. That origin is
also the neutral local discovery endpoint's trusted browser origin. A random
Vercel preview domain will not automatically be trusted by an existing APK.

The browser contacts `room.local` directly; Vercel does not probe the user's LAN.
Test discovery from the real HTTPS domain on supported browsers and devices.
Production QR links start at that HTTPS domain's permission guidance, then open
the TV after a direct local check. Test Android's browser app permission as well
as the website permission; JavaScript cannot grant the Android permission.
Local-network permission, mDNS/router support and CORS still apply. The TV's QR
and numeric address remain useful when discovery is unavailable.

## Signing and building

The app identity is `com.room.tv`, Android 8+, currently versioned in
`launcher/version.properties`. Increase `versionCode` for every distributed
update. Gradle and the SDK fallback read this same file.

Create a dedicated distribution keystore in a private location outside the
repository. Android Studio's **Generate Signed Bundle / APK** wizard can create
it. Back up the keystore and passwords in a password manager/offline backup.
Neither the Vercel project nor this repository should hold them.

If distributing both on the website and Google Play, decide signing ownership
before the first release. Apps with the same package but different signing
certificates cannot normally update one another. Plan Play App Signing around
the chosen app signing certificate; keep a separate upload key where appropriate.

Set these variables in a private local shell, without committing their values:

```text
ROOM_PUBLIC_THEME_API_URL=https://www.useroom.app/api/public/themes
ROOM_RELEASE_ASSET_BASE_URL=https://YOUR-DOWNLOAD-DOMAIN/releases
ROOM_SIGNING_KEYSTORE=/absolute/private/path/to/room-release.jks
ROOM_SIGNING_ALIAS=your-key-alias
ROOM_SIGNING_STORE_PASSWORD=your-private-password
ROOM_SIGNING_KEY_PASSWORD=your-private-password
```

Then run:

```sh
npm --prefix web ci
bash scripts/build-release.sh
```

Requires JDK 17, Android SDK platform 36 and build tools 36.0.0. The script bundles
the offline editor, runs release unit tests and lint, builds APK + AAB, verifies
the APK signature/identity/version/manifest and optimized discovery classes,
rejects Android debug certificates, and stages the website release under
`artifacts/public-release/<version>-<code>/`. It does not upload or install it.

After activating the workflow templates, create a `release` environment with secrets:
`ROOM_KEYSTORE_BASE64`, `ROOM_SIGNING_ALIAS`, `ROOM_SIGNING_STORE_PASSWORD`,
`ROOM_SIGNING_KEY_PASSWORD`; and variables `ROOM_PUBLIC_THEME_API_URL` and
`ROOM_RELEASE_ASSET_BASE_URL`. Run **Prepare signed release** manually from
`main`. Download its private build artifact; no store or public-host upload runs.

The existing development-signed app on the test TV is preserved. Installing a
distribution certificate over it requires an explicit migration/reinstallation;
do not uninstall it as part of publishing preparation.

### SDK-built Play bundle

When this workspace blocks Gradle's daemon socket, `scripts/build-play-bundle.py`
uses the documented Android SDK + bundletool path. It builds in an isolated
`artifacts/play-build/` folder, signs the AAB with the upload key, validates it,
generates a universal APK and runs the packaged manifest/DEX checks. It does not
run Gradle lint or install anything on the TV.

The current upload key and credentials are private in `artifacts/signing/`.
Back up that entire folder outside build outputs; it is excluded from GitHub.
Play App Signing can manage a separate app signing key. For compatible website
downloads later, distribute Play-signed APKs instead of upload-key-signed APKs.

With the verified bundletool 1.18.3 JAR in `artifacts/tools/` and locally cached
AndroidX/Maven AAPT2 dependencies, rebuild using:

```sh
python3 scripts/build-play-bundle.py
```

The file for Play Console is `artifacts/room-0.9.11-play.aab`. Its public build
metadata and upload-certificate fingerprint are in `artifacts/play-release.json`.
No keystore or credentials are included in the AAB.

## R2 downloads and optional themes

Use a public R2 bucket behind a custom HTTPS download domain, or an equivalent
public static host. The GitHub source repository can remain private; private
GitHub asset URLs are not suitable for anonymous website downloads.

Upload the prepared version folder beneath `releases/`, keeping the same path
as `ROOM_RELEASE_ASSET_BASE_URL`. For example:

```text
releases/0.9.11-23/room-0.9.11.apk
releases/0.9.11-23/release.json
releases/0.9.11-23/SHA256SUMS
```

Use `application/vnd.android.package-archive` for APKs and `application/json` for
the manifest. Never replace a versioned APK. Compare the downloaded file's SHA256
to `SHA256SUMS` before updating Vercel's `ROOM_RELEASE_MANIFEST_URL`. Redeploy after
changing the variable. `/downloads/room.apk` redirects to that public APK and
`/api/public/release` exposes its validated metadata. The manifest's checksum is
generated from the verified local APK; the website does not re-download the whole
binary on every request.

Themes can initially stay in `web/public/`; R2 is optional. To prepare them for R2:

```sh
node scripts/prepare-theme-assets.mjs https://YOUR-THEME-DOMAIN/v1
```

Upload the generated `artifacts/public-themes/` contents to `/v1/`, and set
`ROOM_THEME_ASSET_BASE_URL=https://YOUR-THEME-DOMAIN/v1`. This contains public free
assets only. No paid-entitlement/payment implementation is included.

## Before the first public release

- Confirm ownership/availability of `com.room.tv` in Play Console if using Play.
- Add a real support/privacy contact, a published privacy policy, and store
  screenshots/icons/banner/listing copy. Complete Data safety and content rating
  using actual app behavior, including optional accessibility and cleanup flows.
- Review the optional accessibility key services and any ADB-assisted features
  against Play policies; submission approval has not been established.
  The manifest currently allows devices without Leanback; review TV-only store
  targeting before relying on the Android TV target-API exception.
- For Play, upload the signed **AAB**, configure Play App Signing and start with
  internal testing. The current bundle targets API 36 to satisfy the general
  Play Console validation, while retaining minimum SDK 26 for older TVs.
- Test install/update, default Home/revert, remote focus, Settings return,
  offline editing, themes, Kids Home and restoration on physical TVs. Test the
  public HTTPS discovery flow from phone and laptop, including multiple TVs.
- Review and publish only the verified distribution build. Local SDK fallback
  builds and a passing unit suite do not replace the release lint/store checks.

References: [Vercel Git imports](https://vercel.com/docs/git),
[monorepo root directories](https://vercel.com/docs/monorepos),
[Android signing](https://developer.android.com/studio/publish/app-signing),
[Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878),
[local connection design](WEBSITE-CONNECTION.md).
