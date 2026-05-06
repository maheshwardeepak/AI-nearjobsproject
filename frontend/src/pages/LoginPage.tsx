import { useTranslation } from 'react-i18next';

/**
 * Placeholder login page rendered by the foundation phase. Phase P2 (auth)
 * replaces this with a full OTP-request → verify flow backed by the
 * RTK Query `auth` endpoints. Kept here so the route tree resolves and
 * Playwright smoke-tests can hit a 200.
 */
export function LoginPage() {
  const { t } = useTranslation();
  return (
    <section className="mx-auto max-w-md px-4 py-16">
      <h1 className="text-2xl font-semibold text-slate-900">{t('nav.login')}</h1>
      <p className="mt-2 text-slate-600">
        Sign-in flow ships in the auth phase. Use the API directly via Swagger UI for now:
        <a className="ml-1 text-brand-600 hover:underline" href="/swagger-ui.html">/swagger-ui.html</a>
      </p>
    </section>
  );
}
