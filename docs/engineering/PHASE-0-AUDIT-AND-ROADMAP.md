# Etqen Engineering Audit and Delivery Roadmap

**Repository:** `SamMDash/Etqen`  
**Baseline branch:** `main`  
**Baseline commit:** `bda817c4f1a82672847aca2df2887f49cbbc18e9`  
**Audit date:** 2026-12-05  
**Status:** Phase 0 — baseline audit and implementation blueprint

This document records the repository state inspected before structural changes. It is the engineering baseline for the phased modernization. It does not claim that every runtime behavior has been device-tested; findings below distinguish source-level observations from items requiring runtime verification.

---

## 1. Product and technical direction

Etqen should remain a **native, offline-first Android application**. Its core value is dependable Ethiopian and Gregorian calendar functionality, culturally relevant observances, personal date management, and excellent Android integration.

A remote server is not a prerequisite for the core product. Conversion, calendar browsing, personal events, reminders, and widgets must continue to work without network access. A cloud service may later provide optional backup and synchronization, but must not become a runtime dependency for basic calendar use.

### Product quality goals

1. Calendar calculations are independently validated and deterministic.
2. User-created data is durable, exportable, and recoverable.
3. All screens share a coherent, accessible design system.
4. Background reminders and widgets recover correctly after reboot and time changes.
5. The app remains responsive on mid-range Android devices.
6. Every release is reproducible, tested, and signed with an appropriate key.

## 2. Baseline repository inventory

### Platform and build

| Item | Observed baseline |
|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin / Compose compiler plugin | 2.1.0 |
| Gradle in CI | 8.9 |
| Java | 17 |
| Compile / target SDK | 35 / 35 |
| Minimum SDK | 26 |
| Compose BOM | 2025.01.00 |
| Backdrop blur | Haze 1.2.2 |
| Persistence | SharedPreferences and JSON |
| Calendar conversion | Android ICU `EthiopicCalendar` |
| Local timezone convention | `Africa/Addis_Ababa` in core calendar paths |
| Automated tests | One JUnit test class with four test methods |
| CI | GitHub Actions workflow: `.github/workflows/android-release.yml` |
| Gradle wrapper | No `gradlew` or `gradle/wrapper` files in the inspected tree |

### Source inventory

| Area | Files / observations |
|---|---|
| Main application | `MainActivity.kt`, 1,037 lines / approximately 64 KB |
| Appointment planning | `AppointmentPlanner.kt`, 292 lines; JSON-backed SharedPreferences store |
| Appointment card export | `AppointmentCardExporter.kt`, 211 lines |
| Daily date notification | `CalendarNotification.kt`, 142 lines |
| Observance reminders | `ObservanceReminders.kt`, 158 lines |
| Widgets | Five provider classes under `widget/`, using RemoteViews |
| Tests | `EtDateTest.kt`, 28 lines and four test methods |
| UI tests | No instrumentation/UI test source set found |
| Fonts | No bundled font resource found |

The primary application file currently contains the date model, ICU conversion facade, fixed and movable observance definitions, app state/navigation, theme and glass components, and multiple screen composables. This is the main maintainability constraint.

### Existing user-facing capabilities

- Ethiopian and Gregorian date display and conversion.
- Ethiopian 13-month calendar and Pagume handling.
- Amharic and English labels.
- Today, month calendar, converter, and settings screens.
- Fixed and selected movable Orthodox/public observances.
- Appointment planning and shareable appointment cards.
- Daily date notification and observance reminders.
- Five widget provider classes: general/month, minimal, month, today-date, and next-event implementations (some providers inherit shared behavior).
- Light/dark themes and the current Liquid Glass/Haze visual system.
- Offline operation for the principal features.

The README describes four widgets, while the manifest registers five provider classes. The product inventory and naming should be reconciled during the widget phase.

---

## 3. Audit findings and risks

Severity definitions: **P0** = release/security blocker; **P1** = foundational correctness or reliability risk; **P2** = important quality/maintainability issue; **P3** = polish or future capability.

