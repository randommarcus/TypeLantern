# Launcher assets

The TV banner and app icon are vector drawables drawn to match the in-app lantern (`ui/components/Mascot.kt`,
`drawLantern`) and palette (`ui/theme/Color.kt`):

| Asset | File | Notes |
|---|---|---|
| TV banner (TV-LB, 320x180) | `app/src/main/res/drawable/tv_banner.xml` | Lantern + "TYPELANTERN" wordmark. Letters are stroke paths because vector drawables cannot render text. |
| App icon (TV-LM) | `app/src/main/res/drawable/ic_launcher.xml` | Lantern on the night sky. |

Play Console also needs raster store graphics (512x512 icon, 1280x720 TV banner, screenshots). Export them from
the TV (`adb shell screencap`) or render the vectors at the required size; keep the same lantern and colours.
The manifest references `@drawable/tv_banner` and `@drawable/ic_launcher`, so a PNG with the same resource name
can replace a vector without a manifest change.
