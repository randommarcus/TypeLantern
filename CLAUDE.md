# TypeLantern: Android TV Touch-Typing Tutor

Offline-first educational typing tutor for Android TV / Google TV, driven by a USB or Bluetooth physical keyboard
plus the 5-way D-pad remote. UI is 100% original (not a clone of any desktop product).

## Status
Phases 1-6 complete (verified on the real TV), plus a performance pass, the curriculum rebuilt as one journey, and
the TypeLantern rebrand (lantern theme, Lumi the mascot, profile rename; the QR certificate was dropped). Roadmap:
1. Foundation & shell (done)
2. Typing engine, WPM/accuracy/bigram calc, vector on-screen keyboard, Room schema for profiles & stats (done)
3. JSON curriculum (7 courses), lesson progression, Smart/Custom Review (done)
4. Typing tests, analytics (heatmap, trends), certificate (done)
5. Three Canvas games + SoundPool audio (done)
6. Release readiness: device tests, R8 review, release signing, CI + GitHub releases, Play listing, TV quality
   audit (done; see docs/RELEASING.md, docs/play-store/, docs/PRIVACY.md). Licence: Apache-2.0.

Build one phase at a time; stop and verify on a real TV between phases.

## Stack
Kotlin 2.0, Jetpack Compose + `androidx.tv:tv-material`, Material 3 (TV), Navigation Compose, Coroutines/Flow.
Room (Phase 2+). `minSdk 24`, `targetSdk 35`, `compileSdk 35`. Landscape only. Dark theme only.