| ID | Priority | Finding | Consequence | Planned response |
|---|---|---|---|---|
| A-01 | P1 | `MainActivity.kt` combines domain logic, application state, and UI in one 1,037-line file. | Changes are coupled; logic is difficult to test independently. | Extract calendar/domain logic first, then feature UI and state holders. |
| A-02 | P1 | Movable Orthodox observances are calculated in app code and README explicitly calls them provisional. | Incorrect dates could mislead users, especially for liturgical use. | Build a reference dataset and year-by-year tests before treating dates as authoritative. |
| A-03 | P1 | Date tests cover basic month lengths, selected leap-year examples, and one invalid date only. | Conversion, round trips, year boundaries, weekday alignment, and observances lack meaningful regression coverage. | Add a broad deterministic calendar test matrix and independent reference fixtures. |
| A-04 | P1 | Appointments are serialized as JSON in SharedPreferences. | More complex events, recurring rules, queries, migrations, and reminders will become fragile. | Migrate to Room through a tested, non-destructive data migration. |
| A-05 | P1 | Release APKs use the standard debug signing configuration. | Builds are suitable for testing but not production distribution or Play publishing. | Introduce protected release signing configuration and keep debug builds separate. |
| A-06 | P1 | A push to `main` triggers a release build and the workflow publishes a versioned GitHub Release for successful main pushes. | Documentation-only or intermediate commits can publish releases; this couples every phase commit to public release creation. | Separate validation/build from release publication; publish only on explicit tag or manual release action. |
| A-07 | P1 | Calendar/date handling uses explicit Addis Ababa timezone in core paths, but some Gregorian display formatting uses the device default timezone/locale. | Date labels can differ on devices configured to another timezone or locale. | Centralize date/time formatting and explicitly select timezone and locale for each display contract. |
| A-08 | P2 | No Room, DataStore, repository layer, or ViewModel-based feature state is present in the inspected dependencies/source. | Data access and UI lifecycle are coupled; scaling features will increase complexity. | Introduce repositories, Room for structured data, DataStore for preferences, and lifecycle-aware state. |
| A-09 | P2 | Observance reminders schedule up to 370 days of individual alarms and rebuild them after system events. | Scheduling work and alarm lifecycle need profiling; stale alarms and request-code collisions need explicit tests. | Centralize reminder planning, use stable identifiers, test cancellation/rescheduling, and profile on device. |
| A-10 | P2 | Widget providers contain overlapping date, preference, formatting, and RemoteViews logic. | Fixes and visual behavior can diverge between widgets. | Share widget data/formatting/update helpers and add widget rendering/refresh checks. |
| A-11 | P2 | No Android instrumentation/UI tests, static analysis gate, or explicit dependency verification step appears in the workflow. | Regressions in navigation, accessibility, and platform integration may pass CI. | Add staged test and quality gates after architecture stabilizes. |
| A-12 | P2 | No Gradle wrapper is committed. | Builds depend on a preinstalled Gradle version outside CI and are less reproducible for contributors. | Add and verify the Gradle wrapper pinned to the CI-compatible Gradle version. |
| A-13 | P2 | Amharic currently relies on a platform serif fallback; no licensed bundled font is present. | Typography varies by device and is not fully controlled by the app. | Select a redistributable Ethiopic font and implement explicit Amharic/English font families. |
| A-14 | P2 | Backup is enabled in the manifest, but no explicit export/restore workflow or documented backup contract exists. | Users have no clear portable recovery mechanism for appointments and preferences. | Define a versioned backup format and validate export/import before cloud sync. |
| A-15 | P3 | README and source inventory are not fully aligned (widget count and some feature descriptions). | Documentation can misrepresent the shipped product. | Update documentation as feature work is completed. |

### Additional implementation notes

- The current calendar facade uses Android ICU. Preserve it as the initial conversion implementation; do not replace it with a hand-written algorithm without evidence and comparative tests.
- The current app has no need for a mandatory remote backend. A local-first architecture is the correct default.
- The current Haze-based glass treatment is a useful foundation. Visual polish should be applied through shared components and tokens, not one-off styling on every screen.
- The release workflow currently builds split ARM APKs and signs them with the debug key. Production signing must be handled separately from the functional architecture work.
- The audit did not validate every listed fixed observance against an authoritative calendar. Those dates belong in the same verification process as movable observances.

---

## 4. Target architecture

Adopt a pragmatic layered architecture. Start with package boundaries inside the existing `:app` module; do not create multiple Gradle modules until dependency boundaries and build times justify them.

```text
app/src/main/java/com/ethiopicos/etqen/
  core/
    calendar/       # Pure date models, conversion facade, date arithmetic
    localization/   # Locale, strings, date/number formatting
    design/         # Theme, typography, tokens, glass components
    common/         # Shared utilities and result types

  domain/
    model/          # Event, reminder, appointment, observance models
    repository/     # Repository contracts
    usecase/        # Calendar and event use cases

  data/
    local/
      database/     # Room database, entities, DAOs, migrations
      preferences/  # DataStore preferences
    repository/     # Repository implementations
    backup/         # Versioned import/export

  feature/
    today/
    calendar/
    converter/
    events/
    appointments/
    settings/

  platform/
    notifications/
    widgets/
    boot/
```

### Architectural rules

