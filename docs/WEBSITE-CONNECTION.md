# Room connections

The public website is **https://www.useroom.app**. `https://useroom.app` redirects
there. This final `www` origin is configured in `web/site.json` and is the APK's
default trusted discovery origin and theme catalog host.

Room editing and discovery stay on the local network. No TV address hints,
configuration, app lists or photos are sent to a discovery backend. No account,
pairing code or cloud relay is used.

## The local address

Room includes JmDNS/Bonjour. It advertises its editor through local multicast,
using a hostname such as `room.local` and its actual HTTP port (normally 4317,
with fallback through 4327). Bonjour negotiates collisions: other Room TVs can
use `room-1.local`, `room-2.local`, etc. These are local DNS names, not public
internet domains. Opening `http://room.local:4317` reaches the TV itself, including
when the Internet is down, if the network and client support multicast DNS.

Room Studio shows its currently negotiated local address once advertising is
ready, plus the numeric address as a fallback. With a configured public HTTPS
website, the QR opens that website's connection popup first. The numeric TV
address is carried in `#tv=...`, so it is not sent in an HTTP request to the
website. Continue probes that TV directly and opens its editor after verification.
Local development or an unconfigured website keeps the direct numeric QR for
offline access. The TV's displayed numeric address always works independently
of the public website, subject to the browser's network permissions.
Opening Studio is not required to keep advertising while the launcher process
and local editor are running. Disabling browser editing closes the server and
advertiser; local discovery can also be disabled separately in Editor settings.

## Finding multiple TVs

The public website runs discovery code in the user's browser, not on Vercel.
It checks remembered addresses and known Room `.local` bootstrap names directly.
Once it reaches a TV, that TV can supply a bounded list of other Room services it
heard using Bonjour. Every peer is checked directly before being labelled found.
A source-IP match or cached address is never treated as proof a TV is online.

The main page has one Find my TV action; QR, manual entry and wider search live
in connection help rather than appearing as separate primary choices. Saved TV
buttons verify the saved ID before opening an address, so a renegotiated local
name cannot silently select another saved TV.

The website never asks a server to enumerate or connect to private IPs. The
former public `/api/discovery` directory is retired with HTTP 410, accepts no
registrations and returns no addresses. The database migration drops its old
address table and clears its rate counters. The APK removes its retired cloud
registration secret when updated. Theme downloads remain a separate, optional
public API feature, requested when Themes is opened.

## Website domains and browsers

Vercel serves the website files over HTTPS. Requests to the TV originate inside
the phone/laptop browser on WiFi. The installed APK trusts the one website origin
compiled into `ROOM_PUBLIC_THEME_API_URL` for GET/OPTIONS of neutral discovery
metadata. Configuration endpoints keep their existing same-origin and parental
checks. CORS is not widened to allow arbitrary website access to settings.

For deployment, build the APK with the canonical HTTPS website's catalog URL.
Room discovery needs no Neon database or shared backend secret. Neon can still
back unrelated future website features. A Vercel preview hostname must match the
origin allowed by the APK to probe discovery; use one stable production domain.

Modern Chromium may request local-network permission for public HTTPS to local
HTTP probes. An ordinary webpage still cannot enumerate arbitrary mDNS services;
known names reach one TV, and the TV supplies local peer hints. Safari, router
multicast filters, guest WiFi/client isolation and other browser policies can
prevent automatic probing. The local address shown on the TV, QR, saved addresses, manual
address entry and optional bounded IP search are fallbacks. No claim is made
that automatic discovery works on every browser/router. Public HTTPS permission
compatibility must be tested on the intended browsers before release.

On the first Android visit in a browser session, the website opens a short
connection popup immediately. It does not send network probes on page load.
Continue initiates the first local fetch within the click handler; supported
browsers can then show their native local-network permission prompt. Other
platforms see this popup when following a TV QR link. Dismissed setup stays
dismissed for that tab's session, while connection help remains available.

Browser site permission and Android's permission for the browser app are
different. JavaScript can query supported site permission APIs, but it cannot
read or grant Android's Nearby devices / Local network app permission. Denied
site access gets specific site-settings guidance. Android connection help also
explains app permissions if listed. A failed request alone is never reported as
proof of a permission denial. DNS failures, WiFi isolation, VPNs and unavailable
TVs remain possible causes. Direct TV navigation blocked before HTML loads
cannot show a Room popup; this is why production QR links start at HTTPS.

Localhost stays on localhost in development. Local HTTP/LAN testing cannot
validate the production HTTPS permission prompt. The APK's trusted discovery
origin must match the deployed website before testing that flow.

## Network and performance

Bonjour uses the standard local multicast group 224.0.0.251, UDP 5353. The APK
holds a WiFi multicast lock while advertising; it does not create a second WiFi
network, change router DNS or require privileged Android permissions. A low
priority worker checks address/name changes every 15 seconds. Bonjour itself
handles local records, conflicts and removal. There is no public heartbeat and
no work added to launcher focus movement or drawing.

Dependencies are pinned in launcher/app/libs/checksums.json. Both Gradle and the
SDK-only builder consume the same jars, and the SDK builder verifies hashes.
JmDNS is Apache-2.0; SLF4J is MIT. License texts ship in APK assets/licenses.

## Support

The public homepage, install flow and linked help pages use Vercel Web Analytics
for page counts on an explicit path allowlist. The optional setup thank-you is
a self-reported confirmation, not an automatic TV installation check. Query parameters
and fragments are stripped from pageview events; QR TV addresses and local editor
routes are excluded. No analytics component is included in the TV's offline
editor. Discovery and configuration requests still go directly to the TV.

Set ROOM_SUPPORT_URL to your real Buy Me a Coffee HTTPS URL and rebuild the
website. Until configured, the support section is hidden. No Stripe secret key
is needed and no payment service or paid features are created by this code.
