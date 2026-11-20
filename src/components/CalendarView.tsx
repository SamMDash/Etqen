import React, { useMemo, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import {
  DAYS_AM,
  DAYS_EN,
  type EtDate,
  getEtMonthLength,
  getFirstDayOfEtMonth,
  getTodayEt,
  isSameEtDate,
  type Lang,
  MONTHS_AM,
  MONTHS_EN,
} from '../lib/ethiopianCalendar';
import { type CalendarEvent, getCalendarEvents } from '../lib/observances';
import { DateDetailModal } from './DateDetailModal';

interface CalendarViewProps {
  lang: Lang;
}

function floorDiv(a: number, b: number): number {
  return Math.floor(a / b);
}

function floorMod(a: number, b: number): number {
  return ((a % b) + b) % b;
}

export const CalendarView: React.FC<CalendarViewProps> = ({ lang }) => {
  const today = useMemo(() => getTodayEt(), []);
  const [year, setYear] = useState(today.year);
  const [month, setMonth] = useState(today.month);
  const [selected, setSelected] = useState<EtDate | null>(null);
  const dragStartX = useRef<number | null>(null);

  const am = lang === 'AM';
  const offset = useMemo(() => getFirstDayOfEtMonth(year, month), [year, month]);
  const count = getEtMonthLength(year, month);

  const moveMonth = (delta: number) => {
    const total = year * 13 + (month - 1) + delta;
    const nextYear = floorDiv(total, 13);
    if (nextYear < 1) return;
    setYear(nextYear);
    setMonth(floorMod(total, 13) + 1);
  };

  const cells = useMemo(() => {
    const list: Array<number | null> = Array.from({ length: offset }, () => null);
    for (let d = 1; d <= count; d++) {
      list.push(d);
    }
    return list;
  }, [offset, count]);

  const monthEvents = useMemo(() => {
    const items: Array<{ day: number; event: CalendarEvent }> = [];
    for (let d = 1; d <= count; d++) {
      const evs = getCalendarEvents({ year, month, day: d });
      for (const ev of evs) {
        items.push({ day: d, event: ev });
      }
    }
    return items;
  }, [year, month, count]);

  const handlePointerDown = (e: React.PointerEvent) => {
    dragStartX.current = e.clientX;
  };

  const handlePointerUp = (e: React.PointerEvent) => {
    if (dragStartX.current === null) return;
    const distance = e.clientX - dragStartX.current;
    dragStartX.current = null;
    if (distance > 55) moveMonth(-1);
    else if (distance < -55) moveMonth(1);
  };

  const weekdayLabels = am ? DAYS_AM : DAYS_EN;
  const monthLabel = am ? MONTHS_AM[month - 1] : MONTHS_EN[month - 1];

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      {/* Month Grid Panel */}
      <section className="lg:col-span-7 bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[24px] p-4 sm:p-6">
        {/* Month Navigation Header */}
        <div className="flex items-center justify-between gap-2">
          <button
            type="button"
            onClick={() => moveMonth(-1)}
            aria-label={am ? 'ያለፈው ወር' : 'Previous month'}
            className="min-h-[44px] min-w-[44px] inline-flex items-center justify-center rounded-xl text-[#141C18] dark:text-[#ECF1EE] hover:bg-black/5 dark:hover:bg-white/10 transition-colors cursor-pointer"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>

          <div className="text-center">
            <h2 className="text-xl sm:text-2xl font-bold text-[#141C18] dark:text-[#ECF1EE]">
              {monthLabel}
            </h2>
            <p className="text-xs text-[#68766F] dark:text-[#98A69E] tabular-nums">
              {year} E.C.
            </p>
          </div>

          <button
            type="button"
            onClick={() => moveMonth(1)}
            aria-label={am ? 'ቀጣይ ወር' : 'Next month'}
            className="min-h-[44px] min-w-[44px] inline-flex items-center justify-center rounded-xl text-[#141C18] dark:text-[#ECF1EE] hover:bg-black/5 dark:hover:bg-white/10 transition-colors cursor-pointer"
          >
            <ChevronRight className="w-5 h-5" />
          </button>
        </div>

        {/* Today jump & Observances header */}
        <div className="flex items-center justify-between mt-3 mb-4 px-1">
          <button
            type="button"
            onClick={() => {
              setYear(today.year);
              setMonth(today.month);
              setSelected(today);
            }}
            className="min-h-[40px] px-3 py-1.5 rounded-lg text-xs font-semibold text-[#174B3D] dark:text-[#9BD0B3] hover:bg-[#DDEDE5]/60 dark:hover:bg-[#1F5E4D]/30 transition-colors cursor-pointer whitespace-nowrap shrink-0"
          >
            {am ? 'ዛሬ' : 'Today'}
          </button>
          <span className="text-[11px] font-medium text-[#68766F] dark:text-[#98A69E] tracking-wide">
            {am ? 'በዓላት • የኦርቶዶክስ ቀናት' : 'HOLIDAYS • ORTHODOX'}
          </span>
        </div>

        {/* Weekday Header */}
        <div className="grid grid-cols-7 gap-1 mb-2">
          {weekdayLabels.map((label) => (
            <div
              key={label}
              className="text-center text-[11px] font-medium text-[#68766F] dark:text-[#98A69E] py-1"
            >
              {label}
            </div>
          ))}
        </div>

        {/* Days Grid (swipeable horizontally) */}
        <div
          className="grid grid-cols-7 gap-1 touch-pan-y select-none"
          onPointerDown={handlePointerDown}
          onPointerUp={handlePointerUp}
        >
          {cells.map((day, idx) => {
            if (day === null) {
              return <div key={`empty-${idx}`} className="aspect-[0.92]" />;
            }

            const date: EtDate = { year, month, day };
            const isToday = isSameEtDate(date, today);
            const isSelected = isSameEtDate(date, selected);
            const events = getCalendarEvents(date);

            return (
              <button
                key={day}
                type="button"
                onClick={() => setSelected(date)}
                className={`aspect-[0.92] min-h-[44px] rounded-[14px] flex flex-col items-center justify-center transition-colors cursor-pointer ${
                  isSelected
                    ? 'bg-[#DDEDE5] text-[#174B3D] dark:bg-[#24473B] dark:text-[#ECF1EE] font-bold'
                    : isToday
                      ? 'bg-[#174B3D] text-white font-bold'
                      : 'hover:bg-black/5 dark:hover:bg-white/10 text-[#141C18] dark:text-[#ECF1EE]'
                }`}
              >
                <span className="text-sm sm:text-base tabular-nums leading-none">
                  {day}
                </span>
                {events.length > 0 && (
                  <span
                    aria-hidden="true"
                    className={`mt-1.5 w-1.5 h-1.5 rounded-full ${
                      isToday && !isSelected
                        ? 'bg-white'
                        : 'bg-[#B88732] dark:bg-[#D7B45A]'
                    }`}
                  />
                )}
              </button>
            );
          })}
        </div>

        {/* Legend */}
        <div className="flex items-center gap-5 mt-5 pt-3 border-t border-black/5 dark:border-white/10 text-xs text-[#68766F] dark:text-[#98A69E]">
          <div className="flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-[#174B3D] dark:bg-[#9BD0B3]" />
            <span>{am ? 'ዛሬ' : 'Today'}</span>
          </div>
          <div className="flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-[#B88732] dark:bg-[#D7B45A]" />
            <span>{am ? 'በዓል' : 'Feast / holiday'}</span>
          </div>
        </div>
      </section>

      {/* This Month Observances Panel */}
      <aside className="lg:col-span-5 bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[24px] p-5 sm:p-6">
        <h3 className="text-xs font-bold tracking-wider text-[#68766F] dark:text-[#98A69E] mb-3">
          {am ? 'በዚህ ወር የሚከበሩ በዓላት' : 'THIS MONTH'}
        </h3>

        {monthEvents.length === 0 ? (
          <p className="text-sm text-[#68766F] dark:text-[#98A69E]">
            {am
              ? 'በዚህ ወር የተመዘገበ በዓል የለም።'
              : 'No observances listed for this month.'}
          </p>
        ) : (
          <ul className="divide-y divide-black/5 dark:divide-white/10">
            {monthEvents.map(({ day, event }, idx) => (
              <li key={`${day}-${event.titleEn}-${idx}`}>
                <button
                  type="button"
                  onClick={() => setSelected({ year, month, day })}
                  className="w-full min-h-[44px] py-2.5 text-left flex items-baseline justify-between gap-3 hover:bg-black/[0.03] dark:hover:bg-white/[0.04] rounded-lg px-2 -mx-2 transition-colors cursor-pointer"
                >
                  <span className="text-sm font-medium text-[#174B3D] dark:text-[#9BD0B3] tabular-nums">
                    {day} · {am ? event.titleAm : event.titleEn}
                  </span>
                  <span className="text-xs text-[#68766F] dark:text-[#98A69E] shrink-0">
                    {event.category}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </aside>

      <DateDetailModal
        date={selected}
        lang={lang}
        onClose={() => setSelected(null)}
      />
    </div>
  );
};