1. UI composables render state and emit user actions; they do not own persistence or calendar algorithms.
2. Calendar/domain code must be testable on the JVM wherever possible.
3. Repositories are the boundary between use cases and storage.
4. Room is the source of truth for structured user data; DataStore owns simple preferences.
5. Android services, receivers, widgets, and alarms live behind platform adapters.
6. The calendar engine and core user data must not require network access.
7. Preserve current user data and behavior through every migration.
8. Avoid broad rewrites: move one responsibility at a time and keep the app buildable after each phase.

---

## 5. Phased delivery plan and acceptance criteria

Each phase is a separate, reviewable change set on `main`. Run the relevant checks once after the phase is complete, not after every individual edit. Do not begin the next phase until the current phase's acceptance criteria are met.

### Phase 0 — Audit and blueprint (this phase)

**Deliverable:** this document, baseline inventory, risk register, target architecture, and acceptance criteria.

**Exit criteria**
- Current branch and build baseline recorded.
- Existing features and major technical risks inventoried.
- Target architecture and migration order documented.
- No runtime behavior changed.

### Phase 1 — Architecture foundation and safe extraction

**Scope**
- Add a pinned Gradle wrapper.
- Establish package boundaries without changing product behavior.
- Extract `EtDate`, Ethiopian month/leap rules, ICU conversion, weekday and date arithmetic into a dedicated calendar core package.
- Move fixed/movable observance definitions behind a domain-facing API.
- Introduce lightweight repository/state boundaries where required; do not migrate storage yet.
- Preserve existing public behavior and data formats.

**Acceptance**
- Existing app builds and opens.
- Existing calendar, converter, reminders, and widgets continue to use the extracted APIs.
- No user data is discarded or rewritten.
- Unit tests run through the wrapper.
- MainActivity is materially smaller and contains no calendar algorithm implementation.

### Phase 2 — Calendar correctness and reference validation

**Scope**
- Establish independently verified Ethiopian/Gregorian reference fixtures.
- Test Gregorian↔Ethiopian round trips, year boundaries, Pagume, leap years, weekday alignment, Addis Ababa timezone behavior, and supported Android ICU behavior.
- Validate fixed observances and movable Bahire Hasab calculations by year against authoritative sources.
- Mark uncertain or moon-sighting-dependent dates as estimates rather than exact facts.

**Acceptance**
- Every supported calendar invariant has deterministic tests.
- Reference fixtures identify their source and applicable year.
- No unverified movable observance is represented as authoritative.
- Boundary tests pass across a multi-year matrix.

### Phase 3 — Persistence foundation

**Scope**
- Add Room entities, DAOs, database, and repository implementations.
- Add DataStore for preferences.
- Migrate appointments and other structured personal data from SharedPreferences/JSON.
- Preserve widget settings and existing notification preferences.
- Add database migrations and corruption/recovery handling.

**Acceptance**
- Existing appointments survive upgrade and migration.
- Create/read/update/delete and process-restart tests pass.
- Migration is idempotent or safely versioned.
- No core feature requires internet access.

### Phase 4 — Frontend system and accessibility

**Scope**
- Consolidate theme tokens, typography, spacing, glass materials, and reusable components.
- Complete neutral light/dark palettes and real blur/fallback behavior.
- Apply consistent interaction feedback, animation, and reduced-motion behavior.
- Improve Amharic typography with a redistributable font.
- Verify contrast, text scaling, TalkBack semantics, and compact/large layouts.

**Acceptance**
- Screens use shared tokens/components rather than duplicated styles.
- Light and dark modes remain readable.
- Core flows are usable with larger text and screen readers.
- Blur has a performant fallback and does not impair scrolling.

### Phase 5 — Today, Calendar, and Converter experience

**Scope**
- Rework Today as a customizable date/agenda dashboard.
- Improve month/year navigation and date-detail presentation.
- Add agenda and year overview modes.
- Improve converter input, picker, validation, date arithmetic, and sharing.

**Acceptance**
- Existing functions remain available.
- Date selection and navigation are state-safe through rotation/process recreation.
- Calendar views agree with the validated calendar core.
- No UI action blocks the main thread.

### Phase 6 — Events, appointments, and reminders

**Scope**
- General personal event model, categories, notes, recurrence, and multiple reminders.
- Appointment editing/deletion and event search.
- Notification action/deep-link behavior.
- Robust alarm identity, cancellation, rescheduling, reboot, and timezone/date-change handling.

**Acceptance**
- Events persist across restart and migration.
- Recurrence and reminder edge cases have tests.
- No duplicate or orphaned alarms after edits, disable, or reboot.
- Reminder permission denial is handled without breaking event creation.

