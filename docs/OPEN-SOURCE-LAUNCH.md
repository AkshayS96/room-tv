# Publish Room through its existing GitHub repository

The documented repository is https://github.com/AkshayS96/room-tv. This workspace
may be a source copy without `.git` because the initial upload used GitHub's API.
That does not mean the hosted site has no GitHub integration. Reuse the existing
repository and Vercel project; don't create a second project to work around it.

## Prepare the source

- Run `python3 scripts/check-source.py`. Review the real publish set, all retained
  history and branches, and repository settings before changing visibility. A
  current-tree pattern scan is useful but is not a complete history/secret audit.
- Preserve existing remote changes. In a normal checkout, compare the branch and
  merge the reviewed workspace changes; don't replace the whole repository blindly.
- Keep signing material, `.env` values, local databases, build output and device
  artifacts out of source. If a secret was ever committed, revoke it and clean
  the history before publication. Do not upload the full working directory.
- Keep `LICENSE`, `launcher/UPSTREAM-LICENSE`, font/artwork/dependency notices and
  `docs/UPSTREAM.md`. Read `docs/IMAGE-ASSETS.md` for bundled asset provenance.
- Include README, CONTRIBUTING, SECURITY, the issue templates, agent guidance and
  reproducible build scripts. Enable private vulnerability reporting in GitHub
  when available. Don't publish an unsupported response-time promise.

## Existing repository and hosting

After the source/history review, change the existing repository's visibility to
public. Update its description to “Ad-free Android TV and Google TV launcher,
customised from your phone over your home network” and homepage to
https://www.useroom.app. Suggested topics: `android-tv`, `google-tv`, `launcher`,
`self-hosted`, `local-first`.

Push the tested changes through the existing GitHub/Vercel integration. Preserve
the Vercel root directory `web`, Node 24, production domain and environment.
Use these optional variables:

| Variable | When to set it |
| --- | --- |
| `ROOM_SOURCE_URL` | Set to the GitHub repository URL only after it is public |
| `ROOM_SUPPORT_URL` | Set to the owner's real Buy Me a Coffee HTTPS URL |
| `ROOM_BETA_CONTACT_EMAIL` | Set only after arranging monitored private access requests |

The owner's verified support page is https://buymeacoffee.com/akshaysolanki.
`.github/FUNDING.yml` uses the `akshaysolanki` handle. Set `ROOM_SUPPORT_URL` to
that HTTPS URL in Vercel before deployment. Keep support prompts optional and never imply that beta access requires payment.

Do not enable the workflow templates without reviewing their pinned action
versions and token permissions. `docs/workflows/` contains templates, not active
CI. A failed or unavailable CI run must not be described as passing.

## Releases

See `docs/PUBLISHING.md` for APK/AAB preparation. Distribute only a verified,
distribution-signed APK. Use Play-signed website APKs when needed for update
compatibility; an upload key is not necessarily the installed app-signing key.
Never publish the local debug/verification APK as the official release.

Before releasing the new native onboarding, test the QR/editor flow, theme
application, physical remote Home button, optional helpers and switch-back on a
real TV. Record the exact version/model. Native source changes do not update
an already installed TV or the existing Play beta automatically.

## SEO activation after deployment

1. Verify `/robots.txt`, `/sitemap.xml`, `/install`, all linked guides, social
   images and canonicals on https://www.useroom.app. Check mobile overflow and
   keyboard access. Keep the setup confirmation out of the sitemap and noindexed.
2. In the existing Google Search Console property, submit
   https://www.useroom.app/sitemap.xml. Use URL Inspection on the homepage and
   install guide. If no property exists, verify domain ownership with the actual
   DNS provider; don't create duplicate properties without checking first.
3. Confirm indexing/coverage and actual queries over time. Titles and a sitemap
   don't guarantee ranking, indexing or traffic. Don't generate thin brand/model
   pages or claim search demand without evidence.
4. Expand help from observed setup problems. Link relevant guides from the
   homepage, install flow and compatibility reports.
