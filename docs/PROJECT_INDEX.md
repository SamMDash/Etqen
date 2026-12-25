# Etqen — Project Index

**Repository:** `SamMDash/Etqen` (`/home/antigravity/SamMDash/Etqen`)  
**HEAD commit:** `a030caf` (`fix(glass): center control specular response on touch`)  
**Branch:** `main` (clean working tree)  
**Type:** Offline-first native Android app (Kotlin, Jetpack Compose, Material 3)  
**Package / Application ID:** `com.ethiopicos.etqen` (debug suffix: `.debug`)  
**Codebase size:** 29 Kotlin files (4,857 lines total: 24 main, 2 JVM unit tests, 3 Android instrumented tests) + 27 Android XML resources

---

## 1. Architecture Overview

```mermaid
flowchart TD
    UI["Compose UI (MainActivity + Screens)<br/>Today, Calendar, Converter, Settings, Planner Dialog"]
    DS["Design System<br/>EtqenDesignTokens + LiquidGlassMaterial (Backdrop 1.0.6)"]
    CORE["core/<br/>EtDate / EtCalendar (ICU) • CalendarObservances • Lang"]
    PREFS["core/preferences<br/>AppPreferences (DataStore + SharedPreferences mirror)"]
    REPO["data/appointment<br/>AppointmentRepository • EtqenDatabase (Room v3)"]
    BACKUP["data/backup<br/>EtqenBackupManager (JSON v1 export/import)"]
    NOTIF["Platform Notifications & Alarms<br/>CalendarNotification • ObservanceReminders • AppointmentReminders"]
    WIDGETS["widget/<br/>5 AppWidgetProviders + WidgetAppearance"]
    EXPORT["AppointmentCardExporter<br/>(MediaStore PNG renderer)"]
    BOOT["CalendarRefreshReceiver<br/>(BOOT/DATE/TIME/TZ/LOCALE/PACKAGE_REPLACED)"]

    UI --> DS
    UI --> CORE
    UI --> PREFS
    UI --> REPO
    UI --> BACKUP
    UI --> EXPORT
    UI --> NOTIF
    UI --> WIDGETS
    BACKUP --> REPO
    BACKUP --> PREFS
    NOTIF --> CORE
    NOTIF --> REPO
    WIDGETS --> CORE
    BOOT --> NOTIF
    BOOT --> WIDGETS
```

### Runtime & Toolchain

