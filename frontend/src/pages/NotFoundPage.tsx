import { Link, useRouteError } from 'react-router-dom';
import { useTranslation } from 'react-i18next';

export function NotFoundPage() {
  const { t } = useTranslation();
  const err = useRouteError();
  // eslint-disable-next-line no-console
  if (err) console.warn('Route error:', err);
  return (
    <section className="mx-auto max-w-3xl px-4 py-24 text-center">
      <p className="text-sm font-semibold text-brand-600">404</p>
      <h1 className="mt-2 text-3xl font-bold text-slate-900">{t('errors.notFound')}</h1>
      <Link to="/" className="mt-6 inline-block text-brand-600 hover:underline focus-ring">
        ← Back home
      </Link>
    </section>
  );
}
