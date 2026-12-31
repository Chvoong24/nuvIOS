# Architecture

How the main parts work together on iOS. For file locations, see [CODEBASE_MAP.md](CODEBASE_MAP.md).

## Overview

```
SwiftUI shell (iosApp)            tabs, navigation stacks, mpv, PiP, VPN runtime
    │  ComposeApp.framework
MainViewController.kt (iosMain)   Compose entry points, startup
    │
App → AppGate → MainAppContent    theme, sign-in/profile gate, destinations
    │
Screens → Repositories            object singletons exposing StateFlow
    │
expect/actual and Swift bridges   storage, HTTP, player, VPN
```

There is no dependency injection. A repository is a Kotlin `object` holding state in a `StateFlow`,
and screens collect that flow. Singletons live as long as the process, so state that belongs to a
profile must be reset or re-keyed when the profile changes.

## Startup

1. `iOSApp.swift` shows `ContentView.swift`, which hosts Compose view controllers.
2. `nuvioComposeViewController` in `MainViewController.kt` installs platform pieces: media pages,
   sharing, AutoSync preferences and Live TV preferences.
3. It then calls `LiveTvStartup.start()`, which starts sync, On Demand, recordings, reminders and sports.
4. `AppGate` handles sign-in and profile choice before the main content appears.

This function runs for every Compose controller, including pushed screens, so anything added to it
must be safe to call repeatedly. Live TV preferences must be installed before `LiveTvStartup` runs.

When playlists exist, the saved channel list loads about 10 seconds after the first screen is drawn,
unless a Live TV screen asks for it sooner. Avoid adding heavy work to startup.

## Navigation

- Routes are serializable `AppRoute` types in `navigation/Routes.kt`.
- `MainAppContent.kt` maps each route to a screen with `entry<SomeRoute>`.
- On iOS the native shell owns the navigation stacks. `NuvioNavigator` forwards navigation through
  callbacks to `ContentView.swift`, which creates a new controller with `ScreenViewController`.
- Without those callbacks, the Compose back stack is used directly.

Each pushed iOS screen is therefore its own Compose hierarchy. Share state through repositories or
route arguments, not composition locals or `remember`.

Large payloads don't go in routes. The caller stores a `PlayerLaunch` in `PlayerLaunchStore` and
passes only its ID in `PlayerRoute`. `StreamLaunchStore` works the same way.

## Playback

Movies and episodes:

```
Details → StreamRoute → StreamsRepository.load → stream chosen by hand or auto-play
        → PlayerLaunchStore.put → PlayerRoute → PlayerScreen
```

Live TV:

```
Channel tapped → openLiveChannel (MainAppContent) → LiveTvPlayback.prepare → PlayerRoute → PlayerScreen
```

Both use the same player:

- `PlayerScreenRuntime*.kt` splits one player runtime into extension files by concern.
  `PlayerScreenRuntimeState.kt` is the place to start.
- `PlatformPlayerSurface` is the `expect` composable. On iOS, `PlayerEngine.ios.kt` drives
  `NuvioPlayerBridge`, which `MPVPlayerBridge.swift` implements with mpv.
- `LiveTvPlayback` tracks which URLs belong to live channels and catch-up. Its `fallbackFor` and
  `backupChannel` functions pick what to try after a failure.

## Storage

| Data | Mechanism |
|---|---|
| Feature settings | `expect object XStorage`, with a platform `actual` |
| Per-profile keys | `ProfileScopedKey.of(...)` |
| Live TV settings | `LiveTvPreferences`: one key/value map, saved by iOS as JSON files |
| Live TV device-only settings | A second map in the same store, kept separate from synced data |
| Guide data | SQLite, through `EpgStore.ios.kt` |
| VPN profiles | iOS Keychain |

Live TV settings follow the TV app's keys and value formats so backups work in both apps. Renaming a
key or changing its encoding breaks existing backups. Which settings stay on the device is decided by
`LiveTvKeys.isDeviceLocalSettingKey`.

## Sync

These are separate systems:

| System | Syncs | Code |
|---|---|---|
| Nuvio account | Add-ons, library, progress, profile settings, collections | `core/sync/SyncManager.kt` |
| Google Drive backup | Live TV setup | `livetv/sync/LiveTvDriveSync.kt` |
| Setup Sync | Live TV setup, through the fork's own service | `livetv/sync/LiveTvCloudSync.kt` |
| Trakt, Simkl, MDBList | Watch history and lists | Each feature's package |

Drive backup and Setup Sync both use `LiveTvDriveSync.merge`, a three-way merge against the last
agreed copy. Setup Sync sends the Nuvio access token to the fork's service. See the
[handoff](../.claude/handoff.md) for its current state in this checkout.

`ForkService.kt` holds that service's address. Builds without `LIVETV_APP_KEY` use older or public
addresses for sync and sports data.

## Distributions and feature flags

`NUVIO_IOS_DISTRIBUTION` picks the source folder at build time, and `AppFeaturePolicy` holds the flags.

| | `full` | `appstore` |
|---|---|---|
| Plugins, P2P, Usenet | Yes | No |
| Custom server connections | Yes | No |
| YouTube trailers | Yes | No |
| In-app account deletion | No | Yes |

The lookup order is the Gradle property `nuvio.ios.distribution`, then the environment variable, then
`local.properties`, then `appstore`. `scripts/build-ios-wireguard.sh` reads **only the environment
variable**. `iosApp/Configuration/Config.xcconfig` sets it to `full`, and Xcode passes it to both build
scripts, which keeps them in agreement.

## VPN

The VPN runs inside the app and protects only selected requests. Go code in `vpn-android/native/`
provides the tunnel and a local proxy, `IosWireGuardRuntime.swift` controls it, and
`IosWireGuardNetworking.ios.kt` chooses the route for Kotlin requests and playback.

An unreadable or missing proxy configuration counts as "protection on, not ready", so requests fail
instead of going direct. Keep that rule in any new network path that should be protected. Coverage and
exceptions are listed in [ios-in-app-vpn.md](ios-in-app-vpn.md).
