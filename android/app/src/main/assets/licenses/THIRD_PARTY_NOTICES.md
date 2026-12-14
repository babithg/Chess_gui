# Third-party notices

This app is original code, plus the third-party assets and libraries listed
below. Everything here allows commercial use and modification. Full licence
texts are in `app/src/main/assets/licenses/`, and the app shows this list under
**Settings → Open-source licences**.

## Assets shipped in the app

### Chess piece images
- **What:** the 12 piece drawables `app/src/main/res/drawable/piece_*.xml`,
  converted to Android vector drawables from `pieces/*.svg` in the repository root.
- **Author:** Colin M.L. Burnett ("Cburnett"), 2006.
- **Source:** Wikimedia Commons, standard 45×45 chess piece set
  (for example https://commons.wikimedia.org/wiki/File:Chess_klt45.svg and
  https://commons.wikimedia.org/wiki/File:Chess_nlt45.svg; one file per piece).
- **Licence:** the author offers these files under a choice of BSD, GFDL, GPL
  and CC BY-SA 3.0. This app uses them under the **BSD 3-Clause** licence.
- **Changes:** converted from SVG to Android vector drawables; no change to the
  artwork.
- **Licence text:** `assets/licenses/cburnett-pieces-BSD-3-Clause.txt`

### Fredoka font
- **What:** `app/src/main/res/font/fredoka.ttf` (variable font).
- **Author:** The Fredoka Project Authors.
- **Source:** https://github.com/hafontia/Fredoka-One (Google Fonts: https://fonts.google.com/specimen/Fredoka)
- **Licence:** SIL Open Font License 1.1.
- **Licence text:** `assets/licenses/fredoka-OFL.txt`

### Sounds
No audio files are shipped. All sounds are generated in code (`Sound.kt`).

## Libraries shipped in the app

All under the **Apache License 2.0** (`assets/licenses/apache-2.0.txt`).

| Library | Source |
| --- | --- |
| AndroidX Core KTX (`androidx.core:core-ktx`) | https://developer.android.com/jetpack/androidx/releases/core |
| AndroidX Activity Compose (`androidx.activity:activity-compose`) | https://developer.android.com/jetpack/androidx/releases/activity |
| AndroidX Lifecycle Compose and ViewModel Compose (`androidx.lifecycle:*`) | https://developer.android.com/jetpack/androidx/releases/lifecycle |
| Jetpack Compose UI, Graphics, Foundation, Animation, Runtime (`androidx.compose.*`, via Compose BOM) | https://developer.android.com/jetpack/androidx/releases/compose |
| Compose Material 3 (`androidx.compose.material3:material3`) | https://developer.android.com/jetpack/androidx/releases/compose-material3 |
| Kotlin standard library (`org.jetbrains.kotlin:kotlin-stdlib`) | https://github.com/JetBrains/kotlin |
| Kotlin coroutines (`org.jetbrains.kotlinx:kotlinx-coroutines-*`, pulled in by AndroidX) | https://github.com/Kotlin/kotlinx.coroutines |

Other AndroidX libraries that these pull in transitively are also Apache-2.0.

## Used only to build or test (not shipped in the app)

| Tool | Licence | Source |
| --- | --- | --- |
| Gradle and the Gradle wrapper (`gradle/wrapper/gradle-wrapper.jar`) | Apache-2.0 | https://gradle.org |
| Android Gradle Plugin | Apache-2.0 | https://developer.android.com/build |
| Kotlin compiler and Gradle plugins | Apache-2.0 | https://github.com/JetBrains/kotlin |
| Compose UI Tooling (debug builds only) | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/compose-ui |
| kotlin-test (engine tests) | Apache-2.0 | https://github.com/JetBrains/kotlin |
| JUnit 5 / JUnit Platform (engine tests, pulled in by kotlin-test) | EPL-2.0 | https://junit.org/junit5/ |
