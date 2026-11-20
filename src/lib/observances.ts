import {
  addEthiopianDays,
  type EtDate,
  getEtWeekday,
  isEtLeapYear,
} from './ethiopianCalendar';

export interface CalendarEvent {
  readonly titleAm: string;
  readonly titleEn: string;
  readonly detailAm: string;
  readonly detailEn: string;
  readonly category: string;
}

function floorMod(a: number, b: number): number {
  return ((a % b) + b) % b;
}

const MOVABLE_DEFINITIONS: ReadonlyArray<readonly [number, string, string]> = [
  [0, 'ጾመ ነነዌ', 'Fast of Nineveh'],
  [14, 'ዐቢይ ጾም', 'Great Lent begins'],
  [41, 'ደብረ ዘይት', 'Debre Zeit'],
  [62, 'ሆሳዕና', 'Hosanna (Palm Sunday)'],
  [67, 'ስቅለት', 'Siklet (Good Friday)'],
  [69, 'ትንሳኤ', 'Fasika (Easter)'],
  [93, 'ርክበ ካህናት', 'Rikbe Kahinat'],
  [108, 'ዕርገት', 'Ascension'],
  [118, 'ጰራቅሊጦስ', 'Pentecost'],
  [119, 'ጾመ ሐዋርያት', "Apostles' Fast begins"],
];

const TEWSAK_BY_WEEKDAY: Record<number, number> = {
  0: 7, // Sunday
  1: 6, // Monday
  2: 5, // Tuesday
  3: 4, // Wednesday
  4: 3, // Thursday
  5: 2, // Friday
  6: 8, // Saturday
};

export function orthodoxMovableEvents(year: number): Map<string, CalendarEvent> {
  const ameteAlem = 5500 + year;
  const medeb = floorMod(ameteAlem, 19);
  const wember = floorMod(medeb + 18, 19);
  const abekte = (wember * 11) % 30;
  const metqi = 30 - abekte;
  const metqiMonth = metqi > 14 ? 1 : 2;
  const weekday = getEtWeekday({ year, month: metqiMonth, day: metqi });
  const tewsak = TEWSAK_BY_WEEKDAY[weekday] ?? 8;
  const mebaja = metqi + tewsak;

  const nineveh: EtDate =
    metqi > 14
      ? mebaja <= 30
        ? { year, month: 5, day: mebaja }
        : { year, month: 6, day: mebaja - 30 }
      : { year, month: 6, day: mebaja };

  const events = new Map<string, CalendarEvent>();
  for (const [offset, titleAm, titleEn] of MOVABLE_DEFINITIONS) {
    const date = addEthiopianDays(nineveh, offset);
    events.set(`${date.month}-${date.day}`, {
      titleAm,
      titleEn,
      detailAm: 'በባሕረ ሐሳብ ስሌት የሚወሰን ተንቀሳቃሽ የኦርቶዶክስ በዓል/ጾም።',
      detailEn:
        'Movable Orthodox observance calculated from the Fast of Nineveh using Bahire Hasab.',
      category: 'Orthodox • Movable',
    });
  }
  return events;
}

