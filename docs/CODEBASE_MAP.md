# Codebase map

Where things live. For how they work together, see [ARCHITECTURE.md](ARCHITECTURE.md).

Unless noted, paths are relative to `composeApp/src/commonMain/kotlin/com/nuvio/app/`.

## Top level

| Path | Contents |
|---|---|
| `composeApp/` | The app: shared Kotlin, UI, and platform implementations |
| `iosApp/` | Xcode project, Swift shell, mpv player, Live Activity widget, XCTests |
| `androidApp/` | Android application wrapper |
| `vpn-core/`, `vpn-android/` | VPN profile rules and Android VPN. `vpn-android/native/` (Go) also builds the iOS VPN library |
| `native/usenet/`, `native/dvr/` | Android packaging for the Usenet engine and recording commercial detector |
| `scripts/` | iOS dependency download, VPN library build, CI packaging |
| `gradle/libs.versions.toml` | Most dependency versions (a few are inline in `composeApp/build.gradle.kts`) |
| `iosApp/Configuration/Version.xcconfig` | App version and build number |

`PORT_PLAN.md` describes the original Android port. Use it for backup-format rules, not current layout.

## Source sets (`composeApp/src/`)

| Source set | Used for |
|---|---|
| `commonMain` | Shared logic and nearly all UI |
| `iosMain` | iOS implementations; `MainViewController.kt` is the Swift entry point |
| `iosFull` / `iosAppStore` | One is compiled, chosen by `NUVIO_IOS_DISTRIBUTION` |
| `fullCommonMain` | Plugins and in-app trailers, for `full` builds on both platforms |
| `iosIpa` | IPA build number, only with `-Pnuvio.ios.bundleBuildNumber=true` |
| `androidMain`, `androidFull`, `androidPlaystore` | Android equivalents |
| `nativeInterop/cinterop` | C bindings: sqlite3, CommonCrypto, app icon, torrent and Usenet engines |
| `commonTest`, `iosTest`, `androidHostTest`, `androidFullHostTest` | Tests |

## App shell

| File | Role |
|---|---|
| `App.kt`, `AppGate.kt` | Theme and image loading; sign-in and profile gate |
| `MainAppContent.kt` | Navigation destinations, app-wide actions, most cross-feature wiring |
| `MainTabsDestination.kt`, `RootTabHost.kt`, `AppScreenTab.kt` | Tabs |
| `*Destination.kt`, `*Destinations.kt` | Glue between a route and its screen |
| `navigation/Routes.kt`, `navigation/NuvioNavigator.kt` | Route types and navigation |
| `AppNavigationSupport.kt` | Route serialization and cleanup |

## Core

| Package | Role |
|---|---|
| `core/auth` | Account sign-in and session |
| `core/build` | `AppFeaturePolicy`: per-distribution feature flags |
| `core/network` | HTTP client, Supabase client, custom server configuration |
| `core/storage` | Profile-scoped keys, account data cleanup |
| `core/sync` | `SyncManager`, profile settings, credentials, media servers |
| `core/ui` | Theme, tokens and shared components. Look here before building a new one |
| `core/poster`, `core/i18n`, `core/format`, `core/time` | Custom posters, text and dates |

## Features (`features/`)

| To change | Start at |
|---|---|
| Home | `home/HomeScreen.kt`, `home/HomeRepository.kt`, `home/components/` |
| Title pages | `details/MetaDetailsScreen.kt`, `details/MetaDetailsRepository.kt`, `details/components/` |
| Finding and choosing streams | `streams/StreamsRepository.kt`, `StreamsScreen.kt`, `StreamAutoPlaySelector.kt` |
| Player | `player/PlayerScreen.kt`, `PlayerScreenRuntime*.kt`, `PlayerControls.kt` |
| Player settings | `player/PlayerSettingsRepository.kt` |
| Skip intro, seek thumbnails | `player/skip/`, `player/thumbs/` |
| Subtitle and audio sync | `autosync/`, `audiosync/` |
| Search | `search/SearchRepository.kt`, `SearchScreen.kt` |
| Library | `library/LibraryRepository.kt`, `LibraryScreen.kt` |
| Continue Watching, watched marks | `watchprogress/WatchProgressRepository.kt`, `watched/WatchedRepository.kt`, `watching/` |
| Downloads | `downloads/DownloadsRepository.kt`, `DownloadsScreen.kt` |
| Add-ons and catalogs | `addons/AddonRepository.kt`, `catalog/CatalogRepository.kt` |
| Collections | `collection/` |
| Release calendar | `calendar/` (the Live TV calendar is `livetv/calendar/`) |
| Profiles | `profiles/ProfileRepository.kt` |
| Trakt, Simkl, MDBList | `trakt/`, `simkl/`, `mdblist/`; shared parts in `tracking/` |
| TMDB metadata | `tmdb/` |
| Plex, Jellyfin, Emby, Silo | `servers/ServerRepository.kt` and one folder per server |
| Debrid, Usenet, P2P | `debrid/`, `usenet/`, `p2p/` |
| Plugins | `plugins/`, plus `fullCommonMain` for the runtime |
| Watch party | `party/PartyRepository.kt`, `PartyScreen.kt` |
| Settings | `settings/SettingsScreen.kt`, `SettingsModels.kt` (page tree), `*SettingsPage.kt` |
| Settings search | `settings/SettingsSearch.kt` |

