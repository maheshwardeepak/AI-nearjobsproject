import { useState } from 'react';
import {
  useAdminClaimReportMutation,
  useAdminListReportsQuery,
  useAdminResolveReportMutation,
} from '@/api/adminApi';
import type { ReportStatus } from '@/api/types';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

export function AdminReportsPage() {
  const [status, setStatus] = useState<ReportStatus | ''>('OPEN');
  const [page, setPage] = useState(0);
  const [actionErr, setActionErr] = useState<string | null>(null);

  const { data, isFetching, error } = useAdminListReportsQuery({
    status: status || undefined,
    page,
    size: 20,
  });
  const [claim, { isLoading: claiming }] = useAdminClaimReportMutation();
  const [resolve, { isLoading: resolving }] = useAdminResolveReportMutation();

  const act = async (fn: () => Promise<unknown>) => {
    setActionErr(null);
    try {
      await fn();
    } catch (e) {
      setActionErr(apiErrorMessage(e));
    }
  };

  return (
    <section className="mx-auto max-w-5xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Reports</h1>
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
              setStatus(e.target.value as ReportStatus | '');
              setPage(0);
            }}
            options={[
              { value: '', label: 'All' },
              { value: 'OPEN', label: 'Open' },
              { value: 'REVIEWING', label: 'Reviewing' },
              { value: 'RESOLVED', label: 'Resolved' },
              { value: 'DISMISSED', label: 'Dismissed' },
            ]}
          />
        </CardHeader>
        <CardBody>
          {error && <ErrorBox message={apiErrorMessage(error)} />}
          {isFetching && <Spinner />}
          {!isFetching && (data?.items.length ?? 0) === 0 && <EmptyState title="Nothing in this state." />}
          <ul className="divide-y divide-slate-200" data-testid="admin-reports-list">
            {data?.items.map((r) => (
              <li key={r.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <p className="text-sm font-medium text-slate-900">
                    {r.targetType} · {r.reason}
                  </p>
                  {r.details && <p className="text-xs text-slate-600">{r.details}</p>}
                  <p className="text-[11px] text-slate-400">
                    Submitted {new Date(r.createdAt).toLocaleString()}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <Badge tone={statusTone(r.status)}>{r.status}</Badge>
                  {r.status === 'OPEN' && (
                    <Button
                      size="sm"
                      variant="secondary"
                      isLoading={claiming}
                      onClick={() => act(() => claim(r.id).unwrap())}
                    >
                      Claim
                    </Button>
                  )}
                  {(r.status === 'OPEN' || r.status === 'REVIEWING') && (
                    <>
                      <Button
                        size="sm"
                        isLoading={resolving}
                        onClick={() =>
                          act(() => resolve({ id: r.id, dismiss: false, adminNotes: 'Resolved via UI' }).unwrap())
                        }
                        data-testid={`resolve-${r.id}`}
                      >
                        Resolve
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        isLoading={resolving}
                        onClick={() =>
                          act(() => resolve({ id: r.id, dismiss: true, adminNotes: 'Dismissed via UI' }).unwrap())
                        }
                      >
                        Dismiss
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
