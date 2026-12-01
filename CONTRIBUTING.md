# Contributing to Room

Room is an Android TV / Google TV Home screen with a browser editor hosted on
the TV. Contributions that make first setup, remote navigation and recovery
more reliable are especially welcome.

## Start here

- Try the [installation guide](https://www.useroom.app/install), then report
  where setup stopped. Include TV model, Android version, Room version,
  phone/browser and expected versus actual behaviour. Don't post local addresses,
  account emails, PINs, signing files or private screenshots.
- Check existing issues before opening one. Label historical test results with
  the version and device used; never infer universal TV compatibility.
- For substantial changes, describe the user problem and proposed scope in an
  issue before implementing. Small focused fixes are welcome directly.
- Theme ideas and translations are welcome. Only include assets you can share;
  preserve author credits and licences. See `docs/THEME-STORE.md` and
  `docs/IMAGE-ASSETS.md` for formats and provenance.

## Develop

Use Node 24 and JDK 17. Run `npm --prefix web ci` and
`npm --prefix web run dev` for the public site. The physical TV runs its own
editor; a local Next.js preview is not a connection to a real TV.

Read [AGENTS.md](AGENTS.md), [web/AGENTS.md](web/AGENTS.md),
[local testing](docs/LOCAL-TESTING.md) and [upstream attribution](docs/UPSTREAM.md).
The app ID is `com.room.tv`; `launcher/version.properties` and
`launcher/android.properties` are the version/SDK sources of truth.

## Validate a change

For web changes, run:

```sh
npm --prefix web test
npm --prefix web run build
npm --prefix web run check
```

For native changes, run `bash scripts/build-launcher.sh`, which first builds
the offline editor, then runs Gradle tests, lint and assembly. Direct API or
ADB changes also need the relevant `scripts/test-*.sh` checks. The SDK fallback
builder is for restricted local environments and does not replace Gradle checks.

Check changed UI with a keyboard and at mobile/desktop widths. Native onboarding
and Home-button changes need a physical-TV test before release. Keep the previous
launcher installed and restore any temporary settings changes.

## Pull requests

Explain the problem, the resulting behaviour, what you tested, and any remaining
limits. Include screenshots for visible changes, accurately labelled as browser
previews or physical-TV captures. Do not include generated bundles, `artifacts/`,
credentials or signing material. Run `python3 scripts/check-source.py` before
sharing source. Follow the private-reporting process in [SECURITY.md](SECURITY.md)
for vulnerabilities.

Keep the upstream MIT notice and all font/dependency licences. Room's modifications
are provided under the repository's MIT licence. Participation is voluntary;
donations do not buy support priority or release guarantees.
