# TypeLantern R8 rules. Compose, AndroidX and Room ship their own consumer rules; the app uses no reflection,
# no serialization library and no JNI of its own, so nothing else needs keeping. Verified by running the qa
# build (R8 + resource shrinking) through the monkey stress test and every screen on the test TV.

# Keep line numbers for readable crash reports (map them back with the mapping.txt of the release build).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
