import { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { MapPin, Briefcase, Wallet, Users } from 'lucide-react';

import { useJobBySlugQuery } from '@/api/jobsApi';
import { useApplyMutation } from '@/api/applicationsApi';
import { useSaveJobMutation, useUnsaveJobMutation, useListSavedJobsQuery } from '@/api/savedJobsApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Textarea } from '@/components/ui/Textarea';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Spinner, ErrorBox } from '@/components/ui/Spinner';
import { applyFormSchema } from '@/lib/validators';
import { apiErrorMessage } from '@/lib/apiError';
import { formatDistance, formatSalaryRange } from '@/lib/format';
import { useAppSelector } from '@/app/hooks';

interface ApplyValues {
  coverLetter?: string;
  expectedSalary?: number;
}

export function JobDetailsPage() {
  const { slug = '' } = useParams<{ slug: string }>();
  const navigate = useNavigate();
  const user = useAppSelector((s) => s.auth.user);
  const { data: job, isFetching, error } = useJobBySlugQuery(slug);
  const [apply, { isLoading: applying }] = useApplyMutation();
  const [saveJob, { isLoading: saving }] = useSaveJobMutation();
  const [unsaveJob, { isLoading: unsaving }] = useUnsaveJobMutation();
  const { data: saved } = useListSavedJobsQuery(undefined, { skip: !user || user.role !== 'JOBSEEKER' });

  const [feedback, setFeedback] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);
  const form = useForm<ApplyValues>({ resolver: zodResolver(applyFormSchema) });

  if (isFetching) return <Spinner />;
  if (error) return <ErrorBox message={apiErrorMessage(error)} />;
  if (!job) return null;

  const isSaved = saved?.items?.some((s) => s.job?.id === job.id) ?? false;
  const isJobseeker = user?.role === 'JOBSEEKER';

  const onApply = form.handleSubmit(async (values) => {
    if (!user) {
      navigate('/login', { state: { redirectTo: `/jobs/${slug}` } });
      return;
    }
    setFeedback(null);
    try {
      await apply({
        jobId: job.id,
        body: {
          coverLetter: values.coverLetter,
          expectedSalary: values.expectedSalary,
        },
      }).unwrap();
      setFeedback({ kind: 'ok', text: 'Application submitted successfully.' });
      form.reset();
    } catch (e) {
      setFeedback({ kind: 'err', text: apiErrorMessage(e, 'Could not submit application') });
    }
  });

  const toggleSave = async () => {
    if (!user) {
      navigate('/login', { state: { redirectTo: `/jobs/${slug}` } });
      return;
    }
    try {
      if (isSaved) await unsaveJob(job.id).unwrap();
      else await saveJob(job.id).unwrap();
    } catch (e) {
      setFeedback({ kind: 'err', text: apiErrorMessage(e, 'Could not update saved jobs') });
    }
  };

  return (
    <section className="mx-auto max-w-4xl px-4 py-8">
      <Link to="/jobs" className="text-sm text-brand-600 hover:underline focus-ring">
        ← Back to results
      </Link>

      <header className="mt-3 flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">{job.title}</h1>
          <p className="text-sm text-slate-600">{job.companyName}</p>
        </div>
        <Badge tone={statusTone(job.status)}>{job.status}</Badge>
      </header>

      <div className="mt-3 flex flex-wrap gap-x-4 gap-y-2 text-sm text-slate-600">
        {job.city && (
          <span className="inline-flex items-center gap-1">
            <MapPin className="h-4 w-4" aria-hidden="true" />
            {job.city}
          </span>
        )}
        <span className="inline-flex items-center gap-1">
          <Briefcase className="h-4 w-4" aria-hidden="true" />
          {job.workMode} · {job.jobType.replace('_', ' ')}
        </span>
        {(job.salaryMin != null || job.salaryMax != null) && (
          <span className="inline-flex items-center gap-1">
            <Wallet className="h-4 w-4" aria-hidden="true" />
            {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)} ({job.salaryPeriod.toLowerCase()})
          </span>
        )}
        <span className="inline-flex items-center gap-1">
          <Users className="h-4 w-4" aria-hidden="true" />
          {job.vacancies} vacancy{job.vacancies > 1 ? 'ies' : ''}
        </span>
        {job.distanceMeters != null && (
          <span className="text-emerald-700">{formatDistance(job.distanceMeters)} from you</span>
        )}
      </div>

      <Card className="mt-6">
        <CardBody className="prose prose-slate max-w-none whitespace-pre-line">
          <h2 className="mb-2 text-base font-semibold">About the role</h2>
          <p className="m-0 text-sm text-slate-700">{job.description}</p>
          {job.responsibilities && (
            <>
              <h3 className="mt-4 text-base font-semibold">Responsibilities</h3>
              <p className="m-0 text-sm text-slate-700">{job.responsibilities}</p>
            </>
          )}
          {job.requirements && (
            <>
              <h3 className="mt-4 text-base font-semibold">Requirements</h3>
              <p className="m-0 text-sm text-slate-700">{job.requirements}</p>
            </>
          )}
          {job.skillsRequired.length > 0 && (
            <div className="mt-4 flex flex-wrap gap-2">
              {job.skillsRequired.map((s) => (
                <Badge key={s} tone="blue">
                  {s}
                </Badge>
              ))}
            </div>
          )}
        </CardBody>
      </Card>

      {isJobseeker && job.status === 'ACTIVE' && (
        <Card className="mt-6">
          <CardHeader>
            <div className="flex items-center justify-between">
              <h2 className="text-base font-medium text-slate-800">Apply for this role</h2>
              <Button
                type="button"
                variant="secondary"
                onClick={toggleSave}
                isLoading={saving || unsaving}
                data-testid="save-toggle"
              >
                {isSaved ? 'Unsave' : 'Save for later'}
              </Button>
            </div>
          </CardHeader>
          <CardBody>
            {feedback && (
              <div className={`mb-3 rounded-md px-3 py-2 text-sm ${
                feedback.kind === 'ok' ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
              }`} role="status">
                {feedback.text}
              </div>
            )}
            <form onSubmit={onApply} className="flex flex-col gap-3" data-testid="apply-form" noValidate>
              <Textarea
                label="Cover letter (optional)"
                placeholder="Why are you a good fit?"
                rows={5}
                error={form.formState.errors.coverLetter?.message}
                {...form.register('coverLetter')}
              />
              <Input
                label={`Expected salary (${job.currency})`}
                type="number"
                min={0}
                error={form.formState.errors.expectedSalary?.message}
                {...form.register('expectedSalary')}
              />
              <Button type="submit" isLoading={applying} data-testid="apply-submit">
                Submit application
              </Button>
            </form>
          </CardBody>
        </Card>
      )}
    </section>
  );
}
