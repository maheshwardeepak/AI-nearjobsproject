import { useState } from 'react';
import { useParams } from 'react-router-dom';
import {
  useApplicationsForJobQuery,
  useUpdateApplicationStatusMutation,
} from '@/api/applicationsApi';
import type { ApplicationStatus } from '@/api/types';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';

const NEXT_STEPS: Record<ApplicationStatus, ApplicationStatus[]> = {
  SUBMITTED: ['VIEWED', 'SHORTLISTED', 'REJECTED'],
  VIEWED: ['SHORTLISTED', 'REJECTED'],
  SHORTLISTED: ['INTERVIEW_SCHEDULED', 'REJECTED', 'HIRED'],
  INTERVIEW_SCHEDULED: ['HIRED', 'REJECTED'],
  REJECTED: [],
  HIRED: [],
  WITHDRAWN: [],
};

export function EmployerApplicantsPage() {
  const { jobId = '' } = useParams<{ jobId: string }>();
  const [status, setStatus] = useState<ApplicationStatus | ''>('');
  const [page, setPage] = useState(0);
  const { data, isFetching, error } = useApplicationsForJobQuery({
    jobId,
    status: status || undefined,
    page,
    size: 20,
  });
  const [updateStatus, { isLoading: updating }] = useUpdateApplicationStatusMutation();
  const [actionErr, setActionErr] = useState<string | null>(null);

  const setNext = async (id: string, next: ApplicationStatus) => {
    setActionErr(null);
    try {
      await updateStatus({ id, status: next }).unwrap();
    } catch (e) {
      setActionErr(apiErrorMessage(e));
    }
  };

  return (
    <section className="mx-auto max-w-5xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Applicants</h1>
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
            <EmptyState title="No applicants in this state." />
          )}
          <ul className="divide-y divide-slate-200" data-testid="applicants-list">
            {data?.items.map((a) => (
              <li key={a.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="min-w-0">
                  <p className="text-sm font-medium text-slate-900">{a.jobTitle}</p>
                  <p className="text-xs text-slate-500">
                    Applicant {a.jobseekerId?.slice(0, 8)} · Applied{' '}
                    {new Date(a.appliedAt).toLocaleString()}
                  </p>
                  {a.expectedSalary != null && (
                    <p className="text-xs text-slate-500">Expects {a.expectedSalary}</p>
                  )}
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <Badge tone={statusTone(a.status)}>{a.status.replace('_', ' ')}</Badge>
                  {NEXT_STEPS[a.status].map((next) => (
                    <Button
                      key={next}
                      size="sm"
                      variant={next === 'REJECTED' ? 'danger' : 'secondary'}
                      isLoading={updating}
                      onClick={() => setNext(a.id, next)}
                      data-testid={`set-${next}-${a.id}`}
                    >
                      {next.replace('_', ' ')}
                    </Button>
                  ))}
                </div>
              </li>
            ))}
          </ul>
        </CardBody>
      </Card>
    </section>
  );
}
