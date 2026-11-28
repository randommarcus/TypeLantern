# Placeholder assets to replace before publishing

| Asset | Current file | Final spec (Play Console) |
|---|---|---|
| TV banner (TV-LB) | `app/src/main/res/drawable/tv_banner.xml` (vector) | 320x180 px PNG, opaque, app name text included. Drop in as `drawable-xhdpi/tv_banner.png` and delete the XML. |
| App icon (TV-LM) | `app/src/main/res/drawable/ic_launcher.xml` (vector) | 160x160 px xhdpi PNG. Drop in as `drawable-xhdpi/ic_launcher.png` and delete the XML. Play Console also needs a 512x512 store icon. |

The manifest references both as `@drawable/tv_banner` and `@drawable/ic_launcher`, so no manifest change is needed
as long as the resource names stay the same.
