import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Search, Briefcase } from 'lucide-react';

export function HomePage() {
  const { t } = useTranslation();

  return (
    <section className="bg-gradient-to-b from-white to-slate-50">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-16 sm:py-24 text-center">
        <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-slate-900">
          {t('home.heroTitle')}
        </h1>
        <p className="mt-4 max-w-2xl mx-auto text-lg text-slate-600">
          {t('home.heroSubtitle')}
        </p>
        <div className="mt-8 flex flex-col sm:flex-row items-center justify-center gap-3">
          <Link
            to="/jobs"
            className="inline-flex items-center gap-2 rounded-md bg-brand-600 px-5 py-3 text-white font-medium hover:bg-brand-700 focus-ring"
          >
            <Search className="h-5 w-5" aria-hidden="true" />
            {t('home.ctaFindJobs')}
          </Link>
          <Link
            to="/employer/jobs/new"
            className="inline-flex items-center gap-2 rounded-md border border-slate-300 bg-white px-5 py-3 text-slate-800 font-medium hover:border-brand-500 hover:text-brand-700 focus-ring"
          >
            <Briefcase className="h-5 w-5" aria-hidden="true" />
            {t('home.ctaPostJob')}
          </Link>
        </div>
      </div>
    </section>
  );
}
