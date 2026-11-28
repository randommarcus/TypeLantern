# KeyQuest: Android TV Touch-Typing Tutor

Offline-first educational typing tutor for Android TV / Google TV, driven by a USB or Bluetooth physical keyboard
plus the 5-way D-pad remote. UI is 100% original (not a clone of any desktop product).

## Status
Phases 1-5 complete (verified on the real TV). Roadmap:
1. Foundation & shell (done)
2. Typing engine, WPM/accuracy/bigram calc, vector on-screen keyboard, Room schema for profiles & stats (done)
3. JSON curriculum (6 courses), lesson progression, Smart/Custom Review (done)
4. Typing tests, analytics (heatmap, trends), QR diploma (done)
5. Three Canvas games + SoundPool audio (done)
6. Profiling, R8 rules, signing template, Play TV quality audit

Build one phase at a time; stop and verify on a real TV between phases.

## Stack
Kotlin 2.0, Jetpack Compose + `androidx.tv:tv-material`, Material 3 (TV), Navigation Compose, Coroutines/Flow.
Room (Phase 2+). `minSdk 24`, `targetSdk 35`, `compileSdk 35`. Landscape only. Dark theme only.

## Package structure (`com.keyquest.tv`)
```
MainActivity.kt          entry point, sets theme + KeyQuestApp
KeyQuestApplication.kt   AppContainer (hand-rolled DI: Room db, repositories); use rememberContainer() in Compose
input/                   PhysicalKeyboard detection (ignores vendor virtual keyboards, see file)
typing/                  PURE KOTLIN, unit-tested: TypingEngine (stop-on-error, WPM/KPM/accuracy/consistency,
                         per-key + bigram latency in fixed arrays), KeyboardLayout interface, UsQwertyLayout, Finger
data/                    Room: ProfileEntity, KeyStatEntity, BigramStatEntity, SessionEntity; DAOs; Repositories.kt
                         (Settings, Profile, Stats). Schemas exported to app/schemas (commit them).
curriculum/              PURE KOTLIN (+org.json parser), unit-tested: Model (Course/Lesson/pass+stars rules), CurriculumParser,
                         DrillGenerator (lines <= 30 chars from a pool), ReviewGenerator (weak keys / slow pairs)
analytics/               PURE KOTLIN, unit-tested: Streaks, Milestones (certificate levels), qrPayload, TestText (test text)
assets/curriculum/       courses.json (6 courses, see "Authoring lessons") + words.txt (frequency-ordered, a-z only)
                         + passages.txt (typing-test passages, blank-line separated, plain ASCII only)
ui/KeyQuestApp.kt        root: background, Esc-as-Back, nav host
ui/theme/                Color (finger + profile palettes), Type (TypingMono), Theme (+ TvDimens safe zones)
ui/components/           TvScaffold, MenuCard, ProfileChip, KeyboardBanner, KeyboardVisualizer (Canvas), TypingText (Canvas)
ui/navigation/           Routes, AppNavHost
ui/screens/              Home, Practice (Typing Lab), Profiles, Settings (hint mode), Placeholder
(planned) curriculum/ games/ audio/
```

## Conventions
- Every screen is built on `TvScaffold` (enforces overscan-safe 48dp horizontal / 27dp vertical padding).
- Every interactive element must be D-pad focusable with a visible focus state (scale + accent border). No touch-only UI,
  no reliance on a Menu key.
- Initial focus is requested explicitly on each screen (`FocusRequester` in `LaunchedEffect`).
- Root `onPreviewKeyEvent` maps Esc to Back. Arrows/Enter already act as D-pad/Select. Typing screens must let Esc through
  but handle all other key events themselves and keep the soft keyboard suppressed.
- Back from `Routes.HOME` finishes the activity (returns to TV launcher). Never intercept Back at the root.
- Sizes: text in sp, layout in dp. Verify at 720p, 1080p and 4K.
- Conventional Commits (`feat:`, `fix:`, `chore:`), one commit per completed phase step.

