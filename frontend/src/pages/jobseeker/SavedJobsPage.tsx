import { Link } from 'react-router-dom';
import { useListSavedJobsQuery, useUnsaveJobMutation } from '@/api/savedJobsApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';
import { formatSalaryRange } from '@/lib/format';

export function SavedJobsPage() {
  const { data, isFetching, error } = useListSavedJobsQuery({ page: 0, size: 50 });
  const [unsave, { isLoading: unsaving }] = useUnsaveJobMutation();

  return (
    <section className="mx-auto max-w-4xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Saved jobs</h1>
      <Card>
        <CardHeader>
          <h2 className="text-base font-medium text-slate-800">Your bookmarks</h2>
        </CardHeader>
        <CardBody>
          {error && <ErrorBox message={apiErrorMessage(error)} />}
          {isFetching && <Spinner />}
          {!isFetching && (data?.items.length ?? 0) === 0 && (
            <EmptyState title="No saved jobs yet." hint="Bookmarks appear here when you save a job." />
          )}
          <ul className="divide-y divide-slate-200" data-testid="saved-jobs-list">
            {data?.items.map((s) => (
              <li key={s.id} className="flex items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <Link
                    to={s.job ? `/jobs/${s.job.slug}` : '#'}
                    className="text-sm font-medium text-slate-900 hover:text-brand-700 focus-ring"
                  >
                    {s.job?.title}
                  </Link>
                  <p className="text-xs text-slate-500">
                    {s.job?.companyName} · {s.job?.city ?? '—'} ·{' '}
                    {formatSalaryRange(s.job?.salaryMin, s.job?.salaryMax, s.job?.currency ?? 'INR')}
                  </p>
                </div>
                {s.job && (
                  <Button
                    size="sm"
                    variant="secondary"
                    isLoading={unsaving}
                    onClick={() => unsave(s.job!.id)}
                  >
                    Remove
                  </Button>
                )}
              </li>
            ))}
          </ul>
        </CardBody>
      </Card>
    </section>
  );
}
