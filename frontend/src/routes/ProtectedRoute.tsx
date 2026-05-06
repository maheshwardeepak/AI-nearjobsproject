import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';

import { useAppSelector } from '@/app/hooks';
import type { Role } from '@/features/auth/authSlice';

interface Props {
  children: ReactNode;
  /** Optional role allow-list. When provided, the principal's role must be in this list. */
  roles?: Role[];
}

/**
 * Route guard that redirects unauthenticated users to /login (preserving the
 * intended path) and forbidden roles to /. Use it to wrap dashboard / admin /
 * employer-only pages.
 */
export function ProtectedRoute({ children, roles }: Props) {
  const { user, accessToken } = useAppSelector((s) => s.auth);
  const location = useLocation();

  if (!accessToken || !user) {
    return <Navigate to="/login" state={{ redirectTo: location.pathname }} replace />;
  }
  if (roles && roles.length > 0 && !roles.includes(user.role)) {
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
}
