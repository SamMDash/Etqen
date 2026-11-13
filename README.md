# Etqen

Etqen is an offline-first Android application for viewing and converting Ethiopian and Gregorian dates, with Amharic and English presentation.

## Current app scope
- Dual-calendar Today screen
- Ethiopian month calendar with 13th-month/Pagume support
- Bidirectional Gregorian/Ethiopian date conversion
- Amharic and English month/weekday labels
- Light and dark appearance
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
GitHub Actions runs tests and builds an APK on pushes to `main`, pull requests, and manual dispatch. The APK is uploaded as a workflow artifact. Push a tag such as `v1.0.0` to publish a GitHub Release containing the APK.

The workflow signs the release APK with the standard debug signing configuration for convenient testing. **Do not distribute this build as a production Play Store release.** Configure a protected production signing key before publishing.

## System integration boundary
A normal third-party Android app cannot change date formatting inside arbitrary apps, Android SystemUI, the lock screen, or Samsung One UI. Etqen provides its own dual-date UI and conversion functionality. Deeper system-wide replacement requires privileged framework/OEM integration and is a separately scoped project.

## Calendar correctness
The app delegates calendar field conversion to Android ICU's EthiopicCalendar. Date conversion must be validated on supported Android versions against independently verified Ethiopian calendar references before production use. Movable religious observances are not fabricated or presented as authoritative in this initial release.