export function getCalendarEvents(date: EtDate): CalendarEvent[] {
  const list: CalendarEvent[] = [];
  const gennaDay = isEtLeapYear(date.year - 1) ? 28 : 29;
  const key = `${date.month}-${date.day}`;

  const fixedMap: Record<string, CalendarEvent> = {
    '1-1': {
      titleAm: 'እንቁጣጣሽ',
      titleEn: 'Ethiopian New Year',
      detailAm: 'የአዲስ ዓመት መጀመሪያ።',
      detailEn: 'Ethiopian New Year; start of the year.',
      category: 'Public / Cultural',
    },
    '1-17': {
      titleAm: 'መስቀል',
      titleEn: 'Meskel',
      detailAm: 'የመስቀል በዓል።',
      detailEn: 'Finding of the True Cross.',
      category: 'Orthodox / Public',
    },
    '2-5': {
      titleAm: 'አቡነ ገብረ መንፈስ ቅዱስ',
      titleEn: 'Abune Gebre Menfes Kidus',
      detailAm: 'የቅዱሱ መታሰቢያ።',
      detailEn: 'Commemoration of Abune Gebre Menfes Kidus.',
      category: 'Orthodox',
    },
    '2-14': {
      titleAm: 'አቡነ አረጋዊ',
      titleEn: 'Abune Aregawi',
      detailAm: 'የቅዱሱ መታሰቢያ።',
      detailEn: 'Commemoration of Abune Aregawi.',
      category: 'Orthodox',
    },
    '3-21': {
      titleAm: 'ጽዮን ማርያም',
      titleEn: 'Tsion Mariam',
      detailAm: 'የጽዮን ማርያም በዓል።',
      detailEn: 'Tsion Mariam feast.',
      category: 'Orthodox',
    },
    '3-29': {
      titleAm: 'የብሔረሰቦች ቀን',
      titleEn: "Nations, Nationalities and Peoples' Day",
      detailAm: 'የብሔረሰቦች ቀን መታሰቢያ።',
      detailEn: "Ethiopia's Nations, Nationalities and Peoples' Day.",
      category: 'Public',
    },
    [`4-${gennaDay}`]: {
      titleAm: 'ገና',
      titleEn: 'Genna (Christmas)',
      detailAm: 'የልደት በዓል።',
      detailEn: 'Ethiopian Orthodox Christmas.',
      category: 'Orthodox / Public',
    },
    '5-11': {
      titleAm: 'ጥምቀት',
      titleEn: 'Timket (Epiphany)',
      detailAm: 'የጥምቀት በዓል።',
      detailEn: 'Ethiopian Orthodox Epiphany.',
      category: 'Orthodox / Public',
    },
    '5-12': {
      titleAm: 'ቃና ዘገሊላ',
      titleEn: 'Kana Zegelila',
      detailAm: 'የቃና ዘገሊላ በዓል።',
      detailEn: 'Wedding at Cana.',
      category: 'Orthodox',
    },
    '6-16': {
      titleAm: 'ኪዳነ ምሕረት',
      titleEn: 'Kidane Mihret',
      detailAm: 'የኪዳነ ምሕረት በዓል።',
      detailEn: 'Kidane Mihret feast.',
      category: 'Orthodox',
    },
    '6-23': {
      titleAm: 'የዓድዋ ድል',
      titleEn: 'Adwa Victory Day',
      detailAm: 'የዓድዋ ድል መታሰቢያ።',
      detailEn: 'Commemoration of the victory at Adwa.',
      category: 'Public',
    },
    '7-29': {
      titleAm: 'ብሥራት',
      titleEn: 'Bisrat (Annunciation)',
      detailAm: 'የብሥራት በዓል።',
      detailEn: 'Annunciation.',
      category: 'Orthodox',
    },
    '8-23': {
      titleAm: 'የሠራተኞች ቀን',
      titleEn: "International Workers' Day",
      detailAm: 'የሠራተኞች ቀን።',
      detailEn: "International Workers' Day.",
      category: 'Public',
    },
    '8-27': {
      titleAm: 'የአርበኞች ድል ቀን',
      titleEn: "Patriots' Victory Day",
      detailAm: 'የአርበኞች ድል መታሰቢያ።',
      detailEn: "Patriots' Victory Day.",
      category: 'Public',
    },
    '9-1': {
      titleAm: 'ልደታ ለማርያም',
      titleEn: 'Lideta Mariam',
      detailAm: 'የማርያም ልደት በዓል።',
      detailEn: 'Nativity of the Virgin Mary.',
      category: 'Orthodox',
    },
    '9-20': {
      titleAm: 'የግንቦት 20 ቀን',
      titleEn: 'Derg Downfall Day',
      detailAm: 'የግንቦት 20 መታሰቢያ።',
      detailEn: 'Derg Downfall Day.',
      category: 'Public',
    },
    '12-16': {
      titleAm: 'ፍልሰታ',
      titleEn: 'Filseta (Assumption)',
      detailAm: 'የፍልሰታ በዓል።',
      detailEn: 'Dormition / Assumption of the Virgin Mary.',
      category: 'Orthodox',
    },
  };

  const fixed = fixedMap[key];
  if (fixed) {
    list.push(fixed);
  }

  const movable = orthodoxMovableEvents(date.year).get(key);
  if (movable) {
    list.push(movable);
  }

  if (date.month === 4 && date.day === 28) {
    list.push({
      titleAm: 'የገና ጾመ ገኃድ',
      titleEn: 'Genna Eve Fast',
      detailAm: 'የገና ዋዜማ ጾም።',
      detailEn: 'Eve-of-Genna fast day.',
      category: 'Orthodox • Fast',
    });
  }

  if (date.month === 5 && date.day === 10) {
    list.push({
      titleAm: 'የጥምቀት ጾመ ገኃድ',
      titleEn: 'Timket Eve Fast',
      detailAm: 'የጥምቀት ዋዜማ ጾም።',
      detailEn: 'Eve-of-Timket fast day.',
      category: 'Orthodox • Fast',
    });
  }

  const weekday = getEtWeekday(date);
  if ((weekday === 3 || weekday === 5) && list.length === 0) {
    list.push({
      titleAm: 'የረቡዕ / ዓርብ ጾም',
      titleEn: 'Wednesday / Friday fast',
      detailAm:
        'በተለምዶ ረቡዕና ዓርብ የሚጾሙ ቀናት ናቸው፤ የበዓላት ልዩ ሁኔታዎች ሊኖሩ ይችላሉ።',
      detailEn:
        'Traditional weekly fasting days; feast-day dispensations may apply.',
      category: 'Orthodox • Weekly fast',
    });
  }

  return list;
}
