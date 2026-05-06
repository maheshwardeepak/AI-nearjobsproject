import { Link, NavLink } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { MapPin } from 'lucide-react';

import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { tokensCleared } from '@/features/auth/authSlice';

export function Header() {
  const { t } = useTranslation();
  const user = useAppSelector((s) => s.auth.user);
  const dispatch = useAppDispatch();

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm font-medium px-3 py-2 rounded-md focus-ring transition ${
      isActive ? 'text-brand-700' : 'text-slate-700 hover:text-brand-600'
    }`;

  return (
    <header className="border-b border-slate-200 bg-white sticky top-0 z-30">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
        <Link to="/" className="flex items-center gap-2 text-brand-600 font-semibold focus-ring">
          <MapPin className="h-6 w-6" aria-hidden="true" />
          <span>{t('app.title')}</span>
        </Link>
        <nav aria-label="Primary" className="flex items-center gap-1">
          <NavLink to="/" end className={linkClass}>
            {t('nav.browseJobs')}
          </NavLink>
          {user ? (
            <>
              <NavLink to="/dashboard" className={linkClass}>
                {t('nav.dashboard')}
              </NavLink>
              <button
                type="button"
                onClick={() => dispatch(tokensCleared())}
                className="text-sm font-medium px-3 py-2 rounded-md text-slate-700 hover:text-brand-600 focus-ring"
              >
                {t('nav.logout')}
              </button>
            </>
          ) : (
            <NavLink to="/login" className={linkClass}>
              {t('nav.login')}
            </NavLink>
          )}
        </nav>
      </div>
    </header>
  );
}
