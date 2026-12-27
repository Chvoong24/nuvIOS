# iOS core parity – build 244

- Upstream Android Mobile main: `733eac3782484ae588450ce615a1f743b951a48c`.
- Retains the core merge and catalog/download-signature regression tests used for build 243.
- NuTube and Music remain unavailable on iOS, as in build 242. The experimental media implementation is retained separately on `port/mobile-main-nutube-music`, not included in this candidate.
- Retains playlist stream-format controls, cached playlist/catalog retention, provider category ordering, channel/group reorder, sports updates, sync confirmation and download error improvements.
- Fixes local downloaded playback when app VPN protection is enabled but the tunnel is unavailable. Local file and local subtitles remain playable. Every remote source still needs the protected proxy; offline playback disallows network references and protocols.

Recommended device testing: download an authorized VOD with a local subtitle, disconnect the VPN and enable Airplane Mode, then play from Downloads and seek; verify playback instead of a VPN error. Restore connectivity and confirm a remote stream remains blocked when protection is on but the VPN is unavailable; reconnect and retry. Regression-test Live TV, VOD, Sports Hub and profile sync. Native XCTest fixture checks are included; a successful unsigned IPA build does not imply those tests ran.
