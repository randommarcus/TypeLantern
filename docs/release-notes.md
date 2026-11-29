TypeLantern is a free, open-source touch-typing tutor for kids on Android TV and Google TV.
You need a USB or Bluetooth keyboard connected to the TV.

### Which file do I download?

- **TypeLantern-x.y.z.apk**: install this on your TV (steps below).
- **TypeLantern-x.y.z.aab**: for app stores only; you can't install it directly.
- **SHA256SUMS.txt**: checksums, if you want to verify the download.

### Install on your TV

**Option A: Downloader app (no computer needed)**

1. On the TV, open **Settings > Device Preferences > About** and click **Build** 7 times to turn on
   developer options (on Google TV: **Settings > System > About > Android TV OS build**).
2. Install **Downloader** by AFTVnews from the Play Store on the TV.
3. Allow it to install apps: **Settings > Apps > Security & restrictions > Unknown sources > Downloader**.
4. In Downloader, enter the link to the `.apk` file from this release page, download it, and choose **Install**.

**Option B: from a computer with ADB**

1. Turn on developer options (step 1 above) and **Network debugging** (or **USB debugging**) on the TV.
2. Run `adb connect <tv-ip>:5555`, accept the prompt on the TV, then `adb install TypeLantern-x.y.z.apk`.

TypeLantern appears in the TV's apps row. Updates: install the newer APK the same way; your progress is kept.

Note: the GitHub APK and the Google Play version are signed differently. To switch between them, uninstall
the one you have first (this clears progress on the TV).