| Setting | Value | Source |
|---|---|---|
| Gradle wrapper | `8.13` | [gradle-wrapper.properties](file:///home/antigravity/SamMDash/Etqen/gradle/wrapper/gradle-wrapper.properties) |
| AGP | `8.13.2` | [build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/build.gradle.kts) |
| Kotlin / Compose / KSP | `2.3.10` | [build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/build.gradle.kts) |
| Java target | `17` | [app/build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L38-L44) |
| `compileSdk` / `targetSdk` / `minSdk` | `36` / `35` / `26` | [app/build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L9-L13) |
| Locale filters | `en`, `am` | [app/build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L37) |
| ABI splits | `arm64-v8a`, `armeabi-v7a` (no universal APK) | [app/build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L20-L27) |
| Release minification | `isMinifyEnabled = true`, `isShrinkResources = true`, signed with `debug` key | [app/build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L30-L35) |
| ProGuard rules | Keeps `com.ethiopicos.etqen.widget.** extends AppWidgetProvider` | [proguard-rules.pro](file:///home/antigravity/SamMDash/Etqen/app/proguard-rules.pro) |

### Key Dependencies ([app/build.gradle.kts](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L46-L67))

- **UI / Compose:** `compose-bom:2026.02.01`, `activity-compose:1.10.0`, `material3`, `material-icons-extended`, `foundation`
- **Glass rendering:** `io.github.kyant0:backdrop:1.0.6` (Apache-2.0, see [THIRD_PARTY_NOTICES.md](file:///home/antigravity/SamMDash/Etqen/THIRD_PARTY_NOTICES.md))
- **Lifecycle & async:** `lifecycle-runtime-ktx:2.8.7`, `lifecycle-runtime-compose:2.8.7`, `kotlinx-coroutines-android:1.9.0`
- **Persistence:** `room-runtime`, `room-ktx`, `room-compiler` (KSP) `2.8.5`; `datastore-preferences:1.1.2`
- **Testing:** `junit:4.13.2`, `androidx.test:runner:1.6.2`, `androidx.test.ext:junit:1.2.1`, `room-testing:2.8.5`

### CI / Release Workflow

- [android-release.yml](file:///home/antigravity/SamMDash/Etqen/.github/workflows/android-release.yml):
  - Triggers: `pull_request` on `main`, and `workflow_dispatch` (`release_version`, `publish_release` defaulting to `false`).
  - Installs `platforms;android-36` and `build-tools;36.0.0` on Temurin JDK 17.
  - Runs `:app:testDebugUnitTest`, `:app:assembleDebugAndroidTest`, `:app:assembleRelease`.
  - Renames split APKs to `Etqen-<version>-<abi>.apk`, logs SHA-256, uploads artifact (30-day retention).
  - Publishes GitHub Release via `softprops/action-gh-release@v2` only on `workflow_dispatch` against `main` with `publish_release=true`.

---

## 2. Source File & Symbol Index

### `core/` — Pure Domain & Preferences

| File | Lines | Key Symbols | Responsibility |
|---|---|---|---|
| [EtDate.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt) | 113 | [`EtDate`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt#L11), [`plusDays`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt#L19), [`leap`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt#L60), [`daysInYear`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt#L62), [`monthLength`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt#L67), [`EtCalendar`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/EtDate.kt#L79) (`from`, `to`, `today`, `month`, `format`, `firstDay`, `monthsAm/En`, `daysAm/En`) | Validated 1-based Ethiopian date model (13 months, Pagume 5/6 days, `year % 4 == 3` leap rule) and Android ICU `EthiopicCalendar` facade pinned to `Africa/Addis_Ababa` (uses noon anchor in `to()`). |
| [CalendarEvent.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/CalendarEvent.kt) | 9 | [`CalendarEvent`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/CalendarEvent.kt#L3) | Bilingual event model (`titleAm/En`, `detailAm/En`, `category`). |
| [CalendarObservances.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/CalendarObservances.kt) | 87 | [`CalendarObservances`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/CalendarObservances.kt#L9), [`events`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/CalendarObservances.kt#L60), `orthodoxMovableEvents` | 17 fixed public/Orthodox observances + 2 eve fasts + 10 Bahire Hasab movable Orthodox observances derived from Fast of Nineveh (`ameteAlem`, `medeb`, `wember`, `abekte`, `metqi`, `tewsak`, `mebaja`). |
| [Lang.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/localization/Lang.kt) | 4 | [`Lang`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/localization/Lang.kt#L4) (`AM`, `EN`) | App-wide language enum. |
| [AppPreferences.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/preferences/AppPreferences.kt) | 118 | [`BackupPreferences`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/preferences/AppPreferences.kt#L18), [`AppPreferences`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/preferences/AppPreferences.kt#L26) (`flow`, `backupSnapshot`, `restoreBackup`, `migrateLegacy`, `setLanguage`, `setDark`, `setWidgetOpacity`, `setCalendarNotification`, `setObservanceReminders`) | Preferences DataStore (`etqen_settings`) with one-time legacy import and write-through mirroring to `SharedPreferences("etqen")` for widgets and receivers. |

### `data/` — Persistence & Backup

| File | Lines | Key Symbols | Responsibility |
|---|---|---|---|
| [AppointmentDatabase.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/appointment/AppointmentDatabase.kt) | 200 | [`AppointmentEntity`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/appointment/AppointmentDatabase.kt#L28), [`AppointmentDao`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/appointment/AppointmentDatabase.kt#L43), [`EtqenDatabase`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/appointment/AppointmentDatabase.kt#L70) (`etqen.db`, v3), [`AppointmentRepository`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/appointment/AppointmentDatabase.kt#L105) (`observeAll`, `save`, `delete`, `setCompleted`, `importLegacyIfNeeded`) | Room DB (schema v3, index on `targetMillis`, explicit `MIGRATION_1_2` & `MIGRATION_2_3`, `exportSchema = false`), validation rules, and transactional one-time import from `SharedPreferences` `planned_appointments` JSON. |
| [EtqenBackupManager.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/backup/EtqenBackupManager.kt) | 174 | [`ParsedEtqenBackup`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/backup/EtqenBackupManager.kt#L16), [`EtqenBackupManager`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/backup/EtqenBackupManager.kt#L22) (`createBackup`, `parseBackup`, `restoreBackup`) | Versioned JSON backup (`format = "etqen-backup"`, `version = 1`), strict validation (max 5M chars, max 5,000 appointments, unique IDs, integer/range checks), supports merge (`OnConflictStrategy.IGNORE`) or replace (`deleteAll` + `insertAll`) inside a Room transaction. |

### Root Package — App Entry, UI, Design System, Appointments, Notifications

| File | Lines | Key Symbols | Responsibility |
|---|---|---|---|
| [MainActivity.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/MainActivity.kt) | 517 | [`MainActivity`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/MainActivity.kt#L117), `EtqenApp`, [`ContentSection`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/MainActivity.kt#L103), `LiquidGlassDock`, `Forest`/`Mint`/`Muted` | Single-activity entry; manages `POST_NOTIFICATIONS` permission reconciliation on `ON_RESUME`, date/time/TZ change receiver, SAF backup export/import launchers, DataStore sync, Material 3 light/dark schemes, `TopAppBar`, `layerBackdrop` capture regions, and floating refractive 4-tab `LiquidGlassDock`. |
| [EtqenDesignTokens.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/EtqenDesignTokens.kt) | 50 | [`EtqenPalette`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/EtqenDesignTokens.kt#L12), [`EtqenSpacing`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/EtqenDesignTokens.kt#L36), [`EtqenRadii`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/EtqenDesignTokens.kt#L46) | Centralized colors (light/dark/glass), spacing (`2–24.dp`), and radii (`control=16`, `card=24`, `dock=30`). |
| [LiquidGlassMaterial.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt) | 374 | [`LiquidGlassMotion`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L49), `LocalLiquidGlassMotion`, `LocalGlassBackdrop`, [`liquidGlassControl`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L61), [`liquidGlassScrollTracking`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L71), [`LiquidGlassSurface`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L97) (unused), [`liquidGlassChrome`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L227) | Backdrop-backed vibrancy/blur/lens refraction modifiers with API 33 (`TIRAMISU`) fallback, lighter optical pass for `control = true`, nested-scroll pulse tracking, pointer-observed specular bloom, and reduced-motion check (`ValueAnimator.areAnimatorsEnabled()`). |
| [TodayCalendarScreens.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt) | 720 | [`Today`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt#L94), [`monthAtOffset`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt#L141), [`CalendarPage`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt#L146) | Today dual-date screen + share action; Calendar screen with 2001-page `HorizontalPager` centered at page 1000, upcoming appointments preview, feast/appointment dot indicators, temporary date marks, monthly agendas, date-detail `AlertDialog`, device calendar insert (`CalendarContract`), card share flow, and `AppointmentPlannerDialog` host. |
| [ConverterScreen.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ConverterScreen.kt) | 205 | [`Converter`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ConverterScreen.kt#L94), [`NumField`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ConverterScreen.kt#L204), [`ResultBox`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ConverterScreen.kt#L205) | Bidirectional Ethiopian ↔ Gregorian date converter (`YYYY-MM-DD` strict parsing for Gregorian→Ethiopian). |
| [SettingsScreen.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/SettingsScreen.kt) | 219 | [`SettingsPage`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/SettingsScreen.kt#L94) | Dark mode switch, widget background opacity slider (0–100%, 20 steps), persistent date notification toggle, observance reminders toggle, backup export/import + merge/replace confirmation dialog, and About section (`BuildConfig.VERSION_NAME`). |
| [AppointmentPlanner.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentPlanner.kt) | 404 | [`PlannedAppointment`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentPlanner.kt#L46), [`AppointmentCalculator`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentPlanner.kt#L62) (`occursOnDate`, `nextOccurrence`, `nextReminderOccurrence`, `calculate`), [`AppointmentPlannerDialog`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentPlanner.kt#L141) | Appointment domain model, offset/weekday/recurrence/reminder calculator (`Africa/Addis_Ababa`, 08:00 anchor for all-day), and create/edit dialog with DatePicker, reminder (`null/0/15/60/1440m`), recurrence (`0/1/2/4/13w`), time (`HH:mm`), and duration (`5–720m`). |
| [AppointmentReminders.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentReminders.kt) | 218 | [`AppointmentReminders`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentReminders.kt#L25), [`AppointmentReminderReceiver`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentReminders.kt#L179) | Channel `etqen_appointments`; inexact `setAndAllowWhileIdle` alarms; notification actions for Snooze 10 min (`ACTION_APPOINTMENT_SNOOZE`) and Mark done (`ACTION_APPOINTMENT_COMPLETE`); auto-reschedules on fire. |
| [AppointmentCardExporter.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentCardExporter.kt) | 214 | [`AppointmentCardExporter`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentCardExporter.kt#L25) (`saveCard`, `shareCard`) | Renders 1200×1500 (single) or up to 1200×2100 (up to 8 items) PNG cards onto `MediaStore` (`Pictures/Etqen`, requires API 29+). |
| [CalendarEvents.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/CalendarEvents.kt) | 8 | [`calendarEvents`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/CalendarEvents.kt#L8) | Compatibility wrapper forwarding to `CalendarObservances.events(date)`. |
| [CalendarNotification.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/CalendarNotification.kt) | 159 | [`CalendarNotification`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/CalendarNotification.kt#L32), [`CalendarRefreshReceiver`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/CalendarNotification.kt#L127) | Ongoing low-importance daily dual-date notification (`etqen_daily_calendar`, ID `7101`, rescheduled for 00:02 Addis Ababa). `CalendarRefreshReceiver` handles boot/date/time/timezone/package-replace/locale/daily-refresh to refresh notification, observance alarms, appointment alarms, and all 5 widgets. |
| [ObservanceReminders.kt](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ObservanceReminders.kt) | 161 | [`ObservanceReminders`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ObservanceReminders.kt#L25), [`ObservanceReminderReceiver`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/ObservanceReminders.kt#L157) | Channel `etqen_observances`; schedules 08:00 AM Addis Ababa inexact alarms for all `calendarEvents` across the next 370 days. |

### `widget/` — Home-Screen Widgets

All 5 providers share `updatePeriodMillis="1800000"` (30 min), `resizeMode="horizontal|vertical"`, and read `SharedPreferences("etqen")` via [`WidgetAppearance`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenWidgetProvider.kt#L21).

| Provider | Lines | Min / Resize Bounds | Layout(s) & Behavior |
|---|---|---|---|
| [EtqenWidgetProvider](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenWidgetProvider.kt#L66) | 95 | 180×90dp (min 120×60, max 360×220) | `etqen_widget.xml` — dual-date glance card; also hosts [`WidgetAppearance`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenWidgetProvider.kt#L21) (`backgroundColor`, text colors, `refreshAll`). |
| [EtqenMinimalWidgetProvider](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenMinimalWidgetProvider.kt#L17) | 33 | 90×45dp (min 70×35, max 300×110) | `etqen_minimal_widget.xml` — compact Ethiopian + short Gregorian date. |
| [EtqenMonthWidgetProvider](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenMonthWidgetProvider.kt#L18) | 157 | 100×80dp (min 80×60, max 420×360) | `etqen_month_widget.xml` (42-cell grid + weekday row, highlights today); collapses to `etqen_today_date_widget_compact.xml` when `width < 230 || height < 185`. |
| [EtqenNextEventWidgetProvider](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenNextEventWidgetProvider.kt#L20) | 59 | 180×90dp (min 150×75, max 360×180) | `etqen_next_event_widget.xml` — scans 0..370 days ahead for next `calendarEvents` entry and renders countdown. |
| [EtqenTodayDateWidgetProvider](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenTodayDateWidgetProvider.kt#L16) | 81 | 100×80dp (min 70×55, max 300×150) | `etqen_today_date_widget.xml` (large tile) or `etqen_today_date_widget_compact.xml` when `minWidth <= 140 || minHeight <= 85`. |

---

## 3. Manifest & Resources Index

- **[AndroidManifest.xml](file:///home/antigravity/SamMDash/Etqen/app/src/main/AndroidManifest.xml):**
  - Permissions: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`
  - `allowBackup="true"`, `supportsRtl="true"`
  - Activity: `.MainActivity` (`exported="true"`, `MAIN/LAUNCHER`)
  - 5 exported widget receivers (`APPWIDGET_UPDATE`)
  - 2 internal alarm receivers (`ObservanceReminderReceiver`, `AppointmentReminderReceiver`, `exported="false"`)
  - 1 system refresh receiver (`CalendarRefreshReceiver`, `exported="false"`): `BOOT_COMPLETED`, `DATE_CHANGED`, `TIME_SET`, `TIMEZONE_CHANGED`, `com.ethiopicos.etqen.ACTION_DAILY_REFRESH`, `MY_PACKAGE_REPLACED`, `LOCALE_CHANGED`
- **Resources (`app/src/main/res/`, 27 files):**
  - `drawable/` (6): `etqen_launcher_foreground.xml`, `etqen_widget_preview.xml`, `etqen_widget_preview_bg.xml`, `etqen_widget_today_cell.xml`, `etqen_widget_today_cell_dark.xml`, `ic_stat_etqen.xml`
  - `layout/` (13): 5 widget layouts, 5 widget preview layouts, `etqen_today_date_widget_compact.xml`, `etqen_widget_day_cell.xml`, `etqen_widget_week_row.xml`
  - `mipmap/` & `mipmap-anydpi-v26/` (2): `ic_launcher.xml`
  - `values/` (1): `etqen_colors.xml` (`#174B3D` launcher background)
  - `xml/` (5): widget provider metadata XMLs matching the 5 providers

---

## 4. Test Suite Index

| Suite | Type | Lines | Coverage |
|---|---|---|---|
| [EtDateTest.kt](file:///home/antigravity/SamMDash/Etqen/app/src/test/java/com/ethiopicos/etqen/EtDateTest.kt) | JVM unit | 96 | 13 tests: 400-year month lengths & leap cycle, Pagume 5/6 days, `plusDays` crossings & reversibility (`-400..400`, `±1461`), invalid date rejections. |
| [AppointmentCalculatorTest.kt](file:///home/antigravity/SamMDash/Etqen/app/src/test/java/com/ethiopicos/etqen/AppointmentCalculatorTest.kt) | JVM unit | 131 | 6 tests: weekly recurrence advance, reminder window edge cases (60m/15m), one-time reminders, 08:00 all-day anchor, completed/non-recurring behavior. |
| [EtCalendarInstrumentedTest.kt](file:///home/antigravity/SamMDash/Etqen/app/src/androidTest/java/com/ethiopicos/etqen/EtCalendarInstrumentedTest.kt) | Android ICU | 68 | 4 tests: published Ethiopian↔Gregorian fixtures (2015–2020 E.C.), full round-trip over 6 consecutive years, Addis Ababa midnight boundary, month-start weekdays. |
| [AppointmentDatabaseTest.kt](file:///home/antigravity/SamMDash/Etqen/app/src/androidTest/java/com/ethiopicos/etqen/AppointmentDatabaseTest.kt) | Room in-memory | 107 | 5 tests: CRUD/ordering, upsert/delete, timed recurring + completion persistence, reminder preference toggle, `IGNORE` conflict strategy for legacy import. |
| [EtqenBackupManagerTest.kt](file:///home/antigravity/SamMDash/Etqen/app/src/androidTest/java/com/ethiopicos/etqen/EtqenBackupManagerTest.kt) | Android | 76 | 5 tests: valid v1 parse, unsupported version rejection, duplicate ID rejection, invalid reminder interval rejection, foreign format rejection. |

---

## 5. Findings, Bugs & Technical Debt Observed During Analysis

### Concrete bugs / edge cases
1. **Literal escaped newline in Today share text:** [TodayCalendarScreens.kt:132](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt#L132) emits `"Etqen • ${EtCalendar.format(et,lang)}\\n$greg"` (literal `\n` characters instead of a line break).
2. **Genna Eve Fast collides with Genna after leap years:** [CalendarObservances.kt:61,72,84](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/core/calendar/CalendarObservances.kt#L61-L84) shifts Genna to Tahsas 28 when `EtDate.leap(year - 1)` is true, but always places `"የገና ጾመ ገኃድ"` (Genna Eve Fast) on Tahsas 28 rather than shifting it to Tahsas 27.
3. **Temporary-mark dot check ignores recurring appointments:** [TodayCalendarScreens.kt:407](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt#L407) uses `appointments.none { it.targetDate == date }` instead of `occursOnDate` (unlike line 336).
4. **Month widget stale highlight:** [EtqenMonthWidgetProvider.kt:89-96](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/widget/EtqenMonthWidgetProvider.kt#L89-L96) sets `setBackgroundResource` only on `day == today.day` without clearing it on other cells (it recreates `RemoteViews` fresh each update, so usually benign, though worth keeping explicit).
5. **API 26–28 card export throws:** `minSdk = 26`, while [`AppointmentCardExporter.saveCard`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/AppointmentCardExporter.kt#L28) fails with `check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)`.
6. **Gregorian display formatting ignores `Africa/Addis_Ababa`:** Core calculations use `Africa/Addis_Ababa`, while UI/widgets/notifications/card exporter use `SimpleDateFormat(..., Locale.getDefault())` with the device's default timezone and locale.
7. **Reduced-motion check is cached once:** [`liquidGlassChrome`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L241) reads `ValueAnimator.areAnimatorsEnabled()` inside `remember { ... }`, so toggling system animation settings requires process/composition recreation.

### Architectural / maintenance debt
- **Stale docs:** [README.md](file:///home/antigravity/SamMDash/Etqen/README.md) still states SDK Platform 35 (actual `compileSdk = 36`); empty 1-byte duplicate [README.MD](file:///home/antigravity/SamMDash/Etqen/README.MD) exists alongside `README.md`; [PHASE-0-AUDIT-AND-ROADMAP.md](file:///home/antigravity/SamMDash/Etqen/docs/engineering/PHASE-0-AUDIT-AND-ROADMAP.md) documents the pre-Room/pre-Backdrop baseline (`bda817c4`).
- **Release signing:** Release builds in [app/build.gradle.kts:34](file:///home/antigravity/SamMDash/Etqen/app/build.gradle.kts#L34) use the debug signing config.
- **Unused code & imports:** [`LiquidGlassSurface`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/LiquidGlassMaterial.kt#L97) has zero callers; `TodayCalendarScreens.kt`, `ConverterScreen.kt`, and `SettingsScreen.kt` carry ~80 lines of copied unused imports from the `MainActivity.kt` split.
- **Repeated dark-mode heuristic:** Screens infer dark mode via `MaterialTheme.colorScheme.background.red < .1f` instead of passing a boolean or `CompositionLocal`.
- **Alarm scheduling details:** `ObservanceReminders.schedule()` loops 370 days synchronously on `BroadcastReceiver.onReceive()`; `cancelAll()` only cancels events in the current 370-day window; request codes rely on `String.hashCode() and 0x7fffffff` (minor collision risk).
- **Duplicated widget code:** `EtqenMonthWidgetProvider` and `EtqenTodayDateWidgetProvider` duplicate the compact `RemoteViews` builder; `CalendarRefreshReceiver.refresh()` duplicates `WidgetAppearance.refreshAll()`.
- **Room schema exports disabled:** `exportSchema = false` on [`EtqenDatabase`](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/data/appointment/AppointmentDatabase.kt#L69), so no migration JSON schema history is tracked.
- **Dual preference storage:** `AppPreferences` mirrors DataStore writes into `SharedPreferences("etqen")` because widgets and broadcast receivers still read `SharedPreferences` directly.
- **No bundled Ethiopic typeface:** Amharic uses `FontFamily.Serif` platform fallback; English uses `FontFamily.SansSerif`.
- **Minor localization gap:** [TodayCalendarScreens.kt:213](file:///home/antigravity/SamMDash/Etqen/app/src/main/java/com/ethiopicos/etqen/TodayCalendarScreens.kt#L213) shows `"ተደጋጋሚ"` without the week interval in Amharic, unlike the English text.
