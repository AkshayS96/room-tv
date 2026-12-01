# Local discovery verification, 2026-11-13

Installed Room 0.9.3/code15 (`com.room.tv`) on MiTV-AXSO0, serial omitted in public notes,
Android 9, at TV_LAN_IP. The existing development signing key was used for the
optimized local-release APK. Hardware acceleration remains enabled.

## Final behavior verified

- `room.local:4317` resolved over Bonjour and served the actual TV editor.
- The TV’s neutral discovery response included its stable ID, display name,
  negotiated local address and local peer list.
- Starting at `localhost:4317/#connect` redirected to the laptop’s LAN origin.
  Next dev resources were allowed at that origin and the button hydrated.
- Find my TV displayed MiTV-AXSO0 and completed in 741 ms in one measured browser
  run. The native HTTP request itself took 49 ms in that run. This is a local test,
  not a guarantee for every browser/router or a cold DNS lookup.
- Browser resource timing showed only
  `http://room.local:4317/api/discovery` for discovery. No website/backend address
  lookup was made. Selecting the card opened `http://room.local:4317/` and the
  editor reported TV connected, with Apply changes disabled.
- The website remembered the TV and its ID. Selecting the saved card rechecked
  the TV identity and opened its connected editor.
- The retired website address API returned HTTP 410. Its local database table
  and obsolete local discovery key were removed. The APK no longer sends public
  presence/heartbeat requests and removes its retired registration secret.
- TV layout revision 33 and applied revision 33 remained intact. No layout, app
  cleanup, Home choice or parent-policy action was issued during final checks.
- Final process 10809 remained running, with no crash records for that process.

## Release issues found and fixed

JmDNS attempted a reverse lookup while initializing its local interface. The
address now carries its known host label to avoid external reverse DNS delays.

The first optimized test exposed Android EnumMap reflecting a values() method
that R8 had stripped from a JmDNS enum. Both build paths now retain the library’s
enums. `scripts/check-apk.py` checks the final optimized DEX for the enum factory,
alongside SDK order, target SDK and hardware acceleration. The final APK passed.

## Automated checks

41 web tests passed, covering local name validation, bounded scan targets, peer
hints, hostile redirect payloads, retirement of the public address directory,
local database cleanup and localhost redirect scope. Existing direct API,
cleanup/theme, state and parent checks passed, plus 8 Bonjour metadata checks.
The real HTTP parser now accepts discovery OPTIONS; cross-origin settings remain
blocked. TypeScript, editor bundling, optimized APK build/signing and the Next
production build passed.

One physical TV was tested. Bonjour conflict negotiation supplies room-1.local,
room-2.local, etc. and peer metadata is validated, but multiple physical TVs were
not exercised in this run. No public site was deployed and public HTTPS browser
permission behavior remains to be tested before a broad compatibility claim.

## Follow-up: localhost and favicons (0.9.4/code16)

Removed the local preview redirect. Verified HTTP 200 with no Location header at
localhost:4317. Added a strict development-only discovery-origin helper: loopback
origins on the development port are allowed only for GET/OPTIONS discovery. The
production-mode helper rejects them, and localhost still cannot read the TV
session or mutate its configuration. These rules are exercised in the direct
API tests.

Installed optimized Room 0.9.4/code16. In the browser, Find my TV at localhost
completed in 518 ms and stayed on localhost; the only discovery request was to
room.local. Selecting the actual card opened the connected TV editor. Native
layout revision 33/applied 33 remained intact, with Kids Home still off.

Added the same Room SVG favicon, multi-size ICO and 180px Apple touch icon to the
Next metadata and offline editor HTML/assets. Verified icon tags in both live
browser pages and HTTP 200 with image/svg+xml or image/x-icon from both hosts.
The icons are included locally in the APK and need no image service.

Final checks: 39 web tests, 103 direct-API checks, 45 cleanup/theme checks, 8 state
checks, 39 parent checks and 8 Bonjour metadata checks passed, with TypeScript,
editor bundling, Next production build, optimized APK signing and final DEX/SDK
checks. Gradle lint and a public HTTPS deployment were not run.

The 0.9.4 APK update cleared this firmware’s default Home preference. Verified
that no Home was selected, restored `com.room.tv/.MainActivity`, and confirmed
Room is selected with the previous launcher still installed and recorded. Final
process 11198 had no crash records. Connection help was checked at 390×844 and
closed with Escape. A full reload cleared a transient development manifest-read
error encountered during a rebuild; the final website returned HTTP 200 and its
interactive controls worked.

Public-source note: TV_LAN_IP and LAPTOP_LAN_IP are placeholders for the current
addresses shown on your own devices. Physical-device serial numbers are omitted.