## Authoring lessons (assets/curriculum/courses.json)
Lesson = `{id, title, new, kind, [pool], [lines], [count], [top]}`. `kind`: `keys` (random 2-4 char groups, new keys
weighted), `words` (from words.txt filtered to the pool; falls back to keys if < 5 words), `mix`, `text` (fixed `lines`,
each <= 32 chars). Course `cumulative: true` makes each pool the union of all `new` keys so far; otherwise give `pool`.
Course `layout` is `us-qwerty` (default) or `numpad`; `minAccuracy`/`minWpm` set the pass goal (stars: 90/95/98% style
by accuracy: 1 pass, 2 >=95, 3 >=98). Lesson ids are the progress keys in Room: never rename or reorder shipped ids.
`CurriculumTest` validates the real file (pool compliance, typable chars, line length, enough words): run it after edits.
A lesson unlocks when the previous lesson in its course is passed. Schema changes need a Room `Migration` (see MIGRATION_1_2).

## Tests, progress, certificate
`TypingPlayer(timeLimitMs = ...)` runs a timed session (clock starts on the first key; result measured exactly at the
limit). Sessions are stored with kind `lesson` / `review` / `test` (refId `"5m"` etc.). Progress screen = stat tiles,
`LineChart`s, and `KeyboardVisualizer(heat = ...)` as an accuracy heatmap (>= 5 attempts per key). Certificate levels
need a test at >= 90% accuracy. The QR code (zxing core, drawn as vectors) holds plain text, so phones read it offline.

## Games and audio
`games/`: each game implements `TypingGame` (plain-Kotlin logic `update(dt)`/`onChar`, Canvas `draw`), unit-tested in
`GamesTest`. `GameHost` (ui/screens/GamesScreens.kt) drives `update` from `withFrameNanos` and redraws via a frame
counter read only in `drawBehind`: no recomposition per frame. Use `GameText` for text (cached layouts), pass overscan
insets from `resize`, keep the HUD inside them. Words come from `WordSource` (practised letters + home row, or a-z).
Best scores live in SharedPreferences (`SettingsRepository.recordScore`); sessions are saved with kind `game`.
`audio/SoundFx`: effects are synthesized (`Synth`) into cache WAVs on first use and played via SoundPool; honours the
Settings toggles (sound on by default, key clicks off by default). Add a new sound by adding an `Sfx` + a `Synth` case
and bump the `_v1` file suffix when changing a sound so caches regenerate.

## Typing screen pattern
Hot-path state (`position`, error flash, highlight) is read ONLY inside `drawWithCache`/`onDrawBehind` lambdas or
`snapshotFlow`, so a keystroke redraws a Canvas but does not recompose screens. Live stats refresh at 2 Hz. Key input uses
`KeyEvent.utf16CodePoint` + `nativeKeyEvent.eventTime` (so Shift/layout are handled by Android). Test without a keyboard:
`adb shell input text 'asdf%sjkl;'` (`%s` = space; quote shell-special chars). Unit tests: `.\gradlew.bat testDebugUnitTest`.
Room cannot use SQLite UPSERT on minSdk 24, so stats are merged read-modify-write inside `withTransaction`.

## Performance rules (budget TVs: 1-2 GB RAM)
- No bitmap assets for UI; use vectors and `Canvas`.
- Keystroke path must not allocate or trigger broad recomposition: hoist state, immutable data classes, read state in
  the smallest scope (use lambdas / `derivedStateOf` / draw-phase reads).
- Keep dependencies minimal; keep AAB small; release builds use R8 + resource shrinking.
- No native libraries (16 KB page-size and 32/64-bit safe by default).

## Build & deploy
Requires a JDK 17+. Android Studio's bundled one works:
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
.\gradlew.bat bundleRelease      # .aab (signing config template arrives in Phase 6)
```
`local.properties` (gitignored) holds `sdk.dir`.

### ADB (live TV testing)
Test TV: HiSmartTV A4 (Android 9, 1080p @ 320dpi). Its IP changes on every reboot and it asks to authorise this PC
after each reboot (accept the prompt on screen). Find and connect automatically:
```powershell
.\scripts\tv-connect.ps1
$env:ANDROID_SERIAL = "<ip>:5555"   # so gradle installDebug targets the TV, not the emulator
```
Manual:
```powershell
adb connect <tv-ip>:5555
.\gradlew.bat installDebug
adb shell am start -n com.keyquest.tv/.MainActivity
adb logcat -s KeyQuest AndroidRuntime
adb shell input keyevent KEYCODE_DPAD_DOWN     # simulate remote
adb shell input keyevent KEYCODE_ESCAPE        # simulate keyboard Esc
adb uninstall com.keyquest.tv
```

## Placeholder assets
TV banner and icon are vector placeholders; see `docs/ASSETS.md` for final specs and how to swap them.
