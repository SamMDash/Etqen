import { describe, expect, it } from 'vitest';
import {
  createEtDate,
  dateToEthiopic,
  ethiopicToJdn,
  getEtMonthLength,
  gregorianToJdn,
  isEtLeapYear,
  jdnToEthiopic,
  jdnToGregorian,
} from '../ethiopianCalendar';
import { getCalendarEvents, orthodoxMovableEvents } from '../observances';

describe('EtDate and Ethiopian calendar conversion', () => {
  it('regular months have 30 days', () => {
    for (let month = 1; month <= 12; month++) {
      expect(getEtMonthLength(2019, month)).toBe(30);
    }
  });

  it('Pagume has 5 or 6 days depending on leap cycle', () => {
    expect(getEtMonthLength(2019, 13)).toBe(6);
    expect(getEtMonthLength(2015, 13)).toBe(6);
    expect(getEtMonthLength(2016, 13)).toBe(5);
  });

  it('leap cycle is correct', () => {
    expect(isEtLeapYear(2015)).toBe(true);
    expect(isEtLeapYear(2016)).toBe(false);
    expect(isEtLeapYear(2019)).toBe(true);
  });

  it('rejects invalid Pagume day in non-leap year', () => {
    expect(() => createEtDate(2016, 13, 6)).toThrow('Invalid Ethiopian date');
  });

  it('converts Meskerem 1 2019 to 2026-09-11 and back', () => {
    const jdn = ethiopicToJdn(2019, 1, 1);
    expect(jdnToGregorian(jdn)).toEqual({ year: 2026, month: 9, day: 11 });
    expect(jdnToEthiopic(gregorianToJdn(2026, 9, 11))).toEqual({
      year: 2019,
      month: 1,
      day: 1,
    });
  });

  it('maps 2026-11-19 in Addis Ababa to 10 Hidar 2019', () => {
    const dt = new Date('2026-11-19T12:00:00Z');
    expect(dateToEthiopic(dt)).toEqual({ year: 2019, month: 3, day: 10 });
  });

  it('computes Bahire Hasab movable feasts and fixed holidays', () => {
    const movable = orthodoxMovableEvents(2019);
    expect(movable.size).toBe(10);
    const enkutatash = getCalendarEvents({ year: 2019, month: 1, day: 1 });
    expect(enkutatash.some((e) => e.titleEn === 'Ethiopian New Year')).toBe(true);
  });
});
