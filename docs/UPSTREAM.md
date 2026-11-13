# Upstream attribution

Room is an independent adaptation of the native Android TV launcher in
[Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv), based on commit
`deba47ca1eac7abe3fef0f73ddaf5ae6fb86c1af`.

The launcher and its original copyright notice remain under the MIT licence
in `LICENSE` and `launcher/UPSTREAM-LICENSE`. The bundled Outfit typeface uses
the SIL Open Font License in `launcher/FONT-LICENSE-OFL.txt`. Fluent artwork
retains the notice in `launcher/ICONS-LICENSE-FLUENT-EMOJI.txt`.

Room adds an independently branded local browser editor and Bonjour discovery. This is intentionally a separate project: upstream's reference
launcher excludes network access. Room is not affiliated with CleanYourTV.

A GitHub fork is optional. This source tree can be published to a new repository.
Keep these notices in source and distributions. If contributing to the original
launcher, use a separate upstream checkout and follow its contribution rules.

## QR generation

`web/server/vendor/qrcode/core` is the QR encoder from `qrcode` v1.5.4
(soldair/node-qrcode, MIT), with its licence kept beside the source. Its
`segments.js` import points to the adjacent vendored `dijkstrajs` v1.0.3
(MIT), whose licence is also included. Only the encoder is used; no external
QR service receives pairing codes or device credentials.

## Local discovery

Bonjour support uses unmodified JmDNS 3.6.3 (Apache-2.0), with SLF4J API and no-op
provider 2.0.17 (MIT). Pinned jars and SHA256 hashes are recorded under
`launcher/app/libs`. License texts are bundled in `assets/licenses` in the APK.
No discovery or QR service receives TV addresses.
