import { Link } from 'react-router-dom';
import { Bell } from 'lucide-react';
import { useUnreadCountQuery } from '@/api/notificationsApi';
import { useAppSelector } from '@/app/hooks';

export function NotificationBell() {
  const accessToken = useAppSelector((s) => s.auth.accessToken);
  const { data } = useUnreadCountQuery(undefined, {
    skip: !accessToken,
    pollingInterval: 30_000,
  });
  const count = data?.data?.count ?? 0;
  if (!accessToken) return null;

  return (
    <Link
      to="/notifications"
      aria-label={`Notifications: ${count} unread`}
      className="relative inline-flex h-9 w-9 items-center justify-center rounded-md text-slate-600 hover:text-brand-600 focus-ring"
    >
      <Bell className="h-5 w-5" aria-hidden="true" />
      {count > 0 && (
        <span
          data-testid="notif-bell-badge"
          className="absolute -right-0.5 -top-0.5 inline-flex min-w-[1.1rem] items-center justify-center rounded-full bg-red-600 px-1 text-[10px] font-semibold leading-4 text-white"
        >
          {count > 99 ? '99+' : count}
        </span>
      )}
    </Link>
  );
}