### Phase 7 — Widgets and Android integrations

**Scope**
- Unify widget data/update logic.
- Improve widget customization and date/event display.
- Add appropriate deep links and refresh behavior.
- Evaluate Quick Settings tile and Wear OS as separate scoped additions.

**Acceptance**
- Every widget reflects current app preferences and date.
- Refresh works after reboot, date/time/timezone change, and relevant data edits.
- Widget code does not duplicate calendar calculations.

### Phase 8 — Backup, restore, and interoperability

**Scope**
- Versioned local backup/export and restore.
- ICS calendar export/subscription support where appropriate.
- Safe import validation, duplicate handling, and user-visible restore preview.

**Acceptance**
- Backup can be restored on a clean installation.
- Invalid or older files fail safely without corrupting current data.
- Exported event dates preserve their intended calendar/time semantics.

### Phase 9 — Ethiopian and regional calendar expansion

**Scope**
- More complete Orthodox observances with authoritative validation.
- Islamic/Hijri dates with explicit moon-sighting uncertainty.
- Ethiopian public, cultural, and historical observances.
- Ge'ez numeral display and Ethiopian time as optional features.
- Additional languages only after localization infrastructure is mature.

**Acceptance**
- Each calendar source and uncertainty policy is documented.
- Users can distinguish official, calculated, estimated, and personal events.
- New features do not compromise offline core functionality.

### Phase 10 — Optional cloud synchronization

**Scope**
- Evaluate Supabase or an equivalent service only after local data contracts stabilize.
- Account lifecycle, encrypted transport, conflict resolution, deletion/export, and opt-in sync.
- Shared calendars only after privacy and permissions are designed.

**Acceptance**
- App works fully offline when signed out or disconnected.
- Sync conflicts are deterministic and recoverable.
- User data is never silently overwritten or uploaded without explicit opt-in.

### Phase 11 — Production readiness and release engineering

**Scope**
- Protected production signing key and secure CI configuration.
- Separate CI validation from release publication.
- Dependency and license review, shrinking/obfuscation validation, crash diagnostics policy, and release notes.
- Performance, accessibility, compatibility, and device acceptance matrix.

**Acceptance**
- Reproducible signed release build.
- Release is published only through an explicit release action/tag.
- Automated tests and quality checks pass.
- Backup/restore and upgrade paths are verified.
- No debug signing key is used for production distribution.

---

## 6. Test and quality strategy

### Calendar domain tests
- Month lengths and leap-year cycle.
- All valid and invalid Pagume days.
- First/last day of each Ethiopian year.
- Ethiopian↔Gregorian round trips.
- Gregorian leap-day boundaries.
- Weekday alignment.
- Date addition/subtraction across month/year boundaries.
- Timezone behavior around local midnight.
- Fixed and movable observance fixtures over multiple years.

### Data tests
- Repository CRUD.
- JSON-to-Room migration.
- Database upgrade migrations.
- Process restart and data restoration.
- Backup import/export validation.
- Duplicate and malformed input handling.

### Android integration tests
- Notification permission granted/denied.
- Alarm scheduling, cancellation, reboot, date/time/timezone changes.
- Widget update and resize.
- Deep links and notification taps.
- App lifecycle and process recreation.

### UI and accessibility tests
- Today, calendar, converter, settings, and event flows.
- Light/dark theme.
- Amharic and English.
- Small and large screens, landscape, and large font scale.
- TalkBack semantics and touch target sizes.
- Animation/blur fallback behavior.

### Performance checks
- Cold start and screen transition latency.
- Calendar year navigation.
- Reminder scheduling cost.
- Widget refresh cost.
- Memory and frame stability on a mid-range Android device.

---

## 7. Scope controls and implementation policy

- Work directly on `main`, as requested.
- Keep each phase to one coherent commit or a small, explicitly grouped set of commits.
- Run CI after a phase is complete, not after every edit.
- Do not publish a user-facing release for routine engineering commits; release publication must become explicit.
- Never delete or overwrite existing user data during refactors.
- Do not add a remote backend before the offline architecture and data model are stable.
- Do not replace Android ICU or the current Haze implementation without evidence that the replacement is safer or better.
- Do not label Orthodox or Islamic dates authoritative without the appropriate validation source.
- Report exact commit, workflow status, tests run, known limitations, and next phase after each phase.

## 8. Immediate next phase

**Phase 1: Architecture foundation and safe extraction.**

Begin by adding the Gradle wrapper and extracting the Ethiopian date model/conversion facade into the calendar core package with characterization tests. Then move observance calculation behind a stable API. Keep all UI behavior and persisted formats unchanged during this phase.
