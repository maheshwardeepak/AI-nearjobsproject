import { api } from './baseApi';
import type { ApplicationResponse, ApplicationStatus, PageResponse } from './types';

export interface ApplyBody {
  coverLetter?: string;
  resumeUrl?: string;
  expectedSalary?: number;
}

export const applicationsApi = api.injectEndpoints({
  endpoints: (build) => ({
    apply: build.mutation<ApplicationResponse, { jobId: string; body: ApplyBody }>({
      query: ({ jobId, body }) => ({ url: `/jobs/${jobId}/apply`, method: 'POST', body }),
      invalidatesTags: ['Application'],
    }),
    myApplications: build.query<
      PageResponse<ApplicationResponse>,
      { status?: ApplicationStatus; page?: number; size?: number }
    >({
      query: (p) => ({ url: '/jobseekers/me/applications', params: p }),
      providesTags: ['Application'],
    }),
    employerInbox: build.query<PageResponse<ApplicationResponse>, { page?: number; size?: number }>({
      query: (p) => ({ url: '/employers/me/applications', params: p }),
      providesTags: ['Application'],
    }),
    applicationsForJob: build.query<
      PageResponse<ApplicationResponse>,
      { jobId: string; status?: ApplicationStatus; page?: number; size?: number }
    >({
      query: ({ jobId, ...rest }) => ({ url: `/jobs/${jobId}/applications`, params: rest }),
      providesTags: ['Application'],
    }),
    applicationById: build.query<ApplicationResponse, string>({
      query: (id) => `/applications/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Application', id }],
    }),
    withdrawApplication: build.mutation<ApplicationResponse, string>({
      query: (id) => ({ url: `/applications/${id}/withdraw`, method: 'POST' }),
      invalidatesTags: ['Application'],
    }),
    updateApplicationStatus: build.mutation<
      ApplicationResponse,
      { id: string; status: ApplicationStatus; notes?: string }
    >({
      query: ({ id, status, notes }) => ({
        url: `/applications/${id}/status`,
        method: 'POST',
        body: { status, notes },
      }),
      invalidatesTags: ['Application'],
    }),
  }),
});

export const {
  useApplyMutation,
  useMyApplicationsQuery,
  useEmployerInboxQuery,
  useApplicationsForJobQuery,
  useApplicationByIdQuery,
  useWithdrawApplicationMutation,
  useUpdateApplicationStatusMutation,
} = applicationsApi;
