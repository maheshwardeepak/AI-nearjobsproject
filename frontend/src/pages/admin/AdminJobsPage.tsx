import { useState } from 'react';
import {
  useAdminApproveJobMutation,
  useAdminListJobsQuery,
  useAdminRejectJobMutation,
} from '@/api/adminApi';
import type { JobStatus } from '@/api/types';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

export function AdminJobsPage() {
  const [status, setStatus] = useState<JobStatus | ''>('PENDING_REVIEW');
  const [page, setPage] = useState(0);
  const [actionErr, setActionErr] = useState<string | null>(null);

  const { data, isFetching, error } = useAdminListJobsQuery({
    status: status || undefined,
    page,
    size: 20,
  });
  const [approve, { isLoading: approving }] = useAdminApproveJobMutation();
  const [reject, { isLoading: rejecting }] = useAdminRejectJobMutation();

  const decide = async (kind: 'approve' | 'reject', id: string) => {
    setActionErr(null);
    const notes =
      kind === 'reject'
        ? prompt('Reason for rejection (visible to the employer):') ?? undefined
        : undefined;
    try {
      if (kind === 'approve') await approve({ id, moderationNotes: notes }).unwrap();
      else await reject({ id, moderationNotes: notes }).unwrap();
    } catch (e) {
      setActionErr(apiErrorMessage(e));
    }
  };

  return (
    <section className="mx-auto max-w-6xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Jobs queue</h1>
      {actionErr && (
        <div className="mb-3">
          <ErrorBox message={actionErr} />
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
              { value: 'PENDING_REVIEW', label: 'Pending review' },
              { value: 'ACTIVE', label: 'Active' },
              { value: 'PAUSED', label: 'Paused' },
              { value: 'CLOSED', label: 'Closed' },
              { value: 'REJECTED', label: 'Rejected' },
              { value: 'DRAFT', label: 'Draft' },
            ]}
          />
        </CardHeader>
        <CardBody>
          {error && <ErrorBox message={apiErrorMessage(error)} />}
          {isFetching && <Spinner />}
          {!isFetching && (data?.items.length ?? 0) === 0 && <EmptyState title="No jobs in this state." />}
          <ul className="divide-y divide-slate-200" data-testid="admin-jobs-list">
            {data?.items.map((j) => (
              <li key={j.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <p className="text-sm font-medium text-slate-900">{j.title}</p>
                  <p className="text-xs text-slate-500">
                    {j.companyName ?? 'Unknown employer'} · {j.city ?? '—'}
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <Badge tone={statusTone(j.status)}>{j.status.replace('_', ' ')}</Badge>
                  {j.status === 'PENDING_REVIEW' && (
                    <>
                      <Button
                        size="sm"
                        isLoading={approving}
                        onClick={() => decide('approve', j.id)}
                        data-testid={`approve-${j.id}`}
                      >
                        Approve
                      </Button>
                      <Button
                        size="sm"
                        variant="danger"
                        isLoading={rejecting}
                        onClick={() => decide('reject', j.id)}
                        data-testid={`reject-${j.id}`}
                      >
                        Reject
                      </Button>
                    </>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </CardBody>
      </Card>
    </section>
  );
}
