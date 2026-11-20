import React, { useEffect, useState } from 'react';
import {
  ArrowLeftRight,
  CalendarDays,
  Home,
  Languages,
  Settings,
} from 'lucide-react';
import type { Lang } from './lib/ethiopianCalendar';
import { EtqenLogo } from './components/EtqenLogo';
import { TodayView } from './components/TodayView';
import { CalendarView } from './components/CalendarView';
import { ConverterView } from './components/ConverterView';
import { SettingsView } from './components/SettingsView';

type Page = 'TODAY' | 'CALENDAR' | 'CONVERT' | 'SETTINGS';

const STORAGE_LANG_KEY = 'etqen.lang';
const STORAGE_DARK_KEY = 'etqen.dark';

function readInitialLang(): Lang {
  try {
    return window.localStorage.getItem(STORAGE_LANG_KEY) === 'EN' ? 'EN' : 'AM';
  } catch {
    return 'AM';
  }
}

function readInitialDark(): boolean {
  try {
    return window.localStorage.getItem(STORAGE_DARK_KEY) === 'true';
  } catch {
    return false;
  }
}

export function App() {
  const [lang, setLang] = useState<Lang>(readInitialLang);
  const [page, setPage] = useState<Page>('TODAY');
  const [dark, setDark] = useState<boolean>(readInitialDark);

  useEffect(() => {
    const root = document.documentElement;
    if (dark) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    try {
      window.localStorage.setItem(STORAGE_DARK_KEY, String(dark));
    } catch {
      // Ignore storage errors
    }
  }, [dark]);

  const toggleLang = () => {
    const next: Lang = lang === 'AM' ? 'EN' : 'AM';
    setLang(next);
    try {
      window.localStorage.setItem(STORAGE_LANG_KEY, next);
    } catch {
      // Ignore storage errors
    }
  };

  const am = lang === 'AM';

  const navItems: Array<{
    id: Page;
    label: string;
    icon: React.ReactNode;
  }> = [
    {
      id: 'TODAY',
      label: am ? 'ዛሬ' : 'Today',
      icon: <Home className="w-5 h-5" />,
    },
    {
      id: 'CALENDAR',
      label: am ? 'ቀን መቁጠሪያ' : 'Calendar',
      icon: <CalendarDays className="w-5 h-5" />,
    },
    {
      id: 'CONVERT',
      label: am ? 'ቀይር' : 'Convert',
      icon: <ArrowLeftRight className="w-5 h-5" />,
    },
    {
      id: 'SETTINGS',
      label: am ? 'ቅንብሮች' : 'Settings',
      icon: <Settings className="w-5 h-5" />,
    },
  ];

  return (
    <div
      className={`min-h-screen flex flex-col bg-[#F7F8F5] dark:bg-[#111614] text-[#141C18] dark:text-[#ECF1EE] ${
        am ? 'font-amharic' : 'font-english'
      }`}
    >
      {/* Top Bar */}
      <header className="sticky top-0 z-30 bg-[#F7F8F5]/90 dark:bg-[#111614]/90 backdrop-blur-md border-b border-black/5 dark:border-white/10">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 h-14 sm:h-16 flex items-center justify-between gap-8">
          {/* Brand Zone */}
          <div className="flex items-center gap-3 min-w-0 shrink-0">
            <EtqenLogo className="w-8 h-8 rounded-lg shrink-0" />
            <div className="leading-tight">
              <span className="block font-bold text-lg tracking-tight text-[#141C18] dark:text-[#ECF1EE] whitespace-nowrap">
                Etqen
              </span>
              <span className="block text-[11px] text-[#68766F] dark:text-[#98A69E] whitespace-nowrap md:hidden">
                {am ? 'የኢትዮጵያ ቀን መቁጠሪያ' : 'Ethiopian calendar'}
              </span>
            </div>
          </div>

          {/* Desktop Navigation Links */}
          <nav
            aria-label="Primary"
            className="hidden md:flex items-center gap-6 text-sm font-medium"
          >
            {navItems.map((item) => {
              const active = page === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setPage(item.id)}
                  className={`py-1.5 border-b-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'border-[#174B3D] dark:border-[#9BD0B3] text-[#174B3D] dark:text-[#9BD0B3] font-semibold'
                      : 'border-transparent text-[#68766F] dark:text-[#98A69E] hover:text-[#141C18] dark:hover:text-[#ECF1EE]'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          {/* Language Toggle Action */}
          <div className="flex items-center shrink-0">
            <button
              type="button"
              onClick={toggleLang}
              aria-label="Language"
              className="min-h-[44px] px-3 py-1.5 rounded-xl inline-flex items-center gap-2 text-xs font-semibold text-[#174B3D] dark:text-[#9BD0B3] hover:bg-[#DDEDE5]/60 dark:hover:bg-[#1F5E4D]/30 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Languages className="w-4 h-4" />
              <span>{am ? 'EN' : 'አማ'}</span>
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-5xl w-full mx-auto px-4 sm:px-6 py-5 sm:py-8 pb-24 md:pb-10">
        {page === 'TODAY' && <TodayView lang={lang} />}
        {page === 'CALENDAR' && <CalendarView lang={lang} />}
        {page === 'CONVERT' && <ConverterView lang={lang} />}
        {page === 'SETTINGS' && (
          <SettingsView lang={lang} dark={dark} onToggleDark={setDark} />
        )}
      </main>

      {/* Mobile Bottom Navigation Bar */}
      <nav
        aria-label="Mobile navigation"
        className="md:hidden fixed bottom-0 left-0 right-0 z-30 bg-white/95 dark:bg-[#18201D]/95 backdrop-blur-md border-t border-black/5 dark:border-white/10"
      >
        <div className="grid grid-cols-4 h-14">
          {navItems.map((item) => {
            const active = page === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setPage(item.id)}
                className={`flex flex-col items-center justify-center gap-1 min-h-[44px] transition-colors cursor-pointer ${
                  active
                    ? 'text-[#174B3D] dark:text-[#9BD0B3] font-semibold'
                    : 'text-[#68766F] dark:text-[#98A69E]'
                }`}
              >
                {item.icon}
                <span className="text-[11px] whitespace-nowrap">{item.label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}

export default App;
