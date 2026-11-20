# Etqen

Etqen is a React + TypeScript web application for viewing and converting Ethiopian and Gregorian dates, with Amharic and English presentation.

## Features
- **Today**: Dual-calendar view showing the current Ethiopian and Gregorian date in the `Africa/Addis_Ababa` time zone, day-of-month and month-of-year quick glance, and date sharing/copying.
- **Calendar**: 13-month Ethiopian calendar with Pagume (5 or 6 days depending on the leap cycle), horizontal swipe and button navigation, fixed Ethiopian public and Orthodox observances, Bahire Hasab movable feasts/fasts, Genna/Timket eve fasts, weekly Wednesday/Friday fasting markers, and a date detail modal.
- **Convert**: Bidirectional Ethiopian ↔ Gregorian date converter with validation.
- **Settings**: Light/dark appearance toggle persisted in `localStorage`, plus Amharic (`አማ`) and English (`EN`) language switching.

## Development
```bash
npm install
npm run dev
npm test
npm run build
```
