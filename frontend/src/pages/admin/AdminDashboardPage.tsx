import { Link } from 'react-router-dom';
import { Briefcase, Users, Flag, BarChart3 } from 'lucide-react';
import { useAdminAnalyticsQuery } from '@/api/adminApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Spinner, ErrorBox } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

export function AdminDashboardPage() {
  const { data, isFetching, error } = useAdminAnalyticsQuery();

  return (
    <section className="mx-auto max-w-6xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Admin dashboard</h1>

      <div className="grid grid-cols-1 gap-4 md:grid-cols-4" data-testid="admin-dashboard-tiles">
        <Tile to="/admin/jobs" icon={<Briefcase className="h-5 w-5" />} label="Jobs queue" />
        <Tile to="/admin/users" icon={<Users className="h-5 w-5" />} label="Users" />
        <Tile to="/admin/reports" icon={<Flag className="h-5 w-5" />} label="Reports" />
        <Tile to="/admin" icon={<BarChart3 className="h-5 w-5" />} label="Analytics" />
      </div>

      {error && <ErrorBox message={apiErrorMessage(error)} />}
      {isFetching && <Spinner />}

      {data && (
        <div className="mt-8 grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6" data-testid="analytics-counts">
          <Stat label="Total users" value={data.totalUsers} />
          <Stat label="Total jobs" value={data.totalJobs} />
          <Stat label="Active jobs" value={data.activeJobs} />
          <Stat label="Verified employers" value={data.verifiedEmployers} />
          <Stat label="Total applications" value={data.totalApplications} />
          <Stat label="Open reports" value={data.openReports} />
        </div>
      )}

      {data && (
        <div className="mt-6 grid grid-cols-1 gap-4 lg:grid-cols-2">
          <Distribution title="Jobs by status" map={data.jobs} />
          <Distribution title="Applications by status" map={data.applications} />
          <Distribution title="Users by status" map={data.users} />
          <Distribution title="Users by role" map={data.usersByRole} />
        </div>
      )}
    </section>
  );
}

function Tile({ to, icon, label }: { to: string; icon: React.ReactNode; label: string }) {
  return (
    <Link
      to={to}
      className="flex items-center gap-3 rounded-md border border-slate-200 bg-white p-4 hover:border-brand-400 focus-ring transition"
    >
      <span className="rounded-md bg-brand-50 p-2 text-brand-700">{icon}</span>
      <span className="text-sm font-medium text-slate-900">{label}</span>
    </Link>
  );
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-md border border-slate-200 bg-white px-4 py-3">
      <p className="text-xs uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-1 text-xl font-semibold text-slate-900" data-testid={`stat-${label.toLowerCase().replace(/\s+/g, '-')}`}>
        {value.toLocaleString()}
      </p>
    </div>
  );
}

function Distribution({ title, map }: { title: string; map: Record<string, number> }) {
  return (
    <Card>
      <CardHeader>
        <h2 className="text-base font-semibold text-slate-800">{title}</h2>
      </CardHeader>
      <CardBody>
        <ul className="space-y-1">
          {Object.entries(map).map(([k, v]) => (
            <li key={k} className="flex items-center justify-between text-sm text-slate-700">
              <span>{k.replace(/_/g, ' ')}</span>
              <span className="font-medium">{v}</span>
            </li>
          ))}
        </ul>
      </CardBody>
    </Card>
  );
}
