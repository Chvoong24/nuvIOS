# nuvIOS

iOS-focused fork of Nuvio Mobile + IPTV. Kotlin Multiplatform with Compose Multiplatform UI,
hosted by a thin native SwiftUI shell. Android and desktop code is still in the tree.

## Read on demand

Don't load these up front; open the one the task needs.

| Need | File |
|---|---|
| Where a feature or file lives | `docs/CODEBASE_MAP.md` |
| How startup, navigation, playback, storage and sync work | `docs/ARCHITECTURE.md` |
| Build, test, and step-by-step change recipes | `docs/DEVELOPMENT.md` |
| Current work, open decisions, known problems | `.claude/handoff.md` |
| iOS VPN / Stalker portals / subtitle AutoSync | `docs/ios-in-app-vpn.md` / `docs/STALKER.md` / `docs/subtitle-autosync.md` |

## Layout

- Shared code: `composeApp/src/commonMain/kotlin/com/nuvio/app/` (`core/`, `features/`, `navigation/`)
- iOS `actual`s: `composeApp/src/iosMain/`, same package paths, usually `*.ios.kt`
- Distribution variants: `composeApp/src/iosFull/`, `composeApp/src/iosAppStore/`
- Swift shell and mpv player: `iosApp/iosApp/`
- iOS VPN core (Go, despite the folder name): `vpn-android/native/`

## Conventions

- No DI framework. State lives in `object XRepository` singletons exposing `StateFlow`.
- Platform code uses `expect`/`actual`, or an interface that Swift implements and registers with
  a Kotlin factory (`NuvioPlayerBridge`, `IosWireGuardBridge`).
- A changed `expect` needs its `actual` updated for iOS and Android (check `desktopMain` too).
  Code that differs by distribution needs both `iosFull` and `iosAppStore`.
- UI text goes in `composeApp/src/commonMain/composeResources/values/*.xml`. A name may appear in
  only one file per language; `checkDuplicateStrings` fails the build otherwise.
- Keep Live TV code in `features/livetv/` and edits to upstream Nuvio files small: this fork
  merges upstream regularly.
- Live TV preference keys and JSON formats are shared with the TV app's backups. Never rename them.

## Traps

- Xcode builds use `full`, set in `iosApp/Configuration/Config.xcconfig`. Terminal Gradle uses
  `local.properties` and falls back to `appstore` (no plugins, P2P or Usenet) if it isn't set there.
- A new `AppRoute` must also be registered in `navigationSavedStateConfiguration`
  (`AppNavigationSupport.kt`), or saving state while that screen is open fails.
- VPN routing must fail closed. Never fall back to a direct connection when protection is required.
- `local.properties` holds backend keys: don't print its values or commit it.
- `MPVKit/` is a separate, untracked git clone. The app uses the remote package pinned in
  `project.pbxproj`, so edits in `MPVKit/` do not reach the app.
- Several files exceed 2,000 lines (`MainAppContent.kt`, `LiveTvRepository.kt`,
  `LiveTvPreferences.kt`, `SportsRepository.kt`, `LiveTvSettingsPage.kt`). Grep for the symbol,
  then read a range.
- `README.md` says iOS has no in-app VPN. That is out of date; the code has one.

## Verify changes

Pick the narrowest check in `docs/DEVELOPMENT.md` that covers the change. If the sandbox blocks
Gradle or Xcode, give Chris the exact command instead of claiming the change was verified.
