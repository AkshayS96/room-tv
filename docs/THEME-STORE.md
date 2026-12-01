# Theme delivery and optional paid artwork

## Current local implementation

Room remains a local launcher and editor. Launcher startup does not contact the
public theme API. Opening Themes in the TV-hosted editor reads bundled and
cached metadata immediately, then refreshes from the configured Next.js API in
the background. Successful metadata is cached on the TV; refreshes are limited
to once per five minutes while browsing. The consumer UI has no catalog URL.
Choosing Use theme downloads only that pack's images if they are not already
local. Installed themes and the launcher keep working without the website.

The API address is a build setting, not an end-user preference:

```sh
ROOM_PUBLIC_THEME_API_URL=https://your-site.example/api/public/themes \
  python3 scripts/build-android-local.py --release
```

Distribution builds require the existing distribution signing configuration.
For this workspace's local test, the explicitly locally signed optimized build
uses http://LAPTOP_LAN_IP:4317/api/public/themes. Run the built website on the LAN
with `npm --prefix web run start:lan`. The development exception permits that
configured private origin; distribution sources require public HTTPS. Cached
metadata and bundled images remain available if the laptop is off. Configure
ROOM_PUBLIC_ORIGIN on a reverse-proxied production site; R2 assets use the
separate ROOM_THEME_ASSET_BASE_URL below.

Personal photos go browser → TV. The browser converts JPEG, PNG or WebP input
to a bounded JPEG up to 1920 × 1080 and 768 KB, removing source metadata through
canvas rendering. The native endpoint independently validates the image and
stores it by content hash in private app storage. Photos are added inside the current theme and used directly.
An uploaded image reference in JSON works only on a TV holding those bytes;
personal photos are therefore excluded from the current JSON export action.

`GET /api/public/themes` on the Next.js website supplies the public catalog.
Set server-only `ROOM_THEME_ASSET_BASE_URL` to an HTTPS R2 custom domain, optionally
with a version path. Generate deployable free assets with:

```
node scripts/prepare-theme-assets.mjs https://your-theme-domain.example/v1
```

This creates `artifacts/public-themes`, including catalog JSON, individual theme
JSON files and bundled images. It never uploads or publishes them. Uploading
that directory to a bucket is a separate deployment action. There is no live
R2 bucket, production store hostname or payment integration configured here.

The TV's online catalog accepts version 1 Room packs, not upstream config.json
files. It supports colors, glow, dock opacity, dock/grid/minimal layouts, font and header choices, and photo albums. Upstream
themes can also change layouts, clock behavior, icons, effects and rotating
wallpaper collections. Those features need explicit schema/renderer work and
preview parity before claiming that Room supports every upstream theme.

## Proposed store

Keep the launcher, editor, personal wallpaper uploads, app controls, kids home,
restore, free community themes, and counterparts of upstream free capabilities
free. Maintain a feature comparison as those counterparts are implemented.
Paid packs should offer original commissioned art, artist collaborations and
optional collections. One-time pack purchases fit offline use better than
charging a subscription for local configuration. A supporter purchase can be
another voluntary option. Charge only for assets with appropriate rights;
downloadable public-domain or community artwork is not an exclusive product.

Public R2 bucket: free assets, thumbnails, immutable versioned paths, custom
domain and cache headers. Private R2 bucket: paid originals and packs. Never
include private originals or entitlement tokens in the public catalog, APK or
JavaScript bundle. R2 credentials stay on the website backend.

Next.js handles product pages and purchase requests. Neon stores products,
asset versions, payment events, orders, purchase entitlements and hashed restore
credentials. Verify payment-provider webhook signatures and process events
idempotently; a checkout redirect is not proof of payment. Browser-only guest
checkout can be paired with a receipt and a purchase restore link; an account
can remain optional. A parent PIN does not authenticate a store purchase.

When an entitled customer chooses a paid pack, the website issues a short-lived
download ticket for that exact pack. The local editor sends it to the TV, which
downloads from the private bucket and validates the bytes. The current downloader
intentionally rejects URL queries, so signed R2 downloads need a separate,
restricted implementation before paid packs can work. Do not broadly relax all
theme URL validation to accept arbitrary credential-bearing URLs. R2 presigned
URLs use the S3 endpoint, not the public custom domain. A Worker can also serve
authenticated downloads. Keep catalog metadata separate from entitlement checks.

Keep purchased installed packs working offline. Restore purchases on another
TV through the website. Do not promise unbreakable DRM for downloaded artwork.
Actual checkout provider eligibility, taxes, refunds and Play distribution
requirements must be checked when integrating and shipping billing.

## Sources checked 12 November 2026

- https://github.com/Gathin23/cleanyourtv/blob/main/themes/README.md
- https://cleanyour.tv/addons
- https://developers.cloudflare.com/r2/buckets/public-buckets/
- https://developers.cloudflare.com/r2/api/s3/presigned-urls/
- https://developers.cloudflare.com/r2/pricing/
- https://docs.stripe.com/checkout/fulfillment

## 0.6.0 renderer update

Theme packs can additionally choose layout (dock/grid/minimal), font
(rounded/clean/serif), dockStyle (glass/none), iconOnlyHeader, wallpapers (one to
twelve images) and wallpaperInterval (30 to 3600 seconds). The single wallpaper
field is the cover. Uploaded albums customize the active theme's latest preset,
including its existing layout, font and colors. They are not global wallpaper
replacements. No layout history is stored. Installed per-theme preferences remain
current presets rather than historical snapshots.

The local editor loads no online catalog at launcher startup. Its Use theme
button uses bundled assets directly or downloads selected online assets once.
No R2 bucket or payment checkout has been deployed. Full compatibility with all
upstream settings and add-ons has not been implemented.

Public-source note: TV_LAN_IP and LAPTOP_LAN_IP are placeholders for the current
addresses shown on your own devices. Physical-device serial numbers are omitted.
