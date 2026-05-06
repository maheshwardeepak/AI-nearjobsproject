import { Link } from 'react-router-dom';
import { MapPin, Briefcase, Wallet } from 'lucide-react';
import type { JobSearchHit } from '@/api/types';
import { Card, CardBody } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { formatDistance, formatSalaryRange } from '@/lib/format';

export function JobCard({ job }: { job: JobSearchHit }) {
  return (
    <Card data-testid="job-card" className="hover:border-brand-400 transition">
      <CardBody>
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <Link
              to={`/jobs/${job.slug}`}
              className="text-base font-semibold text-slate-900 hover:text-brand-700 focus-ring"
            >
              {job.title}
            </Link>
            <p className="mt-0.5 text-sm text-slate-600 truncate">{job.companyName ?? 'Company'}</p>
          </div>
          <Badge tone="blue">{job.jobType.replace('_', ' ')}</Badge>
        </div>
        <div className="mt-3 flex flex-wrap gap-x-4 gap-y-2 text-xs text-slate-600">
          {job.city && (
            <span className="inline-flex items-center gap-1">
              <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
              {job.city}
            </span>
          )}
          <span className="inline-flex items-center gap-1">
            <Briefcase className="h-3.5 w-3.5" aria-hidden="true" />
            {job.workMode}
          </span>
          {(job.salaryMin != null || job.salaryMax != null) && (
            <span className="inline-flex items-center gap-1">
              <Wallet className="h-3.5 w-3.5" aria-hidden="true" />
              {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}
            </span>
          )}
          {job.distanceMeters != null && (
            <span className="text-emerald-700">{formatDistance(job.distanceMeters)} away</span>
          )}
        </div>
      </CardBody>
    </Card>
  );
}
