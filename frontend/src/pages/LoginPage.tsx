import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, useLocation, Link } from 'react-router-dom';

import { useRequestOtpMutation, useVerifyOtpMutation } from '@/api/authApi';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { ErrorBox } from '@/components/ui/Spinner';
import { loginSchema, otpVerifySchema } from '@/lib/validators';
import { apiErrorMessage } from '@/lib/apiError';
import { useAppDispatch } from '@/app/hooks';
import { tokensReceived } from '@/features/auth/authSlice';
import { dashboardPathFor } from '@/routes/dashboardPath';

type Stage = 'phone' | 'otp';

export function LoginPage() {
  const [stage, setStage] = useState<Stage>('phone');
  const [phone, setPhone] = useState('');
  const [error, setError] = useState<string | null>(null);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { redirectTo?: string } | null)?.redirectTo;

  const [requestOtp, { isLoading: requesting }] = useRequestOtpMutation();
  const [verifyOtp, { isLoading: verifying }] = useVerifyOtpMutation();

  const phoneForm = useForm<{ phone: string }>({
    resolver: zodResolver(loginSchema),
    defaultValues: { phone: '' },
  });
  const otpForm = useForm<{ code: string }>({
    resolver: zodResolver(otpVerifySchema),
    defaultValues: { code: '' },
  });

  const onRequest = phoneForm.handleSubmit(async (values) => {
    setError(null);
    try {
      await requestOtp({ phone: values.phone, purpose: 'LOGIN' }).unwrap();
      setPhone(values.phone);
      setStage('otp');
    } catch (e) {
      setError(apiErrorMessage(e, 'Could not send code'));
    }
  });

  const onVerify = otpForm.handleSubmit(async (values) => {
    setError(null);
    try {
      const tokens = await verifyOtp({ phone, code: values.code, purpose: 'LOGIN' }).unwrap();
      dispatch(tokensReceived(tokens));
      navigate(redirectTo ?? dashboardPathFor(tokens.user.role), { replace: true });
    } catch (e) {
      setError(apiErrorMessage(e, 'Invalid or expired code'));
    }
  });

  return (
    <section className="mx-auto max-w-md px-4 py-12">
      <Card>
        <CardHeader>
          <h1 className="text-xl font-semibold text-slate-900">Sign in to NearJobs</h1>
          <p className="mt-1 text-sm text-slate-600">We'll send a one-time code to your phone.</p>
        </CardHeader>
        <CardBody>
          {error && (
            <div className="mb-4">
              <ErrorBox message={error} />
            </div>
          )}

          {stage === 'phone' ? (
            <form onSubmit={onRequest} className="flex flex-col gap-4" data-testid="login-phone-form" noValidate>
              <Input
                label="Phone number"
                type="tel"
                placeholder="+919900000000"
                autoComplete="tel"
                error={phoneForm.formState.errors.phone?.message}
                {...phoneForm.register('phone')}
              />
              <Button type="submit" isLoading={requesting} data-testid="request-otp-btn">
                Send code
              </Button>
            </form>
          ) : (
            <form onSubmit={onVerify} className="flex flex-col gap-4" data-testid="login-otp-form" noValidate>
              <p className="text-sm text-slate-600">
                Enter the code sent to <span className="font-medium">{phone}</span>.
              </p>
              <Input
                label="Verification code"
                type="text"
                inputMode="numeric"
                autoComplete="one-time-code"
                error={otpForm.formState.errors.code?.message}
                {...otpForm.register('code')}
              />
              <Button type="submit" isLoading={verifying} data-testid="verify-otp-btn">
                Verify &amp; sign in
              </Button>
              <Button
                type="button"
                variant="ghost"
                onClick={() => {
                  setStage('phone');
                  setError(null);
                }}
              >
                Use a different number
              </Button>
            </form>
          )}

          <p className="mt-6 text-center text-sm text-slate-600">
            New here?{' '}
            <Link to="/register" className="font-medium text-brand-700 hover:underline">
              Create an account
            </Link>
          </p>
        </CardBody>
      </Card>
    </section>
  );
}
