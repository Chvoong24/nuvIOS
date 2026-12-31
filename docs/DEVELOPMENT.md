# Development guide

Run commands from the repository root. [ios-unsigned-ipa.md](ios-unsigned-ipa.md) covers packaging and
sideloading; the version numbers quoted there are out of date, so check
`iosApp/Configuration/Version.xcconfig`.

## Setup

- Xcode, with a simulator runtime installed
- JDK 17. The Xcode build phase uses `JAVA_HOME` if set, otherwise Homebrew's `openjdk@17`
- An Android SDK, set as `sdk.dir` in `local.properties`
- CMake, and the exact Go version named by `expected_go` in `scripts/build-ios-wireguard.sh`
- `local.properties` with `NUVIO_SUPABASE_URL` and `NUVIO_SUPABASE_ANON_KEY`. `LIVETV_APP_KEY` is
  optional for development

A `full` build also needs the pinned engines:

```sh
./scripts/prepare-ios-dependencies.sh
```

## Build and run

In Xcode, open `iosApp/iosApp.xcodeproj` and run the `iosApp` scheme. This builds the Kotlin framework
and the VPN library for you.

From the terminal:

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'generic/platform=iOS Simulator' ARCHS=arm64 \
  -derivedDataPath "$PWD/build/ios-derived-data" CODE_SIGNING_ALLOWED=NO build
```

Both build `full`, set by `NUVIO_IOS_DISTRIBUTION` in `iosApp/Configuration/Config.xcconfig`. For an
App Store build, add `NUVIO_IOS_DISTRIBUTION=appstore` to the `xcodebuild` arguments; an exported
variable doesn't override the file.

Gradle commands run directly don't read that file. Add `NUVIO_IOS_DISTRIBUTION=full` to
`local.properties` so they check the same variant.

## Check a change

Use the narrowest check that covers what you changed.

| Changed | Command |
|---|---|
| Shared or iOS Kotlin | `./gradlew :composeApp:compileKotlinIosSimulatorArm64` |
| Shared logic with tests | `./gradlew :composeApp:testAndroidHostTest -Pnuvio.android.distribution=full --tests 'com.nuvio.app.features.livetv.*'` |
| iOS-specific Kotlin | `./gradlew :composeApp:iosSimulatorArm64Test --tests '*StalkerTransportIosTest*'` |
| String resources | `./gradlew :composeApp:checkDuplicateStrings` |
| Swift | Build the `iosApp` scheme |
| Swift subtitle playback | Run the `SubtitleTests` scheme's tests |
| Go VPN code | `(cd vpn-android/native && go test ./...)` |
| `AppFeaturePolicy`, `iosFull` or `iosAppStore` | Compile once with each `-Pnuvio.ios.distribution=` value |

The `iosApp` scheme has no tests, so building it is not a test run. Player, PiP, VPN, background and
download changes need a check on a real device.

## Recipes

### Add a Live TV setting

Follow `autoBackupChannel` as an example:

1. Add a field with a default to `LiveTvSettings` in `livetv/model/LiveTvModels.kt`.
2. Add a key to `LiveTvKeys` in `livetv/data/LiveTvPreferences.kt`.
3. In that file, read the key where `LiveTvSettings` is built and write it where settings are saved.
4. If it should stay on this device, include it in `LiveTvKeys.isDeviceLocalSettingKey`.
5. Add the control to `livetv/ui/LiveTvSettingsPage.kt` and its text to a `strings_livetv_*.xml` file.

If the TV app already has the setting, use its key name and format.

### Add a screen

1. Add a `@Serializable` route to `navigation/Routes.kt`.
2. Register it in `navigationSavedStateConfiguration` in `AppNavigationSupport.kt`.
3. Add its `entry<YourRoute>` in `MainAppContent.kt`.
4. If it holds resources, release them in `disposeRouteResources`.
5. On iOS, check pushing it, the back swipe, and returning after the app was in the background.

### Add a settings page

1. Add it to the `SettingsPage` enum in `settings/SettingsModels.kt` with its parent.
2. Render it from `settings/SettingsScreen.kt`.
3. Add entries to `settings/SettingsSearch.kt` so people can find it.

### Add platform-specific behavior

1. Declare the smallest useful `expect` in `commonMain`.
2. Add `actual`s in `iosMain` and `androidMain`, and check `desktopMain`.
3. If iOS needs Swift, define a Kotlin interface and factory in `iosMain` and register the Swift
   implementation. `PlayerBridge.kt` with `MPVPlayerBridge.swift` is the model to copy.

### Fix a playback problem

1. Decide whether it affects every stream, only Live TV, or only one source type.
2. Every stream: start at `MPVPlayerBridge.swift` and `PlayerEngine.ios.kt`.
3. Live TV: start at `LiveTvPlayback.kt`, then `PlayerScreenRuntimeLiveTv.kt`.
4. One source type: start at its client or parser in `livetv/data/` or `livetv/stalker/`.
5. Retest with the VPN off, on, and required but disconnected.

## Working with Claude

Say which mode you want, and name the feature or file if you know it:

| You want to | Ask something like |
|---|---|
| Learn | "Walk me through how backup channels are picked. Don't change anything." |
| Write it yourself | "I want to add a channel sort option. Tell me where to start and review what I write." |
| Get a review | "Review my uncommitted changes for bugs." |
| Delegate | "Implement this in `SportsMatcher.kt` only, with a test." |
| Continue later | "Update the handoff," then next time, "Resume from the handoff." |

Start a new session for an unrelated task so old context doesn't slow the work down.

## Keeping these docs useful

- `CLAUDE.md` loads in every session, so keep it short and put detail in `docs/`.
- Update the map when a feature moves, and the architecture guide when a flow changes.
- Refer to files and symbols, not line numbers.
- Put temporary status only in `.claude/handoff.md`.
