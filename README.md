# TypeLantern

A touch-typing tutor for kids on **Android TV / Google TV**. Plug in a USB or Bluetooth keyboard, pick up the remote,
and follow Lumi the lantern through a journey that lights one lantern for every lesson you master.

Offline, no account, no ads, no network permission.

## Install

- **Google Play**: coming soon (Android TV).
- **Sideload**: download `TypeLantern-x.y.z.apk` from the [latest release](../../releases/latest) and follow the
  install steps on the release page (Downloader app on the TV, or `adb install`).

You need a USB or Bluetooth keyboard connected to the TV. Menus work with the remote.

## Features

- **One learning journey**: Home Row Heroes, Top Row Climbers, Bottom Row Divers, Capitals & Marks, Speed Builders,
  Numbers & Symbols, plus an optional Numeric Keypad course. Keys are taught in finger pairs, each lesson starts
  with a "get ready" card (new keys, lit-up fingers, a coaching tip), and courses open in order.
- **Live finger guide**: a colour-coded on-screen keyboard and animated hands show which finger types the next key,
  including the opposite-hand Shift for capitals.
- **Smart Review** finds weak keys and slow letter pairs from real typing data; **Custom Review** drills keys you pick.
- **Typing tests** from 1 to 60 minutes, with net/gross WPM, accuracy, consistency and tricky keys.
- **Progress**: streaks, speed and accuracy trends, and a per-key accuracy heatmap, plus an on-screen certificate.
- **Games** (unlocked after the journey): Sky Pop, Word Racer and Meteor Defense.
- **Up to 8 profiles**, each with its own name, colour and progress.
- Built for the remote: everything is D-pad navigable, Esc works as Back, overscan-safe layout.

## Tech

Kotlin 2.0, Jetpack Compose with `androidx.tv:tv-material`, Navigation Compose, Room, Coroutines/Flow.
`minSdk 24`, `targetSdk 35`. All artwork (illustrations, mascot, keyboard, games) is drawn as vectors in code:
no bitmaps, no native libraries. Sounds are synthesized at first run.

Performance is tuned for budget TVs (1-2 GB RAM): R8, a baseline profile, isolated graphics layers, no endless
animations (an idle screen renders no frames). See `CLAUDE.md` for the architecture and conventions.

## Tests

- Unit tests (JVM): typing engine, curriculum file, review generator, analytics, games, name cleaning.
- Device tests (`connectedDebugAndroidTest`): Room migrations, repositories on real SQLite, and an end-to-end UI
  walk through every screen (navigation, profile rename, typing in lessons, review and tests, settings).
- CI runs unit tests, lint and a release-speed build on every push. Releases are described in
  [`docs/RELEASING.md`](docs/RELEASING.md).

## Build

Requires JDK 17-21 and the Android SDK (`local.properties` with `sdk.dir`).

```powershell
.\gradlew.bat testDebugUnitTest   # unit tests (engine, curriculum, analytics, games)
.\gradlew.bat assembleDebug       # debug APK
.\gradlew.bat assembleQa          # release-speed APK for testing on a TV (debug-signed)
```

Install on a TV over ADB (enable developer options and network debugging on the TV first):

```powershell
adb connect <tv-ip>:5555
adb install -r app\build\outputs\apk\qa\app-qa.apk
```

## Project layout

```
app/src/main/java/com/typelantern/tv/
  typing/       typing engine and keyboard layouts (pure Kotlin)
  curriculum/   course model, JSON parser, drill and review generators (pure Kotlin)
  analytics/    streaks, certificate levels, test text (pure Kotlin)
  data/         Room database and repositories
  games/        the three Canvas games
  audio/        synthesized sound effects
  ui/           Compose screens, components, theme, navigation
app/src/main/assets/curriculum/   courses.json, words.txt, passages.txt
```

## Privacy

TypeLantern collects no data. See [`docs/PRIVACY.md`](docs/PRIVACY.md).

## Licence

[Apache License 2.0](LICENSE). The name "TypeLantern" and the Lumi character are the project's; forks published to
app stores should use their own name and icon.
