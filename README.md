# Etqen

Etqen is an offline-first Android application for viewing and converting Ethiopian and Gregorian dates, with Amharic and English presentation.

## Current app scope
- Dual-calendar Today screen
- Ethiopian month calendar with 13th-month/Pagume support
- Finger-following horizontal month paging; tap a date for Ethiopian/Gregorian details and observances
- Fixed Ethiopian public and Orthodox feasts, plus movable Orthodox feasts/fasts calculated from Bahire Hasab
- Selected Orthodox feast and fasting observances; weekly Wednesday/Friday fasts are deliberately not shown in the month agenda
- Five home-screen widget providers: dual-date at-a-glance, compact date, full month overview, next-observance countdown, and a large today-date tile
- Resizable widget metadata and a custom Ethiopian-inspired launcher icon
- Bidirectional Gregorian/Ethiopian date conversion
- Persistent appointments stored in Room, with live calendar updates and safe one-time import from the previous JSON store
- Preferences DataStore for language, theme, widget opacity and notification settings, with compatibility mirrors for existing widgets and receivers
- Amharic and English month/weekday labels
- Light and dark appearance
- Amharic typography fallback and system sans-serif for English
- Unified Liquid Glass UI across top bar, navigation dock, content cards, interactive controls, and dialogs (API 33+ AGSL refraction, API 31–32 blur, API 26–30 frosted fallback)
- Ethiopian year progress, next-observance countdown, quick converter presets, copy/share results, and live widget opacity preview
- Share today's dual-calendar date
- Android ICU calendar engine using the Africa/Addis_Ababa time zone

## Build
Requires JDK 17 and Android SDK Platform 36.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

## APK delivery
GitHub Actions validates pull requests targeting `main` and supports manual workflow dispatch. Pull-request validation runs JVM unit tests, compiles the Android instrumentation-test APK, and builds a release APK; it uploads the APKs as a workflow artifact without publishing a release. The instrumentation suite can be executed on a connected Android device or a booted emulator with `./gradlew :app:connectedDebugAndroidTest`. Commits to `main` do not automatically trigger builds or releases. To create a release, open **Actions → Android build and APK release → Run workflow**, enter a unique version such as `v1.2.0`, and leave **Publish a GitHub Release** disabled to build an artifact only. Enable that option only when you intentionally want to publish the APKs as a GitHub Release. The APK version name and release asset filenames use the selected version. Release builds are split into ARM64 and ARMv7 APKs rather than a larger universal package; install the ARM64 build on most modern Android phones. Reusing an existing release tag will fail rather than overwrite a previous version.

The workflow signs the release APK with the standard debug signing configuration for convenient testing. **Do not distribute this build as a production Play Store release.** Configure a protected production signing key before publishing.

## Persistence architecture

Room is the source of truth for planned appointments. The first launch after upgrading imports existing `planned_appointments` JSON records into the Room database in a transaction. The legacy value is retained, and the migration marker is written only after the database transaction succeeds. Malformed legacy records stop the import rather than being silently discarded.

Preferences DataStore is used for language, dark appearance, widget opacity, and notification preferences. Existing SharedPreferences keys are intentionally preserved and mirrored because current widget providers and broadcast receivers still read them. This avoids disabling scheduled notifications or changing widget appearance during the storage migration.

The Room database currently uses schema version 3. Appointment reminder, recurrence, completion, time, and duration fields are migrated explicitly; destructive migration is not enabled.

## Notification permission and lifecycle

On Android 13 and later, Etqen requests the notification permission when a notification feature is enabled. If permission is denied, the requested feature is turned off and its preference is persisted. When the user later grants permission in Android Settings and returns to Etqen, the app reconciles the visible settings and restores the previously enabled daily-date, observance, and appointment reminder schedules. Notification scheduling remains local and does not require network access.

## Local backup and restore

Use **Settings → Data & Backup** to export a versioned JSON backup or restore one through Android's system file picker. A backup includes planned appointments (including recurrence, completion, time, duration, and reminder settings) and supported app preferences (language, appearance, widget opacity, and notification preferences). It does not contain notification permission grants, Android alarms, widget placements, or device calendar entries; these are device-owned and are rebuilt where possible after restore.

Import validates the complete file before changing data. You can merge appointments (existing records with matching IDs are retained) or replace the current appointment list. Preferences are restored from the backup in either mode. Keep backup files in a location you control; Etqen does not upload them automatically. Use a trusted location because the JSON file contains personal appointment titles and dates.

## System integration boundary
A normal third-party Android app cannot change date formatting inside arbitrary apps, Android SystemUI, the lock screen, or Samsung One UI. Etqen provides its own dual-date UI and conversion functionality. Deeper system-wide replacement requires privileged framework/OEM integration and is a separately scoped project.

## Calendar correctness
The app delegates Gregorian/Ethiopian field conversion to Android ICU's `EthiopicCalendar`, explicitly using `Africa/Addis_Ababa`. The Android instrumentation suite contains checks for published date fixtures (including leap-year and Pagume boundaries), round-trips every date across six consecutive Ethiopian years, verifies the Addis Ababa midnight boundary, and checks month-start weekdays. CI compiles this suite; execute it on a connected Android device or booted emulator with `./gradlew :app:connectedDebugAndroidTest`. The JVM suite runs in CI and checks the 400-year leap-cycle rule and deterministic date arithmetic. These automated checks validate civil-date conversion; they do not certify movable Orthodox observances or replace an authoritative EOTC liturgical calendar.


## Calendar observances and accuracy
The calendar includes selected fixed Ethiopian public/Orthodox observances and Bahire Hasab movable observances. Weekly Wednesday/Friday fasts are not displayed in the month grid or monthly agenda. The movable sequence is calculated from the Fast of Nineveh and remains provisional pending year-by-year validation with an authoritative EOTC calendar. Islamic holidays are not shown as exact dates because local moon-sighting announcements can differ. Verify church-calendar dates with the relevant EOTC parish/authority for liturgical use.

## Typeface
English uses the Android system sans-serif family. Amharic currently uses the platform serif fallback. Nyala is a Microsoft typeface; the app does not bundle a redistributed copy without an appropriate font-embedding/redistribution licence. To use Nyala as requested, add a properly licensed `Nyala.ttf` as `app/src/main/res/font/nyala.ttf` and wire it into the Amharic Compose font family.

## Widgets
The app provides five home-screen widget providers: the dual-date glance card, compact date, month calendar, next-observance countdown, and large today-date tile. Their shared provider behavior and launcher-specific resize affordances are documented by the widget metadata. Widget refresh intervals and actual resize affordances are controlled partly by Android launchers. Android launchers control the actual resize affordance; the providers declare horizontal/vertical resize support and minimum resize dimensions. Some launchers may restrict resizing independently of the app.
