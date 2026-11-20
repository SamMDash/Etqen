import React, { useEffect } from 'react';
import { X, Share2 } from 'lucide-react';
import {
  type EtDate,
  ethiopicToDate,
  formatEtDate,
  formatGregorianDate,
  type Lang,
} from '../lib/ethiopianCalendar';
import { getCalendarEvents } from '../lib/observances';

interface DateDetailModalProps {
  date: EtDate | null;
  lang: Lang;
  onClose: () => void;
}

export const DateDetailModal: React.FC<DateDetailModalProps> = ({
  date,
  lang,
  onClose,
}) => {
  const am = lang === 'AM';

  useEffect(() => {
    if (!date) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [date, onClose]);

  if (!date) return null;

  const events = getCalendarEvents(date);
  const etFormatted = formatEtDate(date, lang);
  const gregFormatted = formatGregorianDate(ethiopicToDate(date), lang);

  const handleShare = async () => {
    const payload = `Etqen • ${etFormatted}\n${gregFormatted}`;
    if (typeof navigator !== 'undefined' && navigator.share) {
      try {
        await navigator.share({ title: etFormatted, text: payload });
        return;
      } catch {
        // Fallback to clipboard
      }
    }
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      try {
        await navigator.clipboard.writeText(payload);
      } catch {
        // Ignore clipboard error
      }
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-[2px]"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-labelledby="date-detail-title"
    >
      <div
        className="w-full max-w-md bg-white dark:bg-[#18201D] border border-black/10 dark:border-white/10 rounded-[24px] p-6 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2
              id="date-detail-title"
              className="text-xl font-bold text-[#141C18] dark:text-[#ECF1EE]"
            >
              {etFormatted}
            </h2>
            <p className="text-sm text-[#68766F] dark:text-[#98A69E] mt-1">
              {gregFormatted}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label={am ? 'ዝጋ' : 'Close'}
            className="min-h-[44px] min-w-[44px] -mr-2 -mt-2 inline-flex items-center justify-center rounded-xl text-[#68766F] hover:bg-black/5 dark:hover:bg-white/10 transition-colors cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="mt-5 space-y-4">
          {events.length === 0 ? (
            <p className="text-sm text-[#68766F] dark:text-[#98A69E]">
              {am
                ? 'በዚህ ቀን ቋሚ በዓል አልተመዘገበም።'
                : 'No fixed holiday is listed for this date.'}
            </p>
          ) : (
            events.map((event, idx) => (
              <div
                key={`${event.titleEn}-${idx}`}
                className="pt-3 first:pt-0 border-t first:border-t-0 border-black/5 dark:border-white/10 space-y-1"
              >
                <p className="font-bold text-sm text-[#174B3D] dark:text-[#9BD0B3]">
                  {am ? event.titleAm : event.titleEn}
                </p>
                <p className="text-sm text-[#141C18] dark:text-[#ECF1EE]">
                  {am ? event.detailAm : event.detailEn}
                </p>
                <p className="text-[11px] font-medium text-[#68766F] dark:text-[#98A69E]">
                  {event.category}
                </p>
              </div>
            ))
          )}
        </div>

        <div className="mt-6 flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={handleShare}
            className="min-h-[44px] px-4 py-2 rounded-xl text-sm font-semibold text-[#174B3D] dark:text-[#9BD0B3] hover:bg-[#DDEDE5]/60 dark:hover:bg-[#1F5E4D]/30 inline-flex items-center gap-2 transition-colors cursor-pointer whitespace-nowrap shrink-0"
          >
            <Share2 className="w-4 h-4" />
            <span>{am ? 'አጋራ' : 'Share'}</span>
          </button>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-4 py-2 rounded-xl text-sm font-semibold bg-[#174B3D] text-white hover:bg-[#123c31] transition-colors cursor-pointer whitespace-nowrap shrink-0"
          >
            {am ? 'ዝጋ' : 'Close'}
          </button>
        </div>
      </div>
    </div>
  );
};
