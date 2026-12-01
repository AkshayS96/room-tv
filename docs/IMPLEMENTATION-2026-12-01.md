# Room onboarding and launch preparation — 1 December 2026

## Implemented

- A four-step `/install` guide with direct Google Group, Play opt-in and store
  links; account/error guidance; tab-local progress; and a no-JavaScript fallback.
- Public customisation, launcher-switching/recovery, connection and compatibility
  guides. The compatibility page separates historical observed results from
  untested models and new builds.
- A three-theme interactive homepage preview, clearly labelled as a browser
  illustration. Install buttons lead to the guide instead of directly to Groups.
- Descriptive page titles/descriptions, self-canonicals, Open Graph/Twitter data,
  a generated PNG social image, SoftwareApplication JSON-LD, robots and sitemap.
  The optional setup confirmation is noindexed and omitted from the sitemap.
- Explicit public-page analytics allowlist with query/fragment stripping. All
  custom events, local origins, previews and editor routes are still excluded.
  The thank-you page measures voluntary self-report visits, not verified installs.
- Optional Buy Me a Coffee links via `ROOM_SUPPORT_URL`, including after setup;
  optional public-source and monitored beta-contact configuration. No placeholder
  donation handle, new account system or payment dependency was added.
- Native setup opens the QR/editor first and shows optional default-Home selection
  after it. Automatic accessibility disclosure on launcher startup is removed;
  explicit disclosure, consent, refusal and revocation remain in Remote button
  helpers. Previous-launcher recovery and app-change Undo remain available.
- Native draft version `0.9.15`, code `28`; a locally development-signed
  verification APK is in ignored build output, not public distribution.
- Root/web agent guidance, contribution/security docs, issue/PR templates,
  recruitment drafts, a real-TV demo shot list and a publication checklist.
- Current public copies of historical TV notes omit device serials and use LAN
  placeholders. Originals were preserved under ignored local artifacts.
- APK verification now tolerates modified UTF-8 strings in dexdump while still
  checking ASCII class and method tokens exactly.

## Live external change

Room Beta's Google Group description was saved and read back from its About
page. It now provides direct steps and links, removes the comment-before-access
request, and explains that closed-test builds do not appear in Play search.
Existing membership/access settings were preserved.

Vercel's Git settings confirmed the existing `room-tv` project is connected to
`AkshayS96/room-tv`. This local source folder has no `.git`; that does not mean
the hosted site is disconnected. No replacement repository or hosting project
was created.

## Verification

- 52 web tests passed, including public analytics privacy boundaries.
- Next.js production build and TypeScript check passed. Generated HTML for nine
  public pages was checked for a single H1, self-canonical, description and
  social metadata. Sitemap, robots, noindex confirmation and PNG format passed.
- Offline TV editor build passed.
- Standalone local-server checks passed, including 112 direct API/transport
  checks and the cleanup/theme, state, parent access, app policy, shared storage
  and Bonjour suites.
- SDK fallback compiled, packaged and development-signed the draft native build.
  Signature and packaged SDK/hardware/Bonjour enum checks passed.
- The terminal checkout build exposed an existing `*.apk` ignore rule that also
  excluded Next.js APK-route directories. Explicit exceptions now keep those two
  source routes in Git while actual APK binaries stay ignored.
- The current publishable source passed `scripts/check-source.py`; this is a
  current-tree pattern/checksum check, not a full remote-history audit.
- BrowserOS also checked the production HTTP server after standalone `npm start`
  succeeded: all four install stages rendered, last-step progress survived reload,
  and the real coffee URL appeared in the footer.
- BrowserOS inspected production-derived file previews at desktop and a 390px
  iframe width. The unchanged React install/preview components were bundled in
  a file-based QA harness because local HTTP listening is denied. Wizard step
  changes and reload resume worked; changing the preview to Dunes updated its
  label and wallpaper. The social PNG was inspected. QA assets are ignored.

## Publication follow-up

- GitHub access was restored. A normal SSH terminal clone at
  `/private/tmp/room-github-20261201` preserves the existing 14-commit history;
  this workspace still denies creation of its own `.git`. Review initially found 55
  meaningful new/changed files; three line-ending-only differences were preserved
  as they were upstream. Publication uses terminal Git, not browser file uploads.
- All 534 historical blobs were scanned: no matching credential patterns or
  signing/private filenames were found. Two historical documentation blobs retain
  a physical TV serial. Keep the repository private until historical identifiers
  are removed or the owner explicitly accepts their publication.
- The owner supplied https://buymeacoffee.com/akshaysolanki. The GitHub funding
  file and README use that real handle/link; Vercel production `ROOM_SUPPORT_URL` was saved with the
  same URL before the new deployment. Coffee support remains optional.
- Enable `ROOM_BETA_CONTACT_EMAIL` only after arranging monitored assisted
  invitations. Do not change tester-track access in a way that revokes the
  existing cohort. No visitor emails are collected by Room's web backend.
- Submit the sitemap in Search Console only after deployment makes it live.
- Gradle lint/JUnit and physical-TV validation remain unverified from the earlier
  restricted checks. The initial prefixed npm command could not listen, but a
  standalone approved `npm start` later succeeded and enabled HTTP browser checks.
  These checks do not prove live TV permissions or a physical TV connection.
- Record the actual TV/phone demo after device access is available. Recruitment
  and creator messages are prepared drafts and have not been sent or posted.

The source archive is a reviewable snapshot, not a Git history replacement or
a production release. The SSH checkout is the source for the reviewed terminal
commit and push; no browser file uploads were committed.

## Completed publication and latest website changes

The terminal pushes of `24e12c2` and `db8f7cf` deployed successfully through the
existing GitHub/Vercel integration. The owner subsequently made the repository
public; `gh api` confirmed `private: false`. Original history has not been
rewritten. A separate local cleaned-history review branch is prepared, but has
not been force-pushed.

Search Console ownership of https://www.useroom.app/ was verified using the
Google-provided public HTML file. The sitemap was submitted and processed
successfully with nine discovered pages. This does not establish indexing/ranking.

The final website adjustment places GitHub and Support Room together in public
headers, keeps both visible on mobile, and removes dash punctuation from public
copy and metadata. Public URLs, route slugs, code and CSS syntax are preserved.
Browser checks at 320px and 390px confirmed both links share the top row without
overflow. The support destination is the owner's actual Buy Me a Coffee page.

A fresh ADB device check succeeded but listed no attached TVs. Native source
and the verification APK remain prepared; no new Play release or physical-TV
installation was performed. Outreach drafts and the physical demo recording
remain separate from the completed website deployment.
