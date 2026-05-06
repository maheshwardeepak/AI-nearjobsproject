import { useState } from 'react';
import { useMyApplicationsQuery, useWithdrawApplicationMutation } from '@/api/applicationsApi';
import type { ApplicationStatus } from '@/api/types';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

export function JobseekerApplicationsPage() {
  const [status, setStatus] = useState<ApplicationStatus | ''>('');
  const [page, setPage] = useState(0);
  const { data, isFetching, error } = useMyApplicationsQuery({
    status: status || undefined,
    page,
    size: 20,
  });
  const [withdraw, { isLoading: withdrawing }] = useWithdrawApplicationMutation();

  return (
    <section className="mx-auto max-w-4xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">My applications</h1>
      <Card>
        <CardHeader className="flex items-center justify-between">
          <Select
            label="Filter by status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as ApplicationStatus | '');
              setPage(0);
            }}
            options={[
              { value: '', label: 'All' },
              { value: 'SUBMITTED', label: 'Submitted' },
              { value: 'VIEWED', label: 'Viewed' },
              { value: 'SHORTLISTED', label: 'Shortlisted' },
              { value: 'INTERVIEW_SCHEDULED', label: 'Interview scheduled' },
              { value: 'HIRED', label: 'Hired' },
              { value: 'REJECTED', label: 'Rejected' },
              { value: 'WITHDRAWN', label: 'Withdrawn' },
            ]}
          />
        </CardHeader>
        <CardBody>
          {error && <ErrorBox message={apiErrorMessage(error)} />}
          {isFetching && <Spinner />}
          {!isFetching && (data?.items.length ?? 0) === 0 && (
            <EmptyState title="No applications match." />
          )}
          <ul className="divide-y divide-slate-200" data-testid="applications-table">
            {data?.items.map((a) => {
              const terminal = ['HIRED', 'REJECTED', 'WITHDRAWN'].includes(a.status);
              return (
                <li key={a.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                  <div>
                    <p className="text-sm font-medium text-slate-900">{a.jobTitle}</p>
                    <p className="text-xs text-slate-500">
                      Applied {new Date(a.appliedAt).toLocaleString()}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge tone={statusTone(a.status)}>{a.status.replace('_', ' ')}</Badge>
                    {!terminal && (
                      <Button
                        size="sm"
                        variant="secondary"
                        onClick={() => withdraw(a.id)}
                        isLoading={withdrawing}
                      >
                        Withdraw
                      </Button>
                    )}
                  </div>
                </li>
              );
            })}
          </ul>
          {data && data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between">
              <Button variant="secondary" disabled={!data.hasPrev} onClick={() => setPage((p) => Math.max(0, p - 1))}>
                Previous
              </Button>
              <span className="text-sm text-slate-600">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="secondary" disabled={!data.hasNext} onClick={() => setPage((p) => p + 1)}>
                Next
              </Button>
            </div>
          )}
        </CardBody>
      </Card>
    </section>
  );
}
