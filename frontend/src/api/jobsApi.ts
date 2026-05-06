import { api } from './baseApi';
import type {
  JobResponse,
  JobSearchHit,
  PageResponse,
  JobStatus,
  JobType,
  WorkMode,
  SalaryPeriod,
  GeoPoint,
} from './types';

export interface JobUpsertBody {
  title: string;
  description: string;
  responsibilities?: string;
  requirements?: string;
  skillsRequired?: string[];
  jobType: JobType;
  workMode: WorkMode;
  experienceMin?: number;
  experienceMax?: number;
  salaryMin?: number;
  salaryMax?: number;
  salaryPeriod: SalaryPeriod;
  currency?: string;
  location: GeoPoint;
  address?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
  vacancies?: number;
  expiresAt?: string;
}

export interface JobSearchParams {
  keyword?: string;
  latitude: number;
  longitude: number;
  radiusKm?: number;
  jobType?: JobType;
  workMode?: WorkMode;
  salaryMin?: number;
  page?: number;
  size?: number;
}

export const jobsApi = api.injectEndpoints({
  endpoints: (build) => ({
    searchJobs: build.query<PageResponse<JobSearchHit>, JobSearchParams>({
      query: (p) => ({ url: '/jobs/search', params: p }),
      providesTags: ['Job'],
    }),
    jobById: build.query<JobResponse, string>({
      query: (id) => `/jobs/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Job', id }],
    }),
    jobBySlug: build.query<JobResponse, string>({
      query: (slug) => `/jobs/${slug}/by-slug`,
      providesTags: (_r, _e, slug) => [{ type: 'Job', id: slug }],
    }),
    myJobs: build.query<PageResponse<JobResponse>, { status?: JobStatus; page?: number; size?: number }>({
      query: (p) => ({ url: '/employers/me/jobs', params: p }),
      providesTags: ['Job'],
    }),
    createJob: build.mutation<JobResponse, JobUpsertBody>({
      query: (body) => ({ url: '/jobs', method: 'POST', body }),
      invalidatesTags: ['Job'],
    }),
    updateJob: build.mutation<JobResponse, { id: string; body: JobUpsertBody }>({
      query: ({ id, body }) => ({ url: `/jobs/${id}`, method: 'PUT', body }),
      invalidatesTags: (_r, _e, { id }) => [{ type: 'Job', id }, 'Job'],
    }),
    publishJob: build.mutation<JobResponse, string>({
      query: (id) => ({ url: `/jobs/${id}/publish`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [{ type: 'Job', id }, 'Job'],
    }),
    pauseJob: build.mutation<JobResponse, string>({
      query: (id) => ({ url: `/jobs/${id}/pause`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [{ type: 'Job', id }, 'Job'],
    }),
    resumeJob: build.mutation<JobResponse, string>({
      query: (id) => ({ url: `/jobs/${id}/resume`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [{ type: 'Job', id }, 'Job'],
    }),
    closeJob: build.mutation<JobResponse, string>({
      query: (id) => ({ url: `/jobs/${id}/close`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [{ type: 'Job', id }, 'Job'],
    }),
  }),
});

export const {
  useSearchJobsQuery,
  useJobByIdQuery,
  useJobBySlugQuery,
  useMyJobsQuery,
  useCreateJobMutation,
  useUpdateJobMutation,
  usePublishJobMutation,
  usePauseJobMutation,
  useResumeJobMutation,
  useCloseJobMutation,
} = jobsApi;
