import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, useParams } from 'react-router-dom';

import {
  useCreateJobMutation,
  useUpdateJobMutation,
  useJobByIdQuery,
} from '@/api/jobsApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Textarea } from '@/components/ui/Textarea';
import { Select } from '@/components/ui/Select';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox } from '@/components/ui/Spinner';
import { jobUpsertSchema } from '@/lib/validators';
import { apiErrorMessage } from '@/lib/apiError';
import type { JobUpsertBody } from '@/api/jobsApi';

interface FormValues {
  title: string;
  description: string;
  responsibilities?: string;
  requirements?: string;
  skills?: string;
  jobType: 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP' | 'GIG' | 'FREELANCE';
  workMode: 'ONSITE' | 'REMOTE' | 'HYBRID';
  experienceMin?: number;
  experienceMax?: number;
  salaryMin?: number;
  salaryMax?: number;
  salaryPeriod: 'HOURLY' | 'DAILY' | 'MONTHLY' | 'YEARLY';
  currency: string;
  latitude: number;
  longitude: number;
  address?: string;
  city?: string;
  vacancies: number;
}

export function JobFormPage() {
  const { id } = useParams<{ id?: string }>();
  const editing = Boolean(id);
  const navigate = useNavigate();

  const { data: existing, isFetching } = useJobByIdQuery(id ?? '', { skip: !editing });
  const [createJob, { isLoading: creating }] = useCreateJobMutation();
  const [updateJob, { isLoading: updating }] = useUpdateJobMutation();

  const [error, setError] = useState<string | null>(null);

  const form = useForm<FormValues>({
    resolver: zodResolver(jobUpsertSchema),
    defaultValues: {
      jobType: 'FULL_TIME',
      workMode: 'ONSITE',
      salaryPeriod: 'MONTHLY',
      currency: 'INR',
      vacancies: 1,
      latitude: 19.076,
      longitude: 72.8777,
    },
  });

  useEffect(() => {
    if (!existing) return;
    form.reset({
      title: existing.title,
      description: existing.description,
      responsibilities: existing.responsibilities,
      requirements: existing.requirements,
      skills: existing.skillsRequired.join(', '),
      jobType: existing.jobType,
      workMode: existing.workMode,
      experienceMin: existing.experienceMin,
      experienceMax: existing.experienceMax,
      salaryMin: existing.salaryMin,
      salaryMax: existing.salaryMax,
      salaryPeriod: existing.salaryPeriod,
      currency: existing.currency,
      latitude: existing.location?.latitude ?? 19.076,
      longitude: existing.location?.longitude ?? 72.8777,
      address: existing.address,
      city: existing.city,
      vacancies: existing.vacancies,
    });
  }, [existing, form]);

  const onSubmit = form.handleSubmit(async (values) => {
    setError(null);
    const body: JobUpsertBody = {
      title: values.title,
      description: values.description,
      responsibilities: values.responsibilities,
      requirements: values.requirements,
      skillsRequired: tokens(values.skills),
      jobType: values.jobType,
      workMode: values.workMode,
      experienceMin: values.experienceMin,
      experienceMax: values.experienceMax,
      salaryMin: values.salaryMin,
      salaryMax: values.salaryMax,
      salaryPeriod: values.salaryPeriod,
      currency: values.currency || 'INR',
      location: { latitude: values.latitude, longitude: values.longitude },
      address: values.address,
      city: values.city,
      vacancies: values.vacancies,
    };
    try {
      if (editing && id) {
        await updateJob({ id, body }).unwrap();
      } else {
        await createJob(body).unwrap();
      }
      navigate('/employer/jobs');
    } catch (e) {
      setError(apiErrorMessage(e, 'Could not save job'));
    }
  });

  if (editing && isFetching) return <Spinner />;

  return (
    <section className="mx-auto max-w-3xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">
        {editing ? 'Edit job' : 'Post a new job'}
      </h1>
      <Card>
        <CardHeader>
          <h2 className="text-base font-medium text-slate-800">Job details</h2>
        </CardHeader>
        <CardBody>
          {error && <div className="mb-3"><ErrorBox message={error} /></div>}
          <form onSubmit={onSubmit} className="grid grid-cols-1 gap-4 sm:grid-cols-2" data-testid="job-form" noValidate>
            <div className="sm:col-span-2">
              <Input label="Title" error={form.formState.errors.title?.message} {...form.register('title')} />
            </div>
            <div className="sm:col-span-2">
              <Textarea
                label="Description"
                rows={6}
                error={form.formState.errors.description?.message}
                {...form.register('description')}
              />
            </div>
            <Textarea
              label="Responsibilities"
              rows={4}
              {...form.register('responsibilities')}
            />
            <Textarea
              label="Requirements"
              rows={4}
              {...form.register('requirements')}
            />
            <Input
              label="Skills (comma separated)"
              placeholder="java, spring, postgres"
              {...form.register('skills')}
            />
            <Input
              label="Vacancies"
              type="number"
              min={1}
              max={99}
              error={form.formState.errors.vacancies?.message}
              {...form.register('vacancies')}
            />
            <Select
              label="Job type"
              options={[
                { value: 'FULL_TIME', label: 'Full-time' },
                { value: 'PART_TIME', label: 'Part-time' },
                { value: 'CONTRACT', label: 'Contract' },
                { value: 'INTERNSHIP', label: 'Internship' },
                { value: 'GIG', label: 'Gig' },
                { value: 'FREELANCE', label: 'Freelance' },
              ]}
              {...form.register('jobType')}
            />
            <Select
              label="Work mode"
              options={[
                { value: 'ONSITE', label: 'On-site' },
                { value: 'REMOTE', label: 'Remote' },
                { value: 'HYBRID', label: 'Hybrid' },
              ]}
              {...form.register('workMode')}
            />
            <Input
              label="Experience min (years)"
              type="number"
              min={0}
              max={50}
              error={form.formState.errors.experienceMin?.message}
              {...form.register('experienceMin')}
            />
            <Input
              label="Experience max (years)"
              type="number"
              min={0}
              max={50}
              error={form.formState.errors.experienceMax?.message}
              {...form.register('experienceMax')}
            />
            <Input
              label="Salary min"
              type="number"
              min={0}
              error={form.formState.errors.salaryMin?.message}
              {...form.register('salaryMin')}
            />
            <Input
              label="Salary max"
              type="number"
              min={0}
              error={form.formState.errors.salaryMax?.message}
              {...form.register('salaryMax')}
            />
            <Select
              label="Period"
              options={[
                { value: 'HOURLY', label: 'Hourly' },
                { value: 'DAILY', label: 'Daily' },
                { value: 'MONTHLY', label: 'Monthly' },
                { value: 'YEARLY', label: 'Yearly' },
              ]}
              {...form.register('salaryPeriod')}
            />
            <Input
              label="Currency (3 letters)"
              maxLength={3}
              error={form.formState.errors.currency?.message}
              {...form.register('currency')}
            />
            <Input label="City" error={form.formState.errors.city?.message} {...form.register('city')} />
            <Input
              label="Address"
              error={form.formState.errors.address?.message}
              {...form.register('address')}
            />
            <Input
              label="Latitude"
              type="number"
              step="0.0001"
              error={form.formState.errors.latitude?.message}
              {...form.register('latitude')}
            />
            <Input
              label="Longitude"
              type="number"
              step="0.0001"
              error={form.formState.errors.longitude?.message}
              {...form.register('longitude')}
            />
            <div className="sm:col-span-2">
              <Button type="submit" isLoading={creating || updating} data-testid="save-job">
                {editing ? 'Save changes' : 'Create job'}
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>
    </section>
  );
}

function tokens(s: string | undefined): string[] | undefined {
  if (!s) return undefined;
  return s.split(',').map((t) => t.trim()).filter((t) => t.length > 0);
}
