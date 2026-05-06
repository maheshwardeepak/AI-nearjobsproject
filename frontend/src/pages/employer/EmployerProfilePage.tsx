import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';

import {
  useGetMyEmployerProfileQuery,
  useUpsertMyEmployerProfileMutation,
} from '@/api/profilesApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Textarea } from '@/components/ui/Textarea';
import { Select } from '@/components/ui/Select';
import { Button } from '@/components/ui/Button';
import { Spinner, ErrorBox } from '@/components/ui/Spinner';
import { employerProfileSchema } from '@/lib/validators';
import { apiErrorMessage } from '@/lib/apiError';
import type { CompanySize } from '@/api/types';

interface FormValues {
  companyName: string;
  industry?: string;
  companySize?: CompanySize;
  website?: string;
  description?: string;
  city?: string;
}

export function EmployerProfilePage() {
  const { data, isFetching, error } = useGetMyEmployerProfileQuery();
  const [upsert, { isLoading: saving }] = useUpsertMyEmployerProfileMutation();
  const [feedback, setFeedback] = useState<string | null>(null);

  const form = useForm<FormValues>({ resolver: zodResolver(employerProfileSchema) });

  useEffect(() => {
    if (!data) return;
    form.reset({
      companyName: data.companyName,
      industry: data.industry ?? '',
      companySize: data.companySize,
      website: data.website ?? '',
      description: data.description ?? '',
      city: data.city ?? '',
    });
  }, [data, form]);

  const onSubmit = form.handleSubmit(async (values) => {
    setFeedback(null);
    try {
      await upsert(values).unwrap();
      setFeedback('Profile saved.');
    } catch (e) {
      setFeedback(apiErrorMessage(e, 'Could not save profile'));
    }
  });

  if (isFetching) return <Spinner />;
  if (error) return <ErrorBox message={apiErrorMessage(error)} />;

  return (
    <section className="mx-auto max-w-3xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Company profile</h1>
      <Card>
        <CardHeader>
          <h2 className="text-base font-medium text-slate-800">Tell candidates about your company</h2>
        </CardHeader>
        <CardBody>
          {feedback && (
            <p className="mb-3 rounded-md bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">
              {feedback}
            </p>
          )}
          <form onSubmit={onSubmit} className="grid grid-cols-1 gap-4 sm:grid-cols-2" data-testid="employer-profile-form" noValidate>
            <div className="sm:col-span-2">
              <Input
                label="Company name"
                error={form.formState.errors.companyName?.message}
                {...form.register('companyName')}
              />
            </div>
            <Input
              label="Industry"
              error={form.formState.errors.industry?.message}
              {...form.register('industry')}
            />
            <Select
              label="Company size"
              options={[
                { value: '', label: '—' },
                { value: 'SOLO', label: 'Solo' },
                { value: 'SMALL', label: 'Small (2–10)' },
                { value: 'MEDIUM', label: 'Medium (11–50)' },
                { value: 'LARGE', label: 'Large (51–500)' },
                { value: 'ENTERPRISE', label: 'Enterprise (500+)' },
              ]}
              {...form.register('companySize')}
            />
            <Input
              label="Website"
              type="url"
              placeholder="https://example.com"
              error={form.formState.errors.website?.message}
              {...form.register('website')}
            />
            <Input label="City" {...form.register('city')} />
            <div className="sm:col-span-2">
              <Textarea
                label="About the company"
                rows={5}
                error={form.formState.errors.description?.message}
                {...form.register('description')}
              />
            </div>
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
