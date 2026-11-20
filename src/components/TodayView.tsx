import React, { useState } from 'react';
import { Check, Copy } from 'lucide-react';
import {
  formatEtDate,
  formatGregorianDate,
  getEtMonthName,
  getTodayEt,
  type Lang,
} from '../lib/ethiopianCalendar';

interface TodayViewProps {
  lang: Lang;
}

export const TodayView: React.FC<TodayViewProps> = ({ lang }) => {
  const am = lang === 'AM';
  const [copied, setCopied] = useState(false);

  const now = new Date();
  const et = getTodayEt(now);
  const etFormatted = formatEtDate(et, lang);
  const gregFormatted = formatGregorianDate(now, lang);

  const handleShare = async () => {
    const text = `Etqen • ${etFormatted}\n${gregFormatted}`;
    if (typeof navigator !== 'undefined' && navigator.share) {
      try {
        await navigator.share({ title: 'Etqen', text });
        return;
      } catch {
        // User cancelled or share unsupported; fall back to clipboard
      }
    }
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      try {
        await navigator.clipboard.writeText(text);
        setCopied(true);
        window.setTimeout(() => setCopied(false), 2000);
      } catch {
        // Clipboard unavailable
      }
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
      {/* Primary Forest Hero Card */}
      <section className="lg:col-span-7 bg-[#174B3D] text-white rounded-[28px] p-6 sm:p-8 shadow-sm">
        <div className="space-y-3">
          <p className="text-[11px] font-bold tracking-wider text-[#BBD8C8]">
            {am ? 'ዛሬ በኢትዮጵያ ቀን አቆጣጠር' : 'TODAY IN THE ETHIOPIAN CALENDAR'}
          </p>
          <h1 className="text-3xl sm:text-4xl font-bold tracking-tight text-white tabular-nums">
            {etFormatted}
          </h1>
          <p className="text-sm sm:text-base text-[#D7E8DE]">{gregFormatted}</p>

          <hr className="border-white/20 my-4" />

          <div className="flex items-end justify-between pt-1">
            <div>
              <p className="text-[10px] font-semibold tracking-wider text-[#DDEDE5]">
                {am ? 'ዓመተ ምሕረት' : 'ETHIOPIAN YEAR'}
              </p>
              <p className="text-2xl sm:text-3xl font-bold tabular-nums mt-0.5">
                {et.year}
              </p>
            </div>
            <div className="text-right">
              <p className="text-[10px] font-semibold tracking-wider text-[#DDEDE5]">
                {am ? 'ወር' : 'MONTH'}
              </p>
              <p className="text-xl sm:text-2xl font-semibold mt-0.5">
                {getEtMonthName(et.month, lang)}
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Quick Glance & Share */}
      <div className="lg:col-span-5 space-y-4">
        <p className="text-[11px] font-bold tracking-wider text-[#68766F] dark:text-[#98A69E] px-1">
          {am ? 'ፈጣን መረጃ' : 'QUICK GLANCE'}
        </p>

        <div className="grid grid-cols-2 gap-3">
          <div className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[18px] p-4">
            <p className="text-xs text-[#68766F] dark:text-[#98A69E]">
              {am ? 'የወሩ ቀን' : 'Day of month'}
            </p>
            <p className="text-2xl font-bold mt-2 tabular-nums text-[#141C18] dark:text-[#ECF1EE]">
              {et.day}
            </p>
          </div>
          <div className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[18px] p-4">
            <p className="text-xs text-[#68766F] dark:text-[#98A69E]">
              {am ? 'ወር' : 'Month'}
            </p>
            <p className="text-2xl font-bold mt-2 tabular-nums text-[#141C18] dark:text-[#ECF1EE]">
              {et.month} / 13
            </p>
          </div>
        </div>

        <div className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[18px] p-4 flex items-center justify-between gap-4">
          <div className="min-w-0">
            <p className="font-semibold text-sm text-[#141C18] dark:text-[#ECF1EE]">
              {am ? 'ቀኑን አጋራ' : "Share today's date"}
            </p>
            <p className="text-xs text-[#68766F] dark:text-[#98A69E] mt-0.5">
              {copied
                ? am
                  ? 'ወደ ቅንጥብ ሰሌዳ ተቀድቷል'
                  : 'Copied to clipboard'
                : am
                  ? 'ሁለቱንም ቀኖች አጋራ'
                  : 'Share both calendar dates'}
            </p>
          </div>
          <button
            type="button"
            onClick={handleShare}
            aria-label={am ? 'ቀኑን አጋራ' : "Share today's date"}
            className="min-h-[44px] min-w-[44px] inline-flex items-center justify-center rounded-xl text-[#174B3D] dark:text-[#9BD0B3] hover:bg-[#DDEDE5]/60 dark:hover:bg-[#1F5E4D]/30 transition-colors shrink-0 cursor-pointer"
          >
            {copied ? <Check className="w-5 h-5" /> : <Copy className="w-5 h-5" />}
          </button>
        </div>

        <p className="text-xs text-[#68766F] dark:text-[#98A69E] px-1">
          {am ? 'ከመስመር ውጭ ይሰራል' : 'Works offline'}
        </p>
      </div>
    </div>
  );
};
