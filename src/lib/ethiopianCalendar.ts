export type Lang = 'AM' | 'EN';

export interface EtDate {
  readonly year: number;
  readonly month: number;
  readonly day: number;
}

export interface GregorianParts {
  readonly year: number;
  readonly month: number;
  readonly day: number;
}

const ETHIOPIC_EPOCH = 1723856;
export const ADDIS_ABABA_TZ = 'Africa/Addis_Ababa';

export const MONTHS_AM = [
  'መስከረም',
  'ጥቅምት',
  'ሕዳር',
  'ታኅሣሥ',
  'ጥር',
  'የካቲት',
  'መጋቢት',
  'ሚያዝያ',
  'ግንቦት',
  'ሰኔ',
  'ሐምሌ',
  'ነሐሴ',
  'ጳጉሜ',
] as const;

export const MONTHS_EN = [
  'Meskerem',
  'Tikimt',
  'Hidar',
  'Tahsas',
  'Tir',
  'Yekatit',
  'Megabit',
  'Miyazya',
  'Ginbot',
  'Sene',
  'Hamle',
  'Nehasse',
  'Pagume',
] as const;

export const DAYS_AM = ['እሑድ', 'ሰኞ', 'ማክሰኞ', 'ረቡዕ', 'ሐሙስ', 'ዓርብ', 'ቅዳሜ'] as const;
export const DAYS_EN = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'] as const;

function floorMod(a: number, b: number): number {
  return ((a % b) + b) % b;
}

export function isEtLeapYear(year: number): boolean {
  return floorMod(year + 1, 4) === 0;
}

export function getEtMonthLength(year: number, month: number): number {
  if (!Number.isInteger(year) || !Number.isInteger(month)) {
    throw new Error('Year and month must be integers');
  }
  if (month >= 1 && month <= 12) {
    return 30;
  }
  if (month === 13) {
    return isEtLeapYear(year) ? 6 : 5;
  }
  throw new Error('Month must be 1..13');
}

export function createEtDate(year: number, month: number, day: number): EtDate {
  if (
    !Number.isInteger(year) ||
    !Number.isInteger(month) ||
    !Number.isInteger(day) ||
    year <= 0 ||
    month < 1 ||
    month > 13 ||
    day < 1 ||
    day > getEtMonthLength(year, month)
  ) {
    throw new Error('Invalid Ethiopian date');
  }
  return { year, month, day };
}

export function isSameEtDate(a: EtDate | null, b: EtDate | null): boolean {
  if (!a || !b) return false;
  return a.year === b.year && a.month === b.month && a.day === b.day;
}

export function ethiopicToJdn(year: number, month: number, day: number): number {
  return (
    ETHIOPIC_EPOCH +
    365 +
    365 * (year - 1) +
    Math.floor(year / 4) +
    30 * month +
    day -
    31
  );
}

export function jdnToEthiopic(jdn: number): EtDate {
  const r = floorMod(jdn - ETHIOPIC_EPOCH, 1461);
  const n = (r % 365) + 365 * Math.floor(r / 1460);
  const year =
    4 * Math.floor((jdn - ETHIOPIC_EPOCH) / 1461) +
    Math.floor(r / 365) -
    Math.floor(r / 1460);
  const month = Math.floor(n / 30) + 1;
  const day = (n % 30) + 1;
  return { year, month, day };
}

export function gregorianToJdn(year: number, month: number, day: number): number {
  const a = Math.floor((14 - month) / 12);
  const y = year + 4800 - a;
  const m = month + 12 * a - 3;
  return (
    day +
    Math.floor((153 * m + 2) / 5) +
    365 * y +
    Math.floor(y / 4) -
    Math.floor(y / 100) +
    Math.floor(y / 400) -
    32045
  );
}

export function jdnToGregorian(jdn: number): GregorianParts {
  const a = jdn + 32044;
  const b = Math.floor((4 * a + 3) / 146097);
  const c = a - Math.floor((146097 * b) / 4);
  const d = Math.floor((4 * c + 3) / 1461);
  const e = c - Math.floor((1461 * d) / 4);
  const m = Math.floor((5 * e + 2) / 153);
  const day = e - Math.floor((153 * m + 2) / 5) + 1;
  const month = m + 3 - 12 * Math.floor(m / 10);
  const year = 100 * b + d - 4800 + Math.floor(m / 10);
  return { year, month, day };
}

export function ethiopicToDate(et: EtDate): Date {
  const jdn = ethiopicToJdn(et.year, et.month, et.day);
  const greg = jdnToGregorian(jdn);
  // 09:00 UTC corresponds to 12:00 noon in Africa/Addis_Ababa (UTC+3)
  return new Date(Date.UTC(greg.year, greg.month - 1, greg.day, 9, 0, 0));
}

export function dateToEthiopic(date: Date): EtDate {
  const parts = getGregorianPartsInAddis(date);
  const jdn = gregorianToJdn(parts.year, parts.month, parts.day);
  return jdnToEthiopic(jdn);
}

export function getGregorianPartsInAddis(date: Date = new Date()): GregorianParts {
  const fmt = new Intl.DateTimeFormat('en-CA', {
    timeZone: ADDIS_ABABA_TZ,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  });
  const partMap = Object.fromEntries(
    fmt.formatToParts(date).map((p) => [p.type, p.value])
  );
  return {
    year: Number(partMap.year),
    month: Number(partMap.month),
    day: Number(partMap.day),
  };
}

export function getTodayEt(now: Date = new Date()): EtDate {
  return dateToEthiopic(now);
}

export function getEtMonthName(month: number, lang: Lang): string {
  const list = lang === 'AM' ? MONTHS_AM : MONTHS_EN;
  return list[month - 1] ?? '';
}

export function formatEtDate(date: EtDate, lang: Lang): string {
  return `${date.day} ${getEtMonthName(date.month, lang)} ${date.year}`;
}

export function formatGregorianDate(date: Date, lang: Lang = 'EN'): string {
  const locale = lang === 'AM' ? 'am-ET' : 'en-GB';
  const fmt = new Intl.DateTimeFormat(locale, {
    timeZone: ADDIS_ABABA_TZ,
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });
  const parts = Object.fromEntries(
    fmt.formatToParts(date).map((p) => [p.type, p.value])
  );
  if (parts.weekday && parts.day && parts.month && parts.year) {
    return `${parts.weekday}, ${parts.day} ${parts.month} ${parts.year}`;
  }
  return fmt.format(date);
}

/** Returns 0 = Sunday .. 6 = Saturday */
export function getEtWeekday(date: EtDate): number {
  const jdn = ethiopicToJdn(date.year, date.month, date.day);
  return floorMod(jdn + 1, 7);
}

export function getFirstDayOfEtMonth(year: number, month: number): number {
  return getEtWeekday({ year, month, day: 1 });
}

export function addEthiopianDays(start: EtDate, days: number): EtDate {
  const jdn = ethiopicToJdn(start.year, start.month, start.day);
  return jdnToEthiopic(jdn + days);
}

export function parseGregorianIsoDate(input: string): GregorianParts | null {
  const trimmed = input.trim();
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(trimmed);
  if (!match) return null;

  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);

  if (month < 1 || month > 12 || day < 1 || day > 31) return null;

  const probe = new Date(Date.UTC(year, month - 1, day, 12, 0, 0));
  if (
    probe.getUTCFullYear() !== year ||
    probe.getUTCMonth() + 1 !== month ||
    probe.getUTCDate() !== day
  ) {
    return null;
  }

  return { year, month, day };
}
