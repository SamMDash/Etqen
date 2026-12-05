# Etqen Repository Index

> Last reviewed: 2026-12-05  
> Default branch reviewed: `main`  
> Repository: `SamMDash/Etqen`

## 1. Project identity

Etqen is currently a client-side React + TypeScript web application built with Vite. It presents the Ethiopian and Gregorian calendars in Amharic and English. The reviewed branch is not a Flutter project and contains no Android/iOS native project structure in the indexed source files.

## 2. Technology stack

- React 19 / React DOM 19
- TypeScript 5.8 (strict compiler options)
- Vite 6-era toolchain via `@vitejs/plugin-react`
- Tailwind CSS 4 via `@tailwindcss/vite`
- lucide-react icons
- Vitest 3 for unit tests
- No backend, database, authentication, or external runtime API is evident in the reviewed application code.

## 3. Application entry points and architecture

| Path | Responsibility |
| --- | --- |
| `index.html` | HTML document shell and app mount point |
| `src/main.tsx` | React root bootstrap; imports global CSS |
| `src/App.tsx` | Top-level state, navigation, language and theme persistence |
| `src/index.css` | Tailwind import, theme tokens and global styles |
| `src/lib/ethiopianCalendar.ts` | Ethiopian/Gregorian date model, JDN conversion, formatting, Addis Ababa timezone |
| `src/lib/observances.ts` | Fixed observances, Bahire Hasab-derived movable events, weekly fast markers |
| `src/components/TodayView.tsx` | Current dual-calendar date, quick glance, share/copy |
| `src/components/CalendarView.tsx` | 13-month calendar grid, month navigation, swipe handling, event list |
| `src/components/ConverterView.tsx` | Bidirectional date conversion forms |
| `src/components/DateDetailModal.tsx` | Selected-date details and share action |
| `src/components/SettingsView.tsx` | Dark appearance setting and app information |
| `src/components/EtqenLogo.tsx` | Brand mark |
| `src/lib/__tests__/ethiopianCalendar.test.ts` | Calendar conversion and observance unit tests |

## 4. Main domain model and APIs

### Date model

- `EtDate`: immutable `year`, `month`, `day` fields.
- `GregorianParts`: immutable Gregorian `year`, `month`, `day` fields.
- Ethiopian months 1–12 have 30 days; month 13 (Pagume) has 5 or 6 days.
- `ADDIS_ABABA_TZ` is `Africa/Addis_Ababa`.

### Calendar conversion functions

- `isEtLeapYear(year)`
- `getEtMonthLength(year, month)`
- `createEtDate(year, month, day)`
- `ethiopicToJdn(year, month, day)` / `jdnToEthiopic(jdn)`
- `gregorianToJdn(year, month, day)` / `jdnToGregorian(jdn)`
- `ethiopicToDate(et)` / `dateToEthiopic(date)`
- `getGregorianPartsInAddis(date)` / `getTodayEt(now)`
- `getEtWeekday(date)` / `getFirstDayOfEtMonth(year, month)`
- `addEthiopianDays(start, days)`
- `parseGregorianIsoDate(input)`
- Formatting helpers: `getEtMonthName`, `formatEtDate`, `formatGregorianDate`

### Observance functions

- `orthodoxMovableEvents(year)` calculates the movable-event map from the project's Bahire Hasab implementation.
- `getCalendarEvents(date)` returns fixed and movable observances plus Genna/Timket eve fasts and Wednesday/Friday fasting markers when no other event is present.

## 5. User-facing features

1. Today: current Ethiopian and Gregorian dates, Ethiopian year/month/day, share/copy.
2. Calendar: 13-month view, Pagume length, previous/next navigation, Today shortcut, selected-date modal and observance list.
3. Convert: Ethiopian → Gregorian and Gregorian → Ethiopian.
4. Settings: Amharic/English toggle and light/dark appearance.

Language and theme are persisted under `etqen.lang` and `etqen.dark` in localStorage.

## 6. Development commands

Defined in `package.json`:

- `npm run dev` — Vite development server on port 3000.
- `npm run build` — production bundle.
- `npm run lint` — TypeScript type-check (`tsc --noEmit`).
- `npm test` — Vitest run.

## 7. Existing test coverage

The visible Vitest suite checks:
- 30-day Ethiopian months.
- Pagume 5/6-day behavior and leap-year cycle.
- Rejection of an invalid sixth Pagume day in a non-leap year.
- A known Ethiopian ↔ Gregorian conversion (Meskerem 1, 2019 E.C.).
- Addis Ababa date conversion.
- Presence/count of selected Bahire Hasab movable events and Ethiopian New Year.

The current visible suite is concentrated in the calendar domain. Component behavior, accessibility, language persistence, theme persistence, pointer/swipe behavior, share/clipboard fallbacks, and broader observance correctness do not have visible dedicated tests.

## 8. Initial engineering observations / follow-up review

These are review findings, not claims that a runtime build or test run was executed:

- **Platform mismatch to resolve:** the current repository is a web app. If the intended deliverable remains the previously discussed Android app, native Flutter/Android source and build/release configuration are not present in the reviewed main-branch file set.
- **Offline claim needs verification:** the UI/README describes offline operation, but no service-worker registration, Workbox setup, or PWA manifest was found in the reviewed source inventory. A bundled client app may work after assets are cached by the browser, but reliable offline-first behavior is not established by that alone.
- **Observance correctness needs domain validation:** the movable feast algorithm and fixed-date table are central domain logic and should be cross-checked against authoritative Ethiopian Orthodox/Bahire Hasab references across multiple years, especially leap-cycle boundaries and dates that cross Ethiopian months.
- **Date conversion edge cases:** expand tests around Ethiopian year boundaries, Pagume 5/6, Gregorian leap days, timezone offsets around midnight in Addis Ababa, and invalid/negative inputs to low-level JDN functions.
- **Calendar gesture behavior:** pointer handlers currently compare horizontal pointer displacement; verify touch behavior, pointer cancellation, and interaction with vertical scrolling on real mobile browsers.
- **Accessibility:** review modal focus trapping/return focus, Escape handling, semantic labels, keyboard navigation, and contrast in both themes.
- **Documentation drift:** README feature statements should remain synchronized with actual implementation (particularly offline behavior and weekly fasting markers).

## 9. Suggested next review sequence

1. Confirm intended product target: web-only, PWA, or Flutter Android/iOS.
2. Run `npm ci`, `npm run lint`, `npm test`, and `npm run build` in a clean environment; capture actual results.
3. Validate date conversion against independent trusted reference dates over a broad year range.
4. Validate Bahire Hasab observances with authoritative calendars and add table-driven regression tests.
5. Add component-level tests and accessibility checks.
6. If offline/PWA is a requirement, implement and test a manifest, service worker, cache strategy, and installability.
7. If native mobile is the target, establish the intended native architecture and build/release workflow rather than treating this web repository as an existing Flutter project.
