import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';

import {
  useGetMyJobseekerProfileQuery,
  useUpsertMyJobseekerProfileMutation,
} from '@/api/profilesApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Textarea } from '@/components/ui/Textarea';
import { Select } from '@/components/ui/Select';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox } from '@/components/ui/Spinner';
import { jobseekerProfileSchema } from '@/lib/validators';
import { apiErrorMessage } from '@/lib/apiError';
import type { Availability } from '@/api/types';

interface FormValues {
  headline?: string;
  bio?: string;
  skills?: string;
  experienceYears?: number;
  city?: string;
  preferredRadiusKm?: number;
  expectedSalaryMin?: number;
  expectedSalaryMax?: number;
  availability?: Availability;
  languages?: string;
}

export function JobseekerProfilePage() {
  const { data, isFetching, error } = useGetMyJobseekerProfileQuery();
  const [upsert, { isLoading: saving }] = useUpsertMyJobseekerProfileMutation();
  const [feedback, setFeedback] = useState<string | null>(null);

  const form = useForm<FormValues>({ resolver: zodResolver(jobseekerProfileSchema) });

  useEffect(() => {
    if (!data) return;
    form.reset({
      headline: data.headline ?? '',
      bio: data.bio ?? '',
      skills: data.skills?.join(', ') ?? '',
      experienceYears: data.experienceYears,
      city: data.city ?? '',
      preferredRadiusKm: data.preferredRadiusKm,
      expectedSalaryMin: data.expectedSalaryMin,
      expectedSalaryMax: data.expectedSalaryMax,
      availability: data.availability ?? 'FLEXIBLE',
      languages: data.languages?.join(', ') ?? '',
    });
  }, [data, form]);

  const onSubmit = form.handleSubmit(async (values) => {
    setFeedback(null);
    try {
      await upsert({
        headline: values.headline,
        bio: values.bio,
        skills: tokens(values.skills),
        experienceYears: values.experienceYears,
        city: values.city,
        preferredRadiusKm: values.preferredRadiusKm,
        expectedSalaryMin: values.expectedSalaryMin,
        expectedSalaryMax: values.expectedSalaryMax,
        availability: values.availability,
        languages: tokens(values.languages),
      }).unwrap();
      setFeedback('Profile saved.');
    } catch (e) {
      setFeedback(apiErrorMessage(e, 'Could not save profile'));
    }
  });

  if (isFetching) return <Spinner />;
  if (error) return <ErrorBox message={apiErrorMessage(error)} />;

  return (
    <section className="mx-auto max-w-3xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Edit profile</h1>
      <Card>
        <CardHeader>
          <h2 className="text-base font-medium text-slate-800">Tell employers about yourself</h2>
        </CardHeader>
        <CardBody>
          {feedback && (
            <p className="mb-3 rounded-md bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">
              {feedback}
            </p>
          )}
          <form onSubmit={onSubmit} className="grid grid-cols-1 gap-4 sm:grid-cols-2" data-testid="jobseeker-profile-form" noValidate>
            <div className="sm:col-span-2">
              <Input
                label="Headline"
                placeholder="React engineer with 5 years' experience"
                error={form.formState.errors.headline?.message}
                {...form.register('headline')}
              />
            </div>
            <div className="sm:col-span-2">
              <Textarea
                label="About you"
                placeholder="Short bio…"
                rows={4}
                error={form.formState.errors.bio?.message}
                {...form.register('bio')}
              />
            </div>
            <Input
              label="Skills (comma separated)"
              placeholder="react, typescript, postgres"
              error={form.formState.errors.skills?.message}
              {...form.register('skills')}
            />
            <Input
              label="Languages (comma separated)"
              placeholder="en, hi"
              error={form.formState.errors.languages?.message}
              {...form.register('languages')}
            />
            <Input
              label="Experience (years)"
              type="number"
              min={0}
              max={60}
              error={form.formState.errors.experienceYears?.message}
              {...form.register('experienceYears')}
            />
            <Input
              label="City"
              error={form.formState.errors.city?.message}
              {...form.register('city')}
            />
            <Input
              label="Preferred radius (km)"
              type="number"
              min={1}
              max={200}
              error={form.formState.errors.preferredRadiusKm?.message}
              {...form.register('preferredRadiusKm')}
            />
            <Select
              label="Availability"
              options={[
                { value: 'IMMEDIATE', label: 'Immediate' },
                { value: 'WITHIN_15_DAYS', label: 'Within 15 days' },
                { value: 'WITHIN_30_DAYS', label: 'Within 30 days' },
                { value: 'FLEXIBLE', label: 'Flexible' },
              ]}
              {...form.register('availability')}
            />
            <Input
              label="Expected salary (min)"
              type="number"
              min={0}
              error={form.formState.errors.expectedSalaryMin?.message}
              {...form.register('expectedSalaryMin')}
            />
            <Input
              label="Expected salary (max)"
              type="number"
              min={0}
              error={form.formState.errors.expectedSalaryMax?.message}
              {...form.register('expectedSalaryMax')}
            />
            <div className="sm:col-span-2">
              <Button type="submit" isLoading={saving} data-testid="save-profile">
                Save profile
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
  const out = s
    .split(',')
    .map((t) => t.trim())
    .filter((t) => t.length > 0);
  return out.length > 0 ? out : undefined;
}
