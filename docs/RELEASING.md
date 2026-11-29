# Releasing TypeLantern

One upload key signs both the APK on GitHub Releases and the AAB you upload to Google Play
(Play App Signing then re-signs Play installs with Google's key).

## 1. Create the upload key (once)

```powershell
.\scripts\make-upload-key.ps1
```

It asks for a password and your name, creates `~\.android\typelantern-upload.jks` and writes
`keystore.properties` in the repo root. Both are gitignored. **Back up the `.jks` file and the password**
(a password manager is ideal). Losing them means GitHub users can't update in place, and Play needs an
upload-key reset.

## 2. Add the GitHub secrets (once)

In the GitHub repository: **Settings > Secrets and variables > Actions > New repository secret**.

| Secret | Value |
|---|---|
| `TL_KEYSTORE_BASE64` | run `.\scripts\keystore-to-secret.ps1`, then paste the clipboard |
| `TL_KEYSTORE_PASSWORD` | the keystore password |
| `TL_KEY_ALIAS` | `typelantern` |
| `TL_KEY_PASSWORD` | the same password (the script uses one password for both) |

## 3. Cut a release

1. Bump `versionCode` (+1, every release) and `versionName` in `app/build.gradle.kts`.
2. Update `docs/release-notes.md` if the install notes changed, then commit.
3. Tag and push:
   ```powershell
   git tag v1.0.0
   git push origin v1.0.0
   ```
The **Release** workflow runs the unit tests and lint, builds the signed APK and AAB, verifies the signature
and publishes a GitHub release with `TypeLantern-1.0.0.apk`, `TypeLantern-1.0.0.aab` and `SHA256SUMS.txt`.

To build the same files locally (with `keystore.properties` in place):
```powershell
.\gradlew.bat assembleRelease bundleRelease
```

## 4. Google Play

1. Create the app in Play Console (default language, app name, "App", "Free").
2. Fill in **App content** and the **Store listing** from `docs/play-store/listing.md`.
3. Add the **Android TV** form factor and upload the TV banner and screenshots.
4. Create a release on the **Closed testing** track and upload `TypeLantern-x.y.z.aab` (from the GitHub
   release or `app/build/outputs/bundle/release/`). Accept Play App Signing when asked.
5. New personal accounts: keep at least 12 testers opted in for 14 days, then apply for production.

## Before every release: test

```powershell
.\gradlew.bat testDebugUnitTest lintQa assembleQa   # also what CI runs on every push
.\gradlew.bat connectedDebugAndroidTest             # on a connected TV or emulator: migration, data and UI flow tests
```
Then install the `qa` APK on an **emulator** and run a random-key stress test there:
```powershell
adb -s emulator-5554 install -r app\build\outputs\apk\qa\app-qa.apk
adb -s emulator-5554 shell monkey -p com.typelantern.tv -c android.intent.category.LEANBACK_LAUNCHER --pct-touch 0 --pct-motion 0 --pct-trackball 0 --pct-appswitch 0 --pct-syskeys 0 --ignore-crashes --ignore-timeouts --throttle 30 -v 15000
```
**Never run monkey on a real TV.** Random TV keys open the TV's own quick-settings menu and change picture
mode, sound and input source (it happened on the test TV). On a real TV, test by hand.
Note: `connectedDebugAndroidTest` uninstalls the app afterwards, which deletes progress on that device.

## Regenerating the Play graphics

The icon, TV banner and feature graphic are drawn from the app's own vector art by `StoreAssetsTest`. Run it on a
real TV or a device with its screen on (on some emulators the output is blank):
```powershell
.\gradlew.bat installDebug installDebugAndroidTest
adb shell am instrument -w -e storeAssets true -e class com.typelantern.tv.store.StoreAssetsTest com.typelantern.tv.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.typelantern.tv/files/store/. docs/play-store/
```
