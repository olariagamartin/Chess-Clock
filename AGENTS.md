# Chess Clock - AI Project Context

This file is a portable project overview and working guide for AI coding assistants. Treat the source code and Gradle configuration as authoritative if this summary becomes outdated.

## Project

- Native Android chess-clock app; the only Gradle module is `app`.
- Kotlin, Android Views/XML, View Binding, AndroidX Fragments, Navigation, Lifecycle ViewModels/LiveData, Room, and Kotlin Coroutines.
- Application ID and Kotlin package: `com.themarto.chessclock`.
- Current app version: `1.2.3` (`versionCode` 14); `minSdk` 21, `compileSdk` 35, `targetSdk` 36.
- The app supports two-player chess clocks, presets and user-defined clocks, per-move increment, pause/restart, themes, and configurable sound, vibration, low-time warning, and clock font size.
- User-facing strings have translations under `app/src/main/res/values-*` (German, Spanish, French, and Portuguese); keep new UI text in Android string resources and update translations as appropriate.

## Source map

Main source root: `app/src/main/java/com/themarto/chessclock/`.

- `MainActivity.kt`: activity host and theme setup.
- `clocks/`: active two-player clock UI and `ClocksViewModel`; countdown and turn behavior live here.
- `clock_list/`: saved/preset clock list and selection/deletion UI.
- `create_edit_clock/`: create and edit clock flows.
- `database/`: Room `ChessClock` entity, DAO, and database initialization/default data.
- `select_theme/`: theme selection and theme utilities.
- `SettingsFragment.kt`: user preferences stored in `SharedPreferences`.
- `utils/`: countdown timer, time formatting/picking, and shared UI helpers.
- `app/src/main/res/layout/`: XML layouts used with View Binding.
- `app/src/main/res/navigation/nav_graph.xml`: fragment destinations and navigation arguments.

Clock durations and increments are stored as milliseconds. Room currently uses database version 1 and seeds default clocks on database creation. Preserve existing saved data when changing the schema; add a proper migration for schema-version changes.

## Build and test

The project uses the Gradle wrapper (Gradle 8.9), Android Gradle Plugin 8.7.3, Kotlin 1.9.24, and Java 17 in CI. On Windows, use the checked-in wrapper:

To compile the application

```powershell
.\gradlew.bat assembleDebug
```

the output is generated at .\app\build\outputs\apk\debug\app-debug.apk
to install in a connected device run

```
adb install .\app\build\outputs\apk\debug\app-debug.apk
```

Instrumented tests require a connected Android device or emulator:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Current unit and instrumented tests are example smoke tests, not comprehensive coverage. Run the smallest relevant test/build task for a change and report when device-dependent tests could not be run.

## Implementation guidance

- Follow the existing Kotlin, Android Views, XML, View Binding, Fragment, ViewModel, LiveData, Room, and coroutine patterns; avoid introducing a new architecture or dependency without a clear need.
- Keep Android UI changes in the relevant Fragment/ViewModel and XML layout, and use lifecycle-aware observation (`viewLifecycleOwner`) where applicable.
- Access persistent clock data through the Room DAO/database and keep database work off the main thread.
- Preserve timer state transitions (`NOT_STARTED`, `RUNNING`, `PAUSED`), player-turn behavior, move increments, and time-up behavior when changing clock logic.
- Use Android string resources rather than hard-coded user-visible text. Follow existing resource naming and localization patterns.
- Avoid editing generated output or caches such as `app/build/` and `.gradle/`.

## Signing and sensitive local files

- Never print, copy, commit, or expose signing keys, passwords, or other credentials.
- `local.properties` is machine-local and may contain release-signing properties; do not overwrite it or include its contents in reports.
- Release builds require signing configuration. CI creates a signed APK and app bundle when a `v*` tag is pushed; do not change release signing or publish behavior unless the task specifically requires it.
- Treat any keystore, encoded keystore, or credential file in the workspace as sensitive; do not add it to version control.
