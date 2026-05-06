import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, Link } from 'react-router-dom';

import { useRegisterMutation } from '@/api/authApi';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { ErrorBox } from '@/components/ui/Spinner';
import { registerSchema } from '@/lib/validators';
import { apiErrorMessage } from '@/lib/apiError';
import { useAppDispatch } from '@/app/hooks';
import { tokensReceived } from '@/features/auth/authSlice';
import { dashboardPathFor } from '@/routes/dashboardPath';
import type { Role } from '@/api/types';

interface FormValues {
  phone: string;
  fullName: string;
  email?: string;
  role: Role;
}

export function RegisterPage() {
  const [error, setError] = useState<string | null>(null);
  const [registerCall, { isLoading }] = useRegisterMutation();
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  const form = useForm<FormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { phone: '', fullName: '', email: '', role: 'JOBSEEKER' },
  });

  const role = form.watch('role');

  const onSubmit = form.handleSubmit(async (values) => {
    setError(null);
    try {
      const tokens = await registerCall({
        phone: values.phone,
        fullName: values.fullName,
        email: values.email && values.email.length > 0 ? values.email : undefined,
        role: values.role,
      }).unwrap();
      dispatch(tokensReceived(tokens));
      navigate(dashboardPathFor(tokens.user.role), { replace: true });
    } catch (e) {
      setError(apiErrorMessage(e, 'Registration failed'));
    }
  });

  return (
    <section className="mx-auto max-w-md px-4 py-12">
      <Card>
        <CardHeader>
          <h1 className="text-xl font-semibold text-slate-900">Create your NearJobs account</h1>
          <p className="mt-1 text-sm text-slate-600">Tell us who you are. You can change details later.</p>
        </CardHeader>
        <CardBody>
          {error && (
            <div className="mb-4">
              <ErrorBox message={error} />
            </div>
          )}
          <form onSubmit={onSubmit} className="flex flex-col gap-4" data-testid="register-form" noValidate>
            <fieldset className="flex flex-col gap-2">
              <legend className="text-sm font-medium text-slate-700">I am a…</legend>
              <div className="grid grid-cols-2 gap-2">
                <RoleOption
                  label="Jobseeker"
                  hint="Find work nearby"
                  selected={role === 'JOBSEEKER'}
                  onSelect={() => form.setValue('role', 'JOBSEEKER')}
                  testId="role-jobseeker"
                />
                <RoleOption
                  label="Employer"
                  hint="Hire near you"
                  selected={role === 'EMPLOYER'}
                  onSelect={() => form.setValue('role', 'EMPLOYER')}
                  testId="role-employer"
                />
              </div>
            </fieldset>

            <Input
              label="Full name"
              autoComplete="name"
              error={form.formState.errors.fullName?.message}
              {...form.register('fullName')}
            />
            <Input
              label="Phone number"
              type="tel"
              placeholder="+919900000000"
              autoComplete="tel"
              error={form.formState.errors.phone?.message}
              {...form.register('phone')}
            />
            <Input
              label="Email (optional)"
              type="email"
              autoComplete="email"
              error={form.formState.errors.email?.message}
              {...form.register('email')}
            />
            <Button type="submit" isLoading={isLoading} data-testid="submit-register">
              Create account
            </Button>
          </form>
          <p className="mt-6 text-center text-sm text-slate-600">
            Already have an account?{' '}
            <Link to="/login" className="font-medium text-brand-700 hover:underline">
              Sign in
            </Link>
          </p>
        </CardBody>
      </Card>
    </section>
  );
}

function RoleOption({
  label,
  hint,
  selected,
  onSelect,
  testId,
}: {
  label: string;
  hint: string;
  selected: boolean;
  onSelect: () => void;
  testId: string;
}) {
  return (
    <button
      type="button"
      onClick={onSelect}
      data-testid={testId}
      aria-pressed={selected}
      className={`flex flex-col items-start rounded-md border px-3 py-2 text-left focus-ring transition ${
        selected
          ? 'border-brand-600 bg-brand-50 text-brand-800'
          : 'border-slate-300 bg-white text-slate-700 hover:border-brand-400'
      }`}
    >
      <span className="text-sm font-medium">{label}</span>
      <span className="text-xs text-slate-500">{hint}</span>
    </button>
  );
}
