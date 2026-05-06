import { useState } from 'react';
import { useSearchJobsQuery } from '@/api/jobsApi';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { Button } from '@/components/ui/Button';
import { JobCard } from '@/components/jobs/JobCard';
import { Spinner, ErrorBox, EmptyState } from '@/components/ui/Spinner';
import { apiErrorMessage } from '@/lib/apiError';
import type { JobType, WorkMode } from '@/api/types';

interface Filters {
  keyword: string;
  latitude: number;
  longitude: number;
  radiusKm: number;
  jobType?: JobType;
  workMode?: WorkMode;
}

const DEFAULT_FILTERS: Filters = {
  keyword: '',
  latitude: 19.076,
  longitude: 72.8777,
  radiusKm: 25,
};

export function JobsFeedPage() {
  const [filters, setFilters] = useState<Filters>(DEFAULT_FILTERS);
  const [page, setPage] = useState(0);
  const { data, isFetching, error } = useSearchJobsQuery({ ...filters, page, size: 20 });

  return (
    <section className="mx-auto max-w-6xl px-4 py-8">
      <h1 className="mb-4 text-2xl font-semibold text-slate-900">Find jobs near you</h1>

      <Card className="mb-6">
        <CardHeader>
          <h2 className="text-base font-medium text-slate-800">Filters</h2>
        </CardHeader>
        <CardBody>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setPage(0);
            }}
            className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4"
            data-testid="search-form"
          >
            <Input
              label="Keyword"
              value={filters.keyword}
              onChange={(e) => setFilters((f) => ({ ...f, keyword: e.target.value }))}
              placeholder="React, Cashier, …"
              data-testid="search-keyword"
            />
            <Input
              label="Latitude"
              type="number"
              step="0.0001"
              value={filters.latitude}
              onChange={(e) => setFilters((f) => ({ ...f, latitude: Number(e.target.value) }))}
            />
            <Input
              label="Longitude"
              type="number"
              step="0.0001"
              value={filters.longitude}
              onChange={(e) => setFilters((f) => ({ ...f, longitude: Number(e.target.value) }))}
            />
            <Input
              label="Radius (km)"
              type="number"
              min={1}
              max={100}
              value={filters.radiusKm}
              onChange={(e) => setFilters((f) => ({ ...f, radiusKm: Number(e.target.value) }))}
            />
            <Select
              label="Job type"
              options={[
                { value: '', label: 'Any' },
                { value: 'FULL_TIME', label: 'Full-time' },
                { value: 'PART_TIME', label: 'Part-time' },
                { value: 'CONTRACT', label: 'Contract' },
                { value: 'INTERNSHIP', label: 'Internship' },
                { value: 'GIG', label: 'Gig' },
                { value: 'FREELANCE', label: 'Freelance' },
              ]}
              value={filters.jobType ?? ''}
              onChange={(e) =>
                setFilters((f) => ({ ...f, jobType: (e.target.value || undefined) as JobType | undefined }))
              }
            />
            <Select
              label="Work mode"
              options={[
                { value: '', label: 'Any' },
                { value: 'ONSITE', label: 'On-site' },
                { value: 'REMOTE', label: 'Remote' },
                { value: 'HYBRID', label: 'Hybrid' },
              ]}
              value={filters.workMode ?? ''}
              onChange={(e) =>
                setFilters((f) => ({ ...f, workMode: (e.target.value || undefined) as WorkMode | undefined }))
              }
            />
            <div className="flex items-end gap-2 lg:col-span-2">
              <Button type="submit" data-testid="apply-filters">
                Search
              </Button>
              <Button
                type="button"
                variant="secondary"
                onClick={() => {
                  setFilters(DEFAULT_FILTERS);
                  setPage(0);
                }}
              >
                Reset
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>

      {error && <ErrorBox message={apiErrorMessage(error, 'Could not load jobs')} />}
      {isFetching && <Spinner />}
      {!isFetching && data?.items?.length === 0 && (
        <EmptyState title="No jobs match your filters." hint="Try widening the radius or removing some filters." />
      )}

      <div className="grid grid-cols-1 gap-3 md:grid-cols-2" data-testid="jobs-grid">
        {data?.items?.map((j) => (
          <JobCard key={j.id} job={j} />
        ))}
      </div>

      {data && data.totalPages > 1 && (
        <div className="mt-6 flex items-center justify-between">
          <Button
            variant="secondary"
            disabled={!data.hasPrev}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
          >
            Previous
          </Button>
          <span className="text-sm text-slate-600">
            Page {data.page + 1} of {data.totalPages}
          </span>
          <Button variant="secondary" disabled={!data.hasNext} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}
    </section>
  );
}
