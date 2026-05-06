import { Navigate } from 'react-router-dom';
import { useAppSelector } from '@/app/hooks';
import { dashboardPathFor } from '@/routes/dashboardPath';

/**
 * Generic dashboard entry point. Redirects to the role-specific dashboard so
 * external bookmarks like {@code /dashboard} keep working regardless of role.
 * The router itself routes {@code /dashboard} to {@link JobseekerDashboardPage}
 * for jobseekers; this component is kept as a fallback for any other role
 * landing on the path.
 */
export function DashboardPage() {
  const user = useAppSelector((s) => s.auth.user);
  return <Navigate to={dashboardPathFor(user?.role)} replace />;
}
