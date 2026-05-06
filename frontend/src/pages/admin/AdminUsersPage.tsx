import { useState } from 'react';
import {
  useAdminListUsersQuery,
  useAdminReactivateUserMutation,
  useAdminSuspendUserMutation,
} from '@/api/adminApi';
import type { Role, UserStatus } from '@/api/types';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { Button } from '@/components/ui/Button';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

export function AdminUsersPage() {
  const [role, setRole] = useState<Role | ''>('');
  const [status, setStatus] = useState<UserStatus | ''>('');
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);

  const { data, isFetching, error } = useAdminListUsersQuery({
    role: role || undefined,
    status: status || undefined,
    q: q || undefined,
    page,
    size: 20,
  });
  const [suspend, { isLoading: suspending }] = useAdminSuspendUserMutation();
  const [reactivate, { isLoading: reactivating }] = useAdminReactivateUserMutation();
  const [actionErr, setActionErr] = useState<string | null>(null);

  const act = async (fn: () => Promise<unknown>) => {
    setActionErr(null);
    try {
      await fn();
    } catch (e) {
      setActionErr(apiErrorMessage(e));
    }
  };

  return (
    <section className="mx-auto max-w-6xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Users</h1>
      {actionErr && (
        <div className="mb-3">
          <ErrorBox message={actionErr} />
        </div>
      )}
      <Card>
        <CardHeader>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setPage(0);
            }}
            className="grid grid-cols-1 gap-3 sm:grid-cols-3"
          >
            <Input label="Search" value={q} onChange={(e) => setQ(e.target.value)} placeholder="name / phone / email" />
            <Select
              label="Role"
              value={role}
              onChange={(e) => setRole(e.target.value as Role | '')}
              options={[
                { value: '', label: 'Any' },
                { value: 'JOBSEEKER', label: 'Jobseeker' },
                { value: 'EMPLOYER', label: 'Employer' },
                { value: 'ADMIN', label: 'Admin' },
              ]}
            />
            <Select
              label="Status"
              value={status}
              onChange={(e) => setStatus(e.target.value as UserStatus | '')}
              options={[
                { value: '', label: 'Any' },
                { value: 'ACTIVE', label: 'Active' },
                { value: 'SUSPENDED', label: 'Suspended' },
                { value: 'DELETED', label: 'Deleted' },
              ]}
            />
          </form>
        </CardHeader>
        <CardBody>
          {error && <ErrorBox message={apiErrorMessage(error)} />}
          {isFetching && <Spinner />}
          {!isFetching && (data?.items.length ?? 0) === 0 && <EmptyState title="No users match." />}
          <ul className="divide-y divide-slate-200" data-testid="admin-users-list">
            {data?.items.map((u) => (
              <li key={u.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <p className="text-sm font-medium text-slate-900">
                    {u.fullName ?? 'Unnamed user'}
                  </p>
                  <p className="text-xs text-slate-500">
                    {u.email ?? '—'} · {u.phone ?? '—'}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <Badge tone="purple">{u.role}</Badge>
                  <Badge tone={statusTone(u.status)}>{u.status}</Badge>
                  {u.status === 'ACTIVE' && (
                    <Button
                      size="sm"
                      variant="danger"
                      isLoading={suspending}
                      onClick={() => act(() => suspend({ id: u.id }).unwrap())}
                      data-testid={`suspend-${u.id}`}
                    >
                      Suspend
                    </Button>
                  )}
                  {u.status === 'SUSPENDED' && (
                    <Button
                      size="sm"
                      isLoading={reactivating}
                      onClick={() => act(() => reactivate({ id: u.id }).unwrap())}
                    >
                      Reactivate
                    </Button>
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