## Package structure (`com.typelantern.tv`)
```
MainActivity.kt          entry point, sets theme + TypeLanternApp
TypeLanternApplication.kt AppContainer (hand-rolled DI: Room db, repositories); use rememberContainer() in Compose
input/                   PhysicalKeyboard detection (ignores vendor virtual keyboards, see file)
typing/                  PURE KOTLIN, unit-tested: TypingEngine (stop-on-error, WPM/KPM/accuracy/consistency,
                         per-key + bigram latency in fixed arrays), KeyboardLayout interface, UsQwertyLayout, Finger
data/                    Room: ProfileEntity, KeyStatEntity, BigramStatEntity, SessionEntity; DAOs; Repositories.kt
                         (Settings, Profile, Stats). Schemas exported to app/schemas (commit them).
curriculum/              PURE KOTLIN (+org.json parser), unit-tested: Model (Course/Lesson/pass+stars rules), CurriculumParser,
                         DrillGenerator (lines <= 30 chars from a pool), ReviewGenerator (weak keys / slow pairs)
analytics/               PURE KOTLIN, unit-tested: Streaks, Milestones (certificate levels), TestText (test text)
assets/curriculum/       courses.json (7 courses, see "Authoring lessons") + words.txt (frequency-ordered, a-z only)
                         + passages.txt (typing-test passages, blank-line separated, plain ASCII only)
ui/TypeLanternApp.kt       root: Backdrop, Esc-as-Back, nav host
ui/theme/                Color (lantern palette: Amber/Glow on night indigo; finger + profile palettes), Type (TypingMono), Theme (+ TvDimens safe zones)
ui/components/           TvScaffold, MenuCard, ProfileChip, KeyboardBanner, KeyboardVisualizer (Canvas), TypingText (Canvas),
                         Art (vector illustrations: ArtIcon, StarRow), Mascot (Lumi, SpeechBubble, Confetti, Backdrop),
                         ResultStats (ResultLayout shared by every result screen), KeyChip (+ Keycap), HandGuide,
                         Logo (lantern + wordmark), LanternButton (use instead of tv-material Button)
ui/navigation/           Routes, AppNavHost
ui/screens/              Home, Learn, LessonList, Lesson (+ get-ready card), TypingPlayer (shared typing session),
                         Review, Tests, Progress, Diploma (certificate), Games, Profiles (+ RenameProfileScreen), Settings
games/ audio/           see "Games and audio"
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
One linear journey for kids: Home Row Heroes -> Top Row Climbers -> Bottom Row Divers -> Capitals & Marks -> Speed
Builders -> Numbers & Symbols, plus the optional Numeric Keypad bonus. Journey courses (layout us-qwerty) open in order;
the keypad course is always open. Games unlock only when every journey lesson is passed (`Curriculum.gamesUnlocked`).
Lesson = `{id, title, new, kind, tip, [pool], [lines], [count], [top]}`. `tip` is Lumi's line on the "get ready"
card (required). `kind`: `keys` (random 2-4 char groups, new keys
weighted), `words` (from words.txt filtered to the pool; falls back to keys if < 5 words), `mix`, `text` (fixed `lines`,
each <= 32 chars). Course `cumulative: true` makes each pool the union of all `new` keys so far (seeded with the course's
`base`: keys learned in earlier courses, in the pool but not weighted as new); otherwise give `pool`. Course `icon` picks
its picture (`Art.forCourse`). Keep course titles short enough for two lines on a card.
Course `layout` is `us-qwerty` (default) or `numpad`; `minAccuracy`/`minWpm` set the pass goal (stars: 90/95/98% style
by accuracy: 1 pass, 2 >=95, 3 >=98). Lesson ids are the progress keys in Room: never rename or reorder shipped ids.
`CurriculumTest` validates the real file (pool compliance, typable chars, line length, enough words): run it after edits.
A lesson unlocks when the previous lesson in its course is passed. Schema changes need a Room `Migration` (see MIGRATION_1_2).

## Tests, progress, certificate
`TypingPlayer(timeLimitMs = ...)` runs a timed session (clock starts on the first key; result measured exactly at the
limit). Sessions are stored with kind `lesson` / `review` / `test` (refId `"5m"` etc.). Progress screen = stat tiles,
`LineChart`s, and `KeyboardVisualizer(heat = ...)` as an accuracy heatmap (>= 5 attempts per key). Certificate levels
need a test at >= 90% accuracy. Profiles: up to 8,
renamed on `RenameProfileScreen` (names cleaned by `ProfileRepository.cleanName`, max 14 chars so they fit tiles).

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

## Look and feel
Theme: TypeLantern. Each lesson passed "lights a lantern" (Home shows "Lanterns lit"; passed lesson tiles show a lit
lantern). Lumi (`Mascot`, `MASCOT_NAME`) is a paper-lantern buddy; the lantern drawing is shared with `Logo`,
`Art.LANTERN` and the vector launcher icon / banner. Amber = primary and focused buttons, Glow = focus borders and
speech bubbles, night-indigo backdrop (sky, stars, hills, fireflies) drawn once into a cached layer.
Colourful and kid-first: every screen gets an `art` in its `TvScaffold` title, cards are accent-tinted `MenuCard`s with
an `Art` illustration (locked cards keep their colour, dimmed, with a padlock badge), results use `ResultLayout`
(Lumi + confetti + stat tiles). Illustrations are drawn in `Art.kt` in a 100x100 box: add a new enum case there,
never a bitmap. Text on cards must fit at 1080p (check titles on the TV: two lines max).

## Performance rules (budget TVs: 1-2 GB RAM)
- Judge performance only on the `qa` build (`assembleQa`: R8, not debuggable, debug-signed). Debug Compose is 3-5x
  slower: on the test TV debug was 75% janky / 55 MB, qa 13% / 21 MB before any code changes.
- `baseline-prof.txt` + profileinstaller precompile the app. After a sideload, force it:
  `adb shell cmd package compile -m speed-profile -f com.typelantern.tv`.
- No endless animations: they redraw the whole window at 60 fps (the TV GPU then sits near its limit). Animate a few
  cycles after a change and then stop (HandGuide pulse, Lumi's bob, confetti). An idle screen should render 0 frames.
- Anything that redraws often lives in its own `graphicsLayer()` (keyboard, typing line, hands, game canvas, art) so
  it never re-records its neighbours. The backdrop is an offscreen (cached texture) layer; the window background is
  removed after `setContent` to save a full-screen fill.
- Measure: `adb shell dumpsys gfxinfo com.typelantern.tv` - look at Missed Vsync / Slow UI thread / Frame deadline missed
  (the "Janky" % is inflated by the "High input latency" flag on injected input).
- No bitmap assets for UI; use vectors and `Canvas`.
- Keystroke path must not allocate or trigger broad recomposition: hoist state, immutable data classes, read state in
  the smallest scope (use lambdas / `derivedStateOf` / draw-phase reads).
- Keep dependencies minimal; keep AAB small; release builds use R8 + resource shrinking.
- No native libraries of our own. Compose brings `libandroidx.graphics.path.so` (64-bit builds are 16 KB
  aligned); re-check LOAD alignment and `zipalign -c -P 16` after dependency bumps.
- Tests: `testDebugUnitTest` (JVM) and `connectedDebugAndroidTest` (MigrationTest, RepositoryTest, AppFlowTest).
  AppFlowTest clicks via `SemanticsActions.OnClick` (tv-material surfaces ignore touch) and types with
  `sendStringSync`. Add a schema JSON + MigrationTest case for every DB version bump.
- Caps Lock: `input/CapsLock` is fed from a window key callback in `MainActivity` (every key, incl. Caps Lock itself) so the
  "Caps Lock is on" chip updates live; typing screens ignore letters that are wrong only by case while it is on.
- Lint runs on AGP 8.13 (older AGP lint crashes on Compose 1.10's detectors; keep AGP current with Compose).

## Build & deploy
Requires JDK 17-21 (Gradle 8.13, AGP 8.13). On this PC,
Temurin 21 is set in `~/.gradle/gradle.properties` (`org.gradle.java.home`):
```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
.\gradlew.bat assembleDebug
.\gradlew.bat assembleQa         # release-speed APK for testing on the TV (installs over debug, keeps data)
.\gradlew.bat bundleRelease      # .aab; signed when keystore.properties or TL_* env vars exist (docs/RELEASING.md)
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
adb shell am start -n com.typelantern.tv/.MainActivity
adb logcat -s TypeLantern AndroidRuntime
adb shell input keyevent KEYCODE_DPAD_DOWN     # simulate remote
adb shell input keyevent KEYCODE_ESCAPE        # simulate keyboard Esc
adb uninstall com.typelantern.tv
```

## Placeholder assets
TV banner and icon are vector placeholders; see `docs/ASSETS.md` for final specs and how to swap them.
