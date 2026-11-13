# Etqen

Etqen is an offline-first Android application for viewing and converting Ethiopian and Gregorian dates, with Amharic and English presentation.

## Current app scope
- Dual-calendar Today screen
- Ethiopian month calendar with 13th-month/Pagume support
- Finger-following horizontal month paging; tap a date for Ethiopian/Gregorian details and observances
- Fixed Ethiopian public and Orthodox feasts, plus movable Orthodox feasts/fasts calculated from Bahire Hasab
- Selected Orthodox feast and fasting observances; weekly Wednesday/Friday fasts are deliberately not shown in the month agenda
- Four purpose-built home-screen widgets: dual-date at-a-glance, full month overview, next-observance countdown, and a large today-date tile
- Resizable widget metadata and a custom Ethiopian-inspired launcher icon
- Bidirectional Gregorian/Ethiopian date conversion
- Amharic and English month/weekday labels
- Light and dark appearance
- Amharic typography fallback and system sans-serif for English
- Share today's dual-calendar date
- Android ICU calendar engine using the Africa/Addis_Ababa time zone

## Build
Requires JDK 17 and Android SDK Platform 35.

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
gradle :app:assembleRelease
```

## APK delivery
GitHub Actions runs tests and builds an APK on pushes to `main`, pull requests, and manual dispatch. Pull requests produce a test artifact only; a release is not published until code is merged to `main`. Each successful push to `main` automatically publishes a unique versioned GitHub Release (`v1.0.RUN_NUMBER`). Version tags such as `v1.2.0` also publish releases. To create a manually versioned release, open **Actions → Android build and APK release → Run workflow**, enter a unique version such as `v1.2.0`, and run it. The APK version name and release asset filenames use the selected version. Release builds are split into ARM64 and ARMv7 APKs rather than a larger universal package; install the ARM64 build on most modern Android phones. Reusing an existing release tag will fail rather than overwrite a previous version.

The workflow signs the release APK with the standard debug signing configuration for convenient testing. **Do not distribute this build as a production Play Store release.** Configure a protected production signing key before publishing.

## System integration boundary
A normal third-party Android app cannot change date formatting inside arbitrary apps, Android SystemUI, the lock screen, or Samsung One UI. Etqen provides its own dual-date UI and conversion functionality. Deeper system-wide replacement requires privileged framework/OEM integration and is a separately scoped project.

## Calendar correctness
The app delegates calendar field conversion to Android ICU's EthiopicCalendar. Date conversion must be validated on supported Android versions against independently verified Ethiopian calendar references before production use. The movable Orthodox observances currently shown are calculated estimates and must be checked against an authoritative EOTC calendar before liturgical reliance.


## Calendar observances and accuracy
The calendar includes selected fixed Ethiopian public/Orthodox observances and Bahire Hasab movable observances. Weekly Wednesday/Friday fasts are not displayed in the month grid or monthly agenda. The movable sequence is calculated from the Fast of Nineveh and remains provisional pending year-by-year validation with an authoritative EOTC calendar. Islamic holidays are not shown as exact dates because local moon-sighting announcements can differ. Verify church-calendar dates with the relevant EOTC parish/authority for liturgical use.

## Typeface
English uses the Android system sans-serif family. Amharic currently uses the platform serif fallback. Nyala is a Microsoft typeface; the app does not bundle a redistributed copy without an appropriate font-embedding/redistribution licence. To use Nyala as requested, add a properly licensed `Nyala.ttf` as `app/src/main/res/font/nyala.ttf` and wire it into the Amharic Compose font family.

## Widgets
The app provides four distinct widgets: a dual-date glance card, a seven-column month calendar, a next-observance countdown, and a compact date tile that emphasizes today's Ethiopian day number with smaller month and year text. Widget refresh intervals and actual resize affordances are controlled partly by Android launchers. Android launchers control the actual resize affordance; the providers declare horizontal/vertical resize support and minimum resize dimensions. Some launchers may restrict resizing independently of the app.
