# Android TV app quality checklist

Status of TypeLantern 1.0.0 against Google's TV app quality guidelines (checked on the test TV, a HiSmartTV A4
running Android 9 at 1080p, and an Android 17 emulator).

| Area | Requirement | Status |
|---|---|---|
| Manifest | `LEANBACK_LAUNCHER` intent filter | Yes (`MainActivity`) |
| Manifest | `android.software.leanback` declared; `touchscreen` not required | Yes; leanback `required=true` (TV-only) |
| Manifest | Home-screen banner 320 x 180 dp | `res/drawable/tv_banner.xml` (vector) |
| Manifest | Target API: Play requires >= 34 for TV | targetSdk 35, minSdk 24 |
| Navigation | Every screen works with the D-pad; focus is always visible | Yes: scale + glow border on every focusable |
| Navigation | Back goes back; Back on Home exits to the launcher; no Menu-key dependency | Yes (AppFlowTest covers Back) |
| Layout | Landscape only, overscan-safe margins (48 dp / 27 dp) | Yes (`TvScaffold`) |
| Layout | Text readable from across the room | Body text 20-22 sp, titles 28 sp and up, typing text 40 sp |
| Layout | 720p, 1080p and 4K | Checked on emulator at 1280x720 and 3840x2160 |
| Input | Works without a touchscreen; no gamepad required | Yes. Typing needs a keyboard (stated in listing) |
| Media | No audio plays in the background | SoundPool effects only, released with the app |
| Quality | No crashes or ANRs | 15,000-event random-key runs on the TV and emulator: 0 TypeLantern crashes or ANRs; memory flat over 18,000 more events |
| Quality | Fast start | Cold start ~1.4 s on the low-RAM test TV |
| Size | Small download | APK ~1.5 MB, AAB ~3.5 MB |
| 16 KB pages | Native code 16 KB aligned | Only `libandroidx.graphics.path.so` (from Compose): 64-bit builds 16 KB aligned, zip-aligned |
| Privacy | Policy URL, Data safety | `docs/PRIVACY.md`; no data collected, no internet permission |

## Review risk to watch

Reviewers test with a remote. Without a keyboard the menus, progress, certificate and settings work, and the
typing screens show a "connect a keyboard" chip. State the keyboard requirement in the short description and
the App access notes (done in `listing.md`) so the review does not treat it as a broken feature.
