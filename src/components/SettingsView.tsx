import React from 'react';
import type { Lang } from '../lib/ethiopianCalendar';

interface SettingsViewProps {
  lang: Lang;
  dark: boolean;
  onToggleDark: (value: boolean) => void;
}

export const SettingsView: React.FC<SettingsViewProps> = ({
  lang,
  dark,
  onToggleDark,
}) => {
  const am = lang === 'AM';

  return (
    <div className="space-y-5 max-w-2xl">
      <h1 className="text-2xl font-bold text-[#141C18] dark:text-[#ECF1EE]">
        {am ? 'ቅንብሮች' : 'Settings'}
      </h1>

      {/* Dark appearance toggle */}
      <div className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[18px] p-4 sm:p-5 flex items-center justify-between gap-4">
        <div>
          <p className="font-semibold text-sm sm:text-base text-[#141C18] dark:text-[#ECF1EE]">
            {am ? 'ጨለማ ገጽታ' : 'Dark appearance'}
          </p>
          <p className="text-xs text-[#68766F] dark:text-[#98A69E] mt-0.5">
            {am ? 'የመተግበሪያውን ገጽታ ቀይር' : 'Use a darker color scheme'}
          </p>
        </div>

        <button
          type="button"
          role="switch"
          aria-checked={dark}
          aria-label={am ? 'ጨለማ ገጽታ' : 'Dark appearance'}
          onClick={() => onToggleDark(!dark)}
          className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#174B3D] ${
            dark ? 'bg-[#9BD0B3]' : 'bg-[#D1D8D4]'
          }`}
        >
          <span
            className={`inline-block h-5 w-5 transform rounded-full bg-white dark:bg-[#111614] shadow transition-transform ${
              dark ? 'translate-x-6' : 'translate-x-1'
            }`}
          />
        </button>
      </div>

      {/* About Card */}
      <div className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[18px] p-4 sm:p-5 space-y-2">
        <h2 className="font-bold text-lg text-[#141C18] dark:text-[#ECF1EE]">
          Etqen
        </h2>
        <p className="text-xs text-[#68766F] dark:text-[#98A69E]">
          Version 1.0.0
        </p>
        <p className="text-sm text-[#141C18] dark:text-[#ECF1EE]">
          {am
            ? 'የኢትዮጵያ እና የጎርጎርዮሳዊ ቀን አቆጣጠር።'
            : 'Two calendars, one clear view. Built to work offline.'}
        </p>
        <p className="text-xs text-[#68766F] dark:text-[#98A69E] pt-1">
          {am
            ? 'የሃይማኖታዊ በዓላት ቀናት በተለያዩ ዓመታት ሊለያዩ ይችላሉ።'
            : 'Movable religious observances will be added only after their rules are verified.'}
        </p>
      </div>
    </div>
  );
};
