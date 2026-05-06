import { Link } from 'react-router-dom';
import { Briefcase, Bookmark, User } from 'lucide-react';
import { useMyApplicationsQuery } from '@/api/applicationsApi';
import { useListSavedJobsQuery } from '@/api/savedJobsApi';
import { useAppSelector } from '@/app/hooks';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Spinner, EmptyState } from '@/components/ui/Spinner';

export function JobseekerDashboardPage() {
  const user = useAppSelector((s) => s.auth.user);
  const { data: apps, isFetching: appsLoading } = useMyApplicationsQuery({ page: 0, size: 5 });
  const { data: saved, isFetching: savedLoading } = useListSavedJobsQuery({ page: 0, size: 5 });

  return (
    <section className="mx-auto max-w-5xl px-4 py-8">
      <h1 className="text-2xl font-semibold text-slate-900">
        Welcome{user?.fullName ? `, ${user.fullName.split(' ')[0]}` : ''}
      </h1>
      <p className="mt-1 text-sm text-slate-600">Your applications, saved jobs and profile in one place.</p>

      <div className="mt-6 grid grid-cols-1 gap-4 md:grid-cols-3">
        <NavTile to="/jobs" icon={<Briefcase className="h-5 w-5" />} label="Browse jobs" hint="Find work near you" />
        <NavTile
          to="/jobseeker/saved"
          icon={<Bookmark className="h-5 w-5" />}
          label="Saved jobs"
          hint="Your bookmarks"
        />
        <NavTile
          to="/jobseeker/profile"
          icon={<User className="h-5 w-5" />}
          label="Edit profile"
          hint="Headline, skills, location"
        />
      </div>

      <Card className="mt-8">
        <CardHeader>
          <h2 className="text-base font-semibold text-slate-800">Recent applications</h2>
        </CardHeader>
        <CardBody>
          {appsLoading && <Spinner />}
          {!appsLoading && (apps?.items.length ?? 0) === 0 && (
            <EmptyState title="No applications yet." hint="Apply to your first job to get started." />
          )}
          <ul className="divide-y divide-slate-200" data-testid="applications-list">
            {apps?.items.map((a) => (
              <li key={a.id} className="flex items-center justify-between py-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{a.jobTitle}</p>
                  <p className="text-xs text-slate-500">
                    Applied {new Date(a.appliedAt).toLocaleDateString()}
                  </p>
                </div>
                <Badge tone={statusTone(a.status)}>{a.status.replace('_', ' ')}</Badge>
              </li>
            ))}
          </ul>
        </CardBody>
      </Card>

      <Card className="mt-6">
        <CardHeader>
          <h2 className="text-base font-semibold text-slate-800">Saved jobs</h2>
        </CardHeader>
        <CardBody>
          {savedLoading && <Spinner />}
          {!savedLoading && (saved?.items.length ?? 0) === 0 && (
            <EmptyState title="No saved jobs." hint="Save listings as you browse to revisit them." />
          )}
          <ul className="divide-y divide-slate-200">
            {saved?.items.map((s) => (
              <li key={s.id} className="flex items-center justify-between py-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{s.job?.title}</p>
                  <p className="text-xs text-slate-500">{s.job?.companyName}</p>
                </div>
                {s.job && (
                  <Link to={`/jobs/${s.job.slug}`} className="text-sm text-brand-700 hover:underline focus-ring">
                    View
                  </Link>
                )}
              </li>
            ))}
          </ul>
        </CardBody>
      </Card>
    </section>
  );
}

function NavTile({
  to,
  icon,
  label,
  hint,
}: {
  to: string;
  icon: React.ReactNode;
  label: string;
  hint: string;
}) {
  return (
    <Link
      to={to}
      className="flex items-center gap-3 rounded-md border border-slate-200 bg-white p-4 hover:border-brand-400 focus-ring transition"
    >
      <span className="rounded-md bg-brand-50 p-2 text-brand-700">{icon}</span>
      <span className="flex flex-col">
        <span className="text-sm font-medium text-slate-900">{label}</span>
        <span className="text-xs text-slate-500">{hint}</span>
      </span>
    </Link>
  );
}
