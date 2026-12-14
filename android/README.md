# BG Chess for Android

Native Kotlin + Jetpack Compose port of the browser game on the `main` branch.

## Layout

- `engine/`: pure Kotlin chess rules, notation, computer player and clock. It's a
  plain JVM included build, so it builds and tests without the Android SDK.
- `app/`: the Compose app "BG Chess" (application id `com.bgbabith.chess`, Kotlin package
  `com.chessgui`, minSdk 26, targetSdk 35).

## Build

Open this `android/` folder in Android Studio (Ladybug or newer, JDK 17+), let
Gradle sync, then run the `app` configuration on a device or emulator.

From the command line (needs the Android SDK; set `sdk.dir` in `local.properties`
or `ANDROID_HOME`):

```bash
./gradlew :app:assembleDebug
```

Engine tests (no Android SDK needed):

```bash
./gradlew -p engine test
```

## Credits

Fredoka font: SIL Open Font License, see `app/src/main/assets/licenses/fredoka-OFL.txt`.
