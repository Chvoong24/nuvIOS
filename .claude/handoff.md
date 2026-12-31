# Handoff

Last updated: 2026-12-30

Temporary working state. Check it against `git status` and the code before relying on it. Replace old
entries instead of adding a log.

## Current objective

A regular Nuvio experience on iOS plus IPTV (mainly sports) plus Chris's own visual and metadata
changes, using Chris's existing Nuvio account. The project has moved out of iCloud; next is rebuilding it
from the new folder, then testing a real IPTV source.

## State

- The project is in `~/Developer/nuvIOS`. It was in `~/Desktop/nuvIOS`, which synced to iCloud. Any
  `~/Desktop/nuvIOS` folder left now is an empty shell from an old Claude session and can be deleted.
- Branch `iptv`, at `1a8f7e862`, the same commit as `iptv-ios/main`. App version `1.1.0-beta.10`, build 244.
- PRs usually target `cmp-rewrite`, which tracks base Nuvio. `iptv` is more than 5,000 commits ahead of
  it, so choose the target deliberately before opening one.

Uncommitted changes:

| Path | Change |
|---|---|
| `composeApp/.../livetv/sync/LiveTvCloudSync.kt` | Setup Sync is disabled on iOS so the Nuvio sign-in token isn't sent to the third-party sync service |
| `scripts/build-ios-wireguard.sh` | Adds Homebrew and Go to `PATH`; accepts any Go 1.27.x instead of exactly 1.27.3 |
| `CLAUDE.md`, `docs/CODEBASE_MAP.md`, `docs/ARCHITECTURE.md`, `docs/DEVELOPMENT.md` | New documentation |
| `.claude/` | This file, local settings, and a patch of older Xcode project changes in `backup/` |
| `MPVKit/` | Separate clone; not used by the app build |

## Decisions in effect

- Setup Sync stays off on iOS, for the token reason above. Google Drive backup is separate and unaffected.
- Focus is iOS. Android TV is only an option for later, and would start from the separate TV app
  (`homelessbrian/NuvioPlusIPTV`), not this repo's touch-only Android app.
- Keep the Android code: the iOS VPN is built from `vpn-android/native/`, and CI runs the shared tests
  through the Android build.
- `local.properties` points at the official Nuvio server so existing accounts work.
- Family installs: Chris chose free SideStore, piloted on their own iPhone first. If it doesn't refresh
  twice in a row without a laptop, switch to a paid Apple Developer account with ad hoc signing.
  SideStore's latest release is an alpha, with an open pairing issue on iOS 26.4+.
- Chris enters IPTV logins in the app themself. Never ask for them in chat or take screenshots of them.
- NuTube and Music are switched off on iOS in `installIosMediaPages()`. This came from upstream build 244.
- The iOS VPN script accepts any Go 1.27.x, so Chris can keep Go updated. `go.mod` sets the minimum
  (1.27.3). Before allowing 1.28, test a build and a VPN connection.

## Known problems

1. **Local and CI Go patch versions differ.** Chris has 1.27.5; the workflows install 1.27.3. Both pass
   the script's check. If a VPN bug appears in only one build, compare Go versions first.
2. **Terminal builds need `JAVA_HOME`.** Set it to
   `/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`. Xcode finds that JDK by itself.
3. **Local builds default to `appstore`.** `NUVIO_IOS_DISTRIBUTION` isn't in `local.properties` or the
   Xcode project, so plugins, P2P and Usenet are missing unless it is set.
4. **`LIVETV_APP_KEY` isn't in `local.properties`.** Unless it is set in the environment, sports data
   uses the public addresses.
5. **`README.md` is out of date** about the iOS VPN, and it lists Setup Sync, which is off here.
6. **`Docs` and `docs` both exist on `cmp-rewrite` and `dev`.** macOS merges them into one folder, so
   switching from those branches can bring back the wrong case. On `iptv`, only `docs` is tracked. If
   `git status` shows new files under `Docs/`, rename the folder to `docs` before committing.

7. **Keep the project out of iCloud.** On the Desktop, iCloud left about 1,580 ` 2` copies in
   `composeApp/build`, and the app crashed at launch with `Resource with ID='string:app_brand_name' has
   more than one file`. If that error returns, delete `composeApp/build`, then Clean Build Folder in Xcode.
8. **There may be no off-machine backup.** The uncommitted changes are no longer in iCloud. Unless Time
   Machine covers `~/Developer`, they exist only on this Mac until they are committed and pushed.

## Verification

- 2026-12-30: Chris ran `:composeApp:compileKotlinIosSimulatorArm64` with JDK 17: BUILD SUCCESSFUL.
- 2026-12-30: Chris built and ran the app in Xcode on the iPhone 18 Pro simulator (iOS 27.2) after the
  clean. Signed-in Home, Sports (live scores) and the empty Live TV and Guide screens load. This was in
  the old Desktop folder.
- 2026-12-30: After the move, the branch, commit and uncommitted changes are intact and `git fsck
  --connectivity-only` reports no problems. `composeApp/build` is gone, so the next build is a full one.
- Not yet checked: that the app builds and runs from `~/Developer/nuvIOS`.
- Not yet checked: adding a playlist, playing a stream, and that Setup Sync shows as unavailable.
- Not yet run: tests, a build for a real iPhone, and a `full` build. Claude's sandbox can't run Gradle because
  it can't write to `~/.gradle`, so Chris runs these.

## Pending decisions for Chris

- Which distribution to develop against. `full` matches the released IPA.
- Whether to commit the documentation, and whether to ignore `MPVKit/` and `.claude/settings.local.json`.

## Next steps

1. Open `iosApp` from `~/Developer/nuvIOS` in Xcode (not from Recents), then build and run it.
2. Chris adds an IPTV source; check that channels load, a stream plays and Sports finds matching channels.
3. Decide which extras to hide (On Demand, Recordings, Multiview, Calendar, VPN). Hide, don't delete.
4. Build an unsigned IPA (`docs/ios-unsigned-ipa.md`) and start the SideStore pilot.
5. Start the visual and metadata changes in small commits.
