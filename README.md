# Disturb Me

An Android app that interrupts you at the moments you choose in advance: on time for the 5 waqt salah, or when you've spent too long on Facebook, YouTube or TikTok. Bangla and English. Free. All data stays on the phone.

- **What we're building:** [`disturb-me-feature-plan.md`](./disturb-me-feature-plan.md)
- **How and in what order:** [`execution.md`](./execution.md) (phases, tasks, progress)
- **How to contribute:** [`CONTRIBUTING.md`](./CONTRIBUTING.md)

## Requirements

- JDK 17 (`brew install openjdk@17`, or the JDK bundled with Android Studio)
- Android SDK with platform 37 (Android Studio, or `sdkmanager "platforms;android-37.2"`)
- `local.properties` with `sdk.dir=/path/to/android/sdk` (Android Studio creates it)

## Build and run

```bash
./gradlew assembleDebug             # debug APK (app ID ends in .debug, has the developer menu)
./gradlew installDebug              # install on a connected phone or emulator
./gradlew assembleStaging           # release-like build (R8 on) that still has the developer menu
./gradlew bundleRelease             # Play Store bundle (signed if keystore.properties exists)
```

## Check

```bash
./gradlew spotlessCheck detekt      # formatting (ktlint) and static analysis
./gradlew lintDebug                 # Android Lint (fails on hard-coded text or missing Bangla)
./gradlew testDebugUnitTest         # unit, Robolectric UI and screenshot tests
./gradlew :app:verifyRoborazziDebug # screenshots match the committed images
```

`./gradlew spotlessApply` fixes formatting. `./gradlew :app:recordRoborazziDebug` re-records screenshots after an intended UI change.

## Build variants

| Variant | App ID | R8 | Developer menu | Signed with |
| --- | --- | --- | --- | --- |
| `debug` | `com.devzakaria.disturbme.debug` | off | yes | debug key |
| `staging` | `com.devzakaria.disturbme.staging` | on | yes | debug key |
| `release` | `com.devzakaria.disturbme` | on | no | upload key (`keystore.properties`) |

All three install side by side on one phone.

## Release signing

Google Play re-signs the app (Play App Signing); we sign uploads with an **upload key**. Copy `keystore.properties.example` to `keystore.properties` and fill it in, or set `DM_KEYSTORE_FILE`, `DM_KEYSTORE_PASSWORD`, `DM_KEY_ALIAS` and `DM_KEY_PASSWORD` in CI. Neither the `.jks` file nor `keystore.properties` is ever committed. Back the key up somewhere safe outside this folder.

## Project structure

```
app/                 Application, MainActivity, navigation shell, developer menu
build-logic/         Gradle convention plugins (shared module setup)
core/                common, model, designsystem, ui, i18n, database, datastore, data
feature/             onboarding, home, prayer, rules, insights, settings (one per screen area)
engine/              scheduler, prayer, monitor, disturb, strictness (background work)
config/detekt/       static-analysis rules
gradle/libs.versions.toml   every dependency version
```

## Stack

Kotlin 2.4 · Jetpack Compose (Material 3) · Hilt · Navigation Compose (type-safe routes) · Coroutines and Flow · Room · DataStore · WorkManager · AlarmManager · Adhan (offline prayer times). Tests: JUnit 4, Truth, Turbine, MockK, Robolectric, Roborazzi. min SDK 26, target and compile SDK 37.

Fonts (bundled, SIL Open Font License, texts in `core/designsystem/licenses/`): Plus Jakarta Sans (Latin), Hind Siliguri (Bangla), Amiri (Arabic).

Prayer times: [Adhan](https://github.com/batoulapps/adhan-java) (MIT), calculated offline. Bangladesh districts and upazilas: [bangladesh-geocode](https://github.com/nuhil/bangladesh-geocode) (MIT, see `core/data/licenses/`).

## Design system

Everything visual lives in `core/designsystem` (theme, tokens, components, icons) and `core/ui` (prayer and rule pieces). Open **Developer menu → Component catalogue** in a debug build to see every component; `core/ui/src/test/screenshots/` holds the same page in light, dark, Bangla and 200% text.

## Network note

`settings.gradle.kts` lists Google's mirror of Maven Central before Maven Central itself, because on some networks Maven Central answers 403 to Java clients over IPv6. It's harmless elsewhere.
