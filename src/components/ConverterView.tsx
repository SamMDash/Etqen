import React, { useState } from 'react';
import {
  createEtDate,
  ethiopicToDate,
  formatEtDate,
  formatGregorianDate,
  gregorianToJdn,
  jdnToEthiopic,
  type Lang,
  parseGregorianIsoDate,
} from '../lib/ethiopianCalendar';

interface ConverterViewProps {
  lang: Lang;
}

export const ConverterView: React.FC<ConverterViewProps> = ({ lang }) => {
  const am = lang === 'AM';

  // Ethiopian -> Gregorian state
  const [etYear, setEtYear] = useState('2019');
  const [etMonth, setEtMonth] = useState('1');
  const [etDay, setEtDay] = useState('1');
  const [gregResult, setGregResult] = useState('');
  const [etError, setEtError] = useState('');

  // Gregorian -> Ethiopian state
  const [gregInput, setGregInput] = useState('2026-09-11');
  const [etResult, setEtResult] = useState('');
  const [gregError, setGregError] = useState('');

  const handleDigits = (value: string) => value.replace(/\D/g, '').slice(0, 4);

  const convertToGregorian = (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const y = Number.parseInt(etYear, 10);
      const m = Number.parseInt(etMonth, 10);
      const d = Number.parseInt(etDay, 10);
      const etDate = createEtDate(y, m, d);
      const dateObj = ethiopicToDate(etDate);
      setGregResult(formatGregorianDate(dateObj, lang));
      setEtError('');
    } catch {
      setGregResult('');
      setEtError(am ? 'ትክክለኛ ቀን ያስገቡ' : 'Enter a valid Ethiopian date');
    }
  };

  const convertToEthiopian = (e: React.FormEvent) => {
    e.preventDefault();
    const parsed = parseGregorianIsoDate(gregInput);
    if (!parsed) {
      setEtResult('');
      setGregError(
        am ? 'ቀኑን YYYY-MM-DD ቅርጽ ያስገቡ' : 'Enter a valid YYYY-MM-DD date'
      );
      return;
    }
    const jdn = gregorianToJdn(parsed.year, parsed.month, parsed.day);
    const et = jdnToEthiopic(jdn);
    setEtResult(formatEtDate(et, lang));
    setGregError('');
  };

  return (
    <div className="space-y-5">
      <h1 className="text-2xl font-bold text-[#141C18] dark:text-[#ECF1EE]">
        {am ? 'የቀን መቀየሪያ' : 'Date converter'}
      </h1>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-5 items-start">
        {/* Ethiopian -> Gregorian */}
        <form
          onSubmit={convertToGregorian}
          className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[24px] p-5 sm:p-6 space-y-4"
        >
          <h2 className="text-base font-semibold text-[#174B3D] dark:text-[#9BD0B3]">
            {am ? 'ኢትዮጵያ → ጎርጎርዮሳዊ' : 'Ethiopian → Gregorian'}
          </h2>

          <div className="grid grid-cols-3 gap-2.5">
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#68766F] dark:text-[#98A69E]">
                {am ? 'ዓመት' : 'Year'}
              </span>
              <input
                type="text"
                inputMode="numeric"
                value={etYear}
                onChange={(e) => setEtYear(handleDigits(e.target.value))}
                className="w-full min-h-[44px] px-3 rounded-xl border border-black/15 dark:border-white/15 bg-transparent text-[#141C18] dark:text-[#ECF1EE] tabular-nums focus:outline-none focus:ring-2 focus:ring-[#174B3D] dark:focus:ring-[#9BD0B3]"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#68766F] dark:text-[#98A69E]">
                {am ? 'ወር' : 'Month'}
              </span>
              <input
                type="text"
                inputMode="numeric"
                value={etMonth}
                onChange={(e) => setEtMonth(handleDigits(e.target.value))}
                className="w-full min-h-[44px] px-3 rounded-xl border border-black/15 dark:border-white/15 bg-transparent text-[#141C18] dark:text-[#ECF1EE] tabular-nums focus:outline-none focus:ring-2 focus:ring-[#174B3D] dark:focus:ring-[#9BD0B3]"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#68766F] dark:text-[#98A69E]">
                {am ? 'ቀን' : 'Day'}
              </span>
              <input
                type="text"
                inputMode="numeric"
                value={etDay}
                onChange={(e) => setEtDay(handleDigits(e.target.value))}
                className="w-full min-h-[44px] px-3 rounded-xl border border-black/15 dark:border-white/15 bg-transparent text-[#141C18] dark:text-[#ECF1EE] tabular-nums focus:outline-none focus:ring-2 focus:ring-[#174B3D] dark:focus:ring-[#9BD0B3]"
              />
            </label>
          </div>

          <button
            type="submit"
            className="w-full min-h-[44px] px-4 py-2.5 rounded-xl bg-[#174B3D] hover:bg-[#123c31] text-white font-semibold text-sm transition-colors cursor-pointer"
          >
            {am ? 'ወደ ጎርጎርዮሳዊ ቀይር' : 'Convert to Gregorian'}
          </button>

          {etError && (
            <p className="text-sm text-red-700 dark:text-red-400" role="alert">
              {etError}
            </p>
          )}

          {gregResult && (
            <div className="bg-[#DDEDE5] dark:bg-[#1D332B] rounded-2xl p-4 space-y-1">
              <p className="text-xs font-medium text-[#174B3D] dark:text-[#B8D9C6]">
                {am ? 'የጎርጎርዮሳዊ ቀን' : 'Gregorian date'}
              </p>
              <p className="text-lg font-bold text-[#174B3D] dark:text-[#ECF1EE]">
                {gregResult}
              </p>
            </div>
          )}
        </form>

        {/* Gregorian -> Ethiopian */}
        <form
          onSubmit={convertToEthiopian}
          className="bg-white dark:bg-[#18201D] border border-black/5 dark:border-white/10 rounded-[24px] p-5 sm:p-6 space-y-4"
        >
          <h2 className="text-base font-semibold text-[#174B3D] dark:text-[#9BD0B3]">
            {am ? 'ጎርጎርዮሳዊ → ኢትዮጵያ' : 'Gregorian → Ethiopian'}
          </h2>

          <label className="block space-y-1">
            <span className="text-xs font-medium text-[#68766F] dark:text-[#98A69E]">
              YYYY-MM-DD
            </span>
            <input
              type="text"
              value={gregInput}
              placeholder="2026-09-11"
              onChange={(e) => setGregInput(e.target.value)}
              className="w-full min-h-[44px] px-3 rounded-xl border border-black/15 dark:border-white/15 bg-transparent text-[#141C18] dark:text-[#ECF1EE] tabular-nums focus:outline-none focus:ring-2 focus:ring-[#174B3D] dark:focus:ring-[#9BD0B3]"
            />
          </label>

          <button
            type="submit"
            className="w-full min-h-[44px] px-4 py-2.5 rounded-xl bg-[#174B3D] hover:bg-[#123c31] text-white font-semibold text-sm transition-colors cursor-pointer"
          >
            {am ? 'ወደ ኢትዮጵያ ቀይር' : 'Convert to Ethiopian'}
          </button>

          {gregError && (
            <p className="text-sm text-red-700 dark:text-red-400" role="alert">
              {gregError}
            </p>
          )}

          {etResult && (
            <div className="bg-[#DDEDE5] dark:bg-[#1D332B] rounded-2xl p-4 space-y-1">
              <p className="text-xs font-medium text-[#174B3D] dark:text-[#B8D9C6]">
                {am ? 'የኢትዮጵያ ቀን' : 'Ethiopian date'}
              </p>
              <p className="text-lg font-bold text-[#174B3D] dark:text-[#ECF1EE] tabular-nums">
                {etResult}
              </p>
            </div>
          )}
        </form>
      </div>
    </div>
  );
};
