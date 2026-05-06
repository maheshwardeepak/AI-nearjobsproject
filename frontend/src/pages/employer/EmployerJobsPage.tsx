import { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  useMyJobsQuery,
  usePauseJobMutation,
  usePublishJobMutation,
  useResumeJobMutation,
  useCloseJobMutation,
} from '@/api/jobsApi';
import type { JobStatus } from '@/api/types';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { Button } from '@/components/ui/Button';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

export function EmployerJobsPage() {
  const [status, setStatus] = useState<JobStatus | ''>('');
  const [page, setPage] = useState(0);
  const [actionError, setActionError] = useState<string | null>(null);

  const { data, isFetching, error } = useMyJobsQuery({
    status: status || undefined,
    page,
    size: 20,
  });
  const [publishJob, { isLoading: publishing }] = usePublishJobMutation();
  const [pauseJob, { isLoading: pausing }] = usePauseJobMutation();
  const [resumeJob, { isLoading: resuming }] = useResumeJobMutation();
  const [closeJob, { isLoading: closing }] = useCloseJobMutation();

  const run = async (fn: () => Promise<unknown>) => {
    setActionError(null);
    try {
      await fn();
    } catch (e) {
      setActionError(apiErrorMessage(e));
    }
  };

  return (
    <section className="mx-auto max-w-5xl px-4 py-8">
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-2xl font-semibold text-slate-900">My jobs</h1>
        <Link
          to="/employer/jobs/new"
          className="inline-flex h-10 items-center rounded-md bg-brand-600 px-4 text-sm font-medium text-white hover:bg-brand-700 focus-ring"
        >
          New job
        </Link>
      </div>

      {actionError && (
        <div className="mb-4">
          <ErrorBox message={actionError} />
        </div>
      )}

      <Card>
        <CardHeader>
          <Select
            label="Filter by status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as JobStatus | '');
              setPage(0);
            }}
            options={[
              { value: '', label: 'All' },
              { value: 'DRAFT', label: 'Draft' },
              { value: 'PENDING_REVIEW', label: 'Pending review' },
              { value: 'ACTIVE', label: 'Active' },
              { value: 'PAUSED', label: 'Paused' },
              { value: 'CLOSED', label: 'Closed' },
              { value: 'REJECTED', label: 'Rejected' },
            ]}
          />
        </CardHeader>
        <CardBody>
          {error && <ErrorBox message={apiErrorMessage(error)} />}
          {isFetching && <Spinner />}
          {!isFetching && (data?.items.length ?? 0) === 0 && <EmptyState title="No jobs match this filter." />}
          <ul className="divide-y divide-slate-200" data-testid="employer-jobs-list">
            {data?.items.map((j) => (
              <li key={j.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <Link
                    to={`/employer/jobs/${j.id}`}
                    className="text-sm font-medium text-slate-900 hover:text-brand-700 focus-ring"
                  >
                    {j.title}
                  </Link>
                  <p className="text-xs text-slate-500">
                    {j.applicationCount} applications · {j.viewCount} views
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <Badge tone={statusTone(j.status)}>{j.status.replace('_', ' ')}</Badge>
                  {j.status === 'DRAFT' || j.status === 'PENDING_REVIEW' ? (
                    <Button
                      size="sm"
                      isLoading={publishing}
                      onClick={() => run(() => publishJob(j.id).unwrap())}
                      data-testid={`publish-${j.id}`}
                    >
                      Publish
                    </Button>
                  ) : null}
                  {j.status === 'ACTIVE' && (
                    <Button
                      size="sm"
                      variant="secondary"
                      isLoading={pausing}
                      onClick={() => run(() => pauseJob(j.id).unwrap())}
                    >
                      Pause
                    </Button>
                  )}
                  {j.status === 'PAUSED' && (
                    <Button
                      size="sm"
                      variant="secondary"
                      isLoading={resuming}
                      onClick={() => run(() => resumeJob(j.id).unwrap())}
                    >
                      Resume
                    </Button>
                  )}
                  {j.status !== 'CLOSED' && j.status !== 'REJECTED' && (
                    <Button
                      size="sm"
                      variant="danger"
                      isLoading={closing}
                      onClick={() => run(() => closeJob(j.id).unwrap())}
                    >
                      Close
                    </Button>
                  )}
                  <Link
                    to={`/employer/jobs/${j.id}/applicants`}
                    className="text-sm text-brand-700 hover:underline focus-ring"
                  >
                    Applicants
                  </Link>
                </div>
              </li>
            ))}
          </ul>
        </CardBody>
      </Card>
    </section>
  );
}
