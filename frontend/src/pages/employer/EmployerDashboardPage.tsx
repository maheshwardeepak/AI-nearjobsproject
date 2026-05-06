import { Link } from 'react-router-dom';
import { Briefcase, FileText, User } from 'lucide-react';
import { useMyJobsQuery } from '@/api/jobsApi';
import { useEmployerInboxQuery } from '@/api/applicationsApi';
import { useGetMyEmployerProfileQuery } from '@/api/profilesApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Spinner } from '@/components/ui/Spinner';

export function EmployerDashboardPage() {
  const { data: profile } = useGetMyEmployerProfileQuery();
  const { data: jobs, isFetching: jobsLoading } = useMyJobsQuery({ page: 0, size: 5 });
  const { data: inbox, isFetching: inboxLoading } = useEmployerInboxQuery({ page: 0, size: 5 });

  return (
    <section className="mx-auto max-w-5xl px-4 py-8">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">
            {profile?.companyName ?? 'Employer dashboard'}
          </h1>
          <p className="text-sm text-slate-600">Manage jobs, applications and your company profile.</p>
        </div>
        {profile && (
          <Badge tone={profile.verified ? 'green' : 'amber'}>
            {profile.verified ? 'Verified' : 'Pending verification'}
          </Badge>
        )}
      </div>

      <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
        <Tile to="/employer/jobs/new" icon={<Briefcase className="h-5 w-5" />} label="Post a new job" />
        <Tile to="/employer/jobs" icon={<FileText className="h-5 w-5" />} label="My jobs" />
        <Tile to="/employer/profile" icon={<User className="h-5 w-5" />} label="Company profile" />
      </div>

      <div className="mt-8 grid grid-cols-1 gap-6 md:grid-cols-2">
        <Card>
          <CardHeader>
            <h2 className="text-base font-semibold text-slate-800">Recent jobs</h2>
          </CardHeader>
          <CardBody>
            {jobsLoading && <Spinner />}
            <ul className="divide-y divide-slate-200" data-testid="my-jobs-summary">
              {jobs?.items.map((j) => (
                <li key={j.id} className="flex items-center justify-between py-3">
                  <div>
                    <Link
                      to={`/employer/jobs/${j.id}`}
                      className="text-sm font-medium text-slate-900 hover:text-brand-700 focus-ring"
                    >
                      {j.title}
                    </Link>
                    <p className="text-xs text-slate-500">{j.applicationCount} applications</p>
                  </div>
                  <Badge tone={statusTone(j.status)}>{j.status.replace('_', ' ')}</Badge>
                </li>
              ))}
            </ul>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="text-base font-semibold text-slate-800">Recent applications</h2>
          </CardHeader>
          <CardBody>
            {inboxLoading && <Spinner />}
            <ul className="divide-y divide-slate-200">
              {inbox?.items.map((a) => (
                <li key={a.id} className="flex items-center justify-between py-3">
                  <div>
                    <p className="text-sm font-medium text-slate-900">{a.jobTitle}</p>
                    <p className="text-xs text-slate-500">
                      {new Date(a.appliedAt).toLocaleDateString()}
                    </p>
                  </div>
                  <Badge tone={statusTone(a.status)}>{a.status.replace('_', ' ')}</Badge>
                </li>
              ))}
            </ul>
          </CardBody>
        </Card>
      </div>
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