Smaller packages: `auth`, `cloud`, `membership`, `notifications`, `sharing`, `shuffle`, `trailer`,
`updater`, `watchstats`.

## Live TV (`features/livetv/`)

The largest feature: about 315 files and 75,000 lines in `commonMain`.

| Area | Start at |
|---|---|
| Channels, playlists and guides | `data/LiveTvRepository.kt` |
| All Live TV settings and user state | `data/LiveTvPreferences.kt`; types in `model/LiveTvModels.kt` |
| Source parsing | `data/M3uParser.kt`, `XtreamClient.kt`, `XmltvParser.kt`, `AddonChannels.kt` |
| Stalker/Ministra portals | `stalker/StalkerGateway.kt` |
| Channel launch, fallback and backup channels | `player/LiveTvPlayback.kt` |
| Catch-up | `player/LiveTvCatchup.kt`, `data/CatchupUrlBuilder.kt` |
| Main screen, guide, channel management | `ui/LiveTvScreen.kt`, `LiveTvGuideScreen.kt`, `LiveTvManageScreen.kt` |
| Controls over the player | `ui/LiveTvPlayerOverlay.kt`; hooks in `player/PlayerScreenRuntimeLiveTv.kt` (outside `livetv/`) |
| Settings UI | `ui/LiveTvSettingsPage.kt` |
| Live TV rows on Home | `home/HomeRows.kt`, `HomeLiveRowSection.kt` |
| On Demand | `ondemand/OnDemandRepository.kt`, `ui/OnDemandScreen.kt` |
| Recordings | `record/LiveTvRecorder.kt`, `LiveTvRecordingScheduler.kt`, `ui/RecordingsScreen.kt` |
| Multiview | `multiview/MultiviewScreen.kt`, `MultiviewSession.kt` |
| Sports data | `sports/SportsRepository.kt`, `SportsFeeds.kt`, `SportsCatalog.kt` |
| Matching games to channels | `sports/SportsMatcher.kt` |
| Sports UI | `ui/sports/SportsScreen.kt`, `SportsGameScreen.kt` |
| Live TV calendar | `calendar/CalendarRepository.kt`, `ui/CalendarScreen.kt` |
| Drive backup and Setup Sync | `sync/LiveTvDriveSync.kt`, `sync/LiveTvCloudSync.kt` |
| Background startup | `LiveTvStartup.kt` |

## iOS

Swift, in `iosApp/iosApp/`:

| File | Role |
|---|---|
| `iOSApp.swift` | App entry point |
| `ContentView.swift` | Native tabs, navigation stacks, Compose hosting, profile switcher |
| `Player/MPVPlayerBridge.swift` | mpv playback; implements `NuvioPlayerBridge` |
| `Player/PlayerPictureInPictureController.swift`, `NowPlayingController.swift`, `PlayerAudioSessionController.swift` | PiP, lock screen, audio session |
| `Networking/IosWireGuardRuntime.swift` | WireGuard and OpenVPN runtime |
| `OrientationLockCoordinator.swift`, `SystemUI.swift` | Rotation and system bars |

Kotlin, in `composeApp/src/iosMain/kotlin/com/nuvio/app/`:

| File | Role |
|---|---|
| `MainViewController.kt` | Compose entry points and iOS startup |
| `features/player/PlayerEngine.ios.kt`, `PlayerBridge.kt` | iOS player surface and Swift contract |
| `features/settings/IosWireGuardBridge.kt`, `IosWireGuardNetworking.ios.kt` | VPN contract and request routing |
| `features/settings/PlatformVpnProfilesRow.ios.kt` | VPN settings UI |
| `features/livetv/LiveTvPreferencesIos.kt` | Live TV settings storage |
| `features/livetv/data/EpgStore.ios.kt`, `IosSqlite.kt` | Guide database |
| `features/livetv/ui/IosMediaPages.kt`, `IosMusic*.kt`, `IosYouTube*.kt` | NuTube and Music, currently switched off in `installIosMediaPages()` |

## Finding things

```sh
# Definition of a type
grep -rnE '(class|object|interface) StreamsRepository\b' composeApp/src

# Every platform implementation of an expect declaration
grep -rnE 'actual .*PlatformPlayerSurface' composeApp/src

# From text on screen to the code: find its string name, then its uses
grep -rn 'Text you see' composeApp/src/commonMain/composeResources/values
grep -rn 'Res.string.the_name' composeApp/src

# Tests for a feature
find composeApp/src -path '*Test/*' -path '*livetv*' -name '*Sports*'
```
