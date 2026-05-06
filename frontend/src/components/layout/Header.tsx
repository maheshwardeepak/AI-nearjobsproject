import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { MapPin } from 'lucide-react';

import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { tokensCleared } from '@/features/auth/authSlice';
import { NotificationBell } from '@/components/notifications/NotificationBell';
import { dashboardPathFor } from '@/routes/dashboardPath';

export function Header() {
  const { t } = useTranslation();
  const user = useAppSelector((s) => s.auth.user);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm font-medium px-3 py-2 rounded-md focus-ring transition ${
      isActive ? 'text-brand-700' : 'text-slate-700 hover:text-brand-600'
    }`;

  return (
    <header className="border-b border-slate-200 bg-white sticky top-0 z-30">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
        <Link to="/" className="flex items-center gap-2 text-brand-600 font-semibold focus-ring">
          <MapPin className="h-6 w-6" aria-hidden="true" />
          <span>{t('app.title')}</span>
        </Link>
        <nav aria-label="Primary" className="flex items-center gap-1">
          <NavLink to="/jobs" className={linkClass}>
            {t('nav.browseJobs')}
          </NavLink>
          {user?.role === 'EMPLOYER' && (
            <NavLink to="/employer/jobs/new" className={linkClass}>
              {t('nav.postJob')}
            </NavLink>
          )}
          {user ? (
            <>
              <NavLink to={dashboardPathFor(user.role)} className={linkClass} data-testid="dashboard-link">
                {t('nav.dashboard')}
              </NavLink>
              <NotificationBell />
              <button
                type="button"
                onClick={() => {
                  dispatch(tokensCleared());
                  navigate('/');
                }}
                className="text-sm font-medium px-3 py-2 rounded-md text-slate-700 hover:text-brand-600 focus-ring"
                data-testid="logout-btn"
              >
                {t('nav.logout')}
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={linkClass} data-testid="nav-login">
                {t('nav.login')}
              </NavLink>
              <NavLink to="/register" className={linkClass}>
                {t('nav.register')}
              </NavLink>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
