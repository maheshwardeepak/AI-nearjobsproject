import {
  useListNotificationsQuery,
  useMarkAllReadMutation,
  useMarkReadMutation,
} from '@/api/notificationsApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';
import { Badge } from '@/components/ui/Badge';

export function NotificationsPage() {
  const { data, isFetching, error } = useListNotificationsQuery({ page: 0, size: 50 });
  const [markRead] = useMarkReadMutation();
  const [markAllRead, { isLoading: marking }] = useMarkAllReadMutation();

  return (
    <section className="mx-auto max-w-3xl px-4 py-8">
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-2xl font-semibold text-slate-900">Notifications</h1>
        <Button
          variant="secondary"
          onClick={() => markAllRead()}
          isLoading={marking}
          data-testid="mark-all-read"
        >
          Mark all read
        </Button>
      </div>

      {error && <ErrorBox message={apiErrorMessage(error)} />}
      {isFetching && <Spinner />}

      <Card>
        <CardHeader>
          <h2 className="text-base font-medium text-slate-800">Recent</h2>
        </CardHeader>
        <CardBody>
          {!isFetching && (data?.items.length ?? 0) === 0 && (
            <EmptyState title="You're all caught up." />
          )}
          <ul className="divide-y divide-slate-200" data-testid="notifications-list">
            {data?.items.map((n) => (
              <li key={n.id} className="flex items-start justify-between gap-3 py-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{n.title}</p>
                  {n.body && <p className="text-xs text-slate-600">{n.body}</p>}
                  <p className="mt-0.5 text-[11px] text-slate-400">
                    {new Date(n.createdAt).toLocaleString()} · {n.channel}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  {!n.readAt && <Badge tone="blue">New</Badge>}
                  {!n.readAt && (
                    <Button size="sm" variant="ghost" onClick={() => markRead(n.id)}>
                      Mark read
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
