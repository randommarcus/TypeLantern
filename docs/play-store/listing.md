# Google Play listing and Console answers

Copy these into Play Console. Graphics are in `docs/play-store/` (see "Graphics" below).

## Store listing

**App name** (30 max): `TypeLantern: Typing for Kids`

**Short description** (80 max):
`Learn to touch-type on your TV with Lumi the lantern. Needs a keyboard.`

**Full description** (4000 max):

```
TypeLantern turns your TV into a friendly touch-typing coach for children. Plug in a USB or Bluetooth
keyboard, grab the remote, and follow Lumi the lantern on a journey where every lesson you master lights
a new lantern.

ONE CLEAR LEARNING JOURNEY
• Home Row Heroes, Top Row Climbers, Bottom Row Divers, Capitals & Marks, Speed Builders, Numbers & Symbols
• Keys are taught in finger pairs, with a "get ready" card for every lesson
• Courses open one after another, so children always know what comes next
• A bonus Numeric Keypad course for keyboards that have one

SEE WHICH FINGER TO USE
• A big, colour-coded keyboard on screen and animated hands show the right finger for every key
• Shows the opposite-hand Shift for capital letters
• Choose instant hints, hints after a short wait, or no hints

PRACTICE THAT ADAPTS
• Smart Review finds the keys and letter pairs your child finds tricky and drills them
• Custom Review lets you pick up to six keys to practise

TESTS, PROGRESS AND A CERTIFICATE
• Typing tests from 1 to 60 minutes with speed (WPM), accuracy and consistency
• Charts, practice streaks and a key-by-key accuracy map
• An on-screen certificate that grows with your child's skill

GAMES AS A REWARD
• Finish the journey to unlock three typing games: Sky Pop, Word Racer and Meteor Defense

MADE FOR FAMILIES
• Up to 8 profiles, each with its own name, colour and progress
• No ads, no in-app purchases, no accounts, no internet connection needed
• Collects no data at all
• Free and open source

Requires a physical keyboard (USB or Bluetooth) connected to your Android TV or Google TV.
Menus work with the TV remote.
```

**App category**: Education. **Tags**: Education, Kids, Learning.
**Contact email**: your developer email (required by Play; shown on the listing).
**Website**: https://github.com/randommarcus/TypeLantern
**Privacy policy URL**: `https://github.com/randommarcus/TypeLantern/blob/main/docs/PRIVACY.md`

## Graphics

| Asset | Size | File |
|---|---|---|
| App icon | 512 x 512 PNG | `docs/play-store/icon-512.png` |
| Feature graphic | 1024 x 500 PNG | `docs/play-store/feature-1024x500.png` |
| Android TV banner | 1280 x 720 PNG | `docs/play-store/tv-banner-1280x720.png` |
| Android TV screenshots | 1920 x 1080 PNG | `docs/play-store/screenshots/tv-*.png` |

Play also asks for phone screenshots on some forms. TypeLantern is TV-only (`android.software.leanback` is
required), so only the TV screenshots apply. Regenerate the icon, banner and feature graphic from the app's own
artwork with the command in `docs/RELEASING.md`.

## App content (Policy > App content)

- **Privacy policy**: URL above.
- **Ads**: No, the app does not contain ads.
- **App access**: All functionality is available without special access. In the notes, write:
  "Typing lessons need a physical USB or Bluetooth keyboard connected to the TV. Menus work with the remote.
  Games unlock after the lessons are completed (the Numeric Keypad course is optional)."
- **Content rating** (IARC questionnaire): category "Reference, News, or Educational"; answer No to violence,
  fear, sexuality, language, controlled substances, gambling, user interaction, sharing location, purchases and
  user-generated content. Expected result: Everyone / PEGI 3 / USK 0.
- **Target audience and content**: ages 5-8 and 9-12 (optionally 13-15). Because children are a target
  audience, the app falls under the **Families policy**: it complies (no ads, no SDKs, no data collection,
  no external links). You may also opt in to the "Teacher Approved" review.
- **Data safety**: "Does your app collect or share any of the required user data types?" **No.**
  (Profile names and typing results stay on the device and are never transmitted. The app has no internet
  permission.) Data is not encrypted in transit because nothing is transmitted. Users can delete data by
  clearing app storage or uninstalling.
- **Government app**: No. **Financial features**: None. **Health**: No. **News app**: No.

## Android TV distribution

In **Release > Advanced settings > Form factors**, add **Android TV** and opt in. Google reviews TV apps
against the TV app quality guidelines before they appear on TV devices; see `tv-quality-checklist.md`.

## New personal developer accounts

Personal Play developer accounts created after 13 November 2023 must run a **closed test with at least 12
testers for 14 days** before they can apply for production. Plan for this: publish the AAB to a closed track
first, invite family and friends (their Google accounts), and keep them opted in for 14 days.
