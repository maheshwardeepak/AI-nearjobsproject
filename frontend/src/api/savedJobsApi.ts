import { api } from './baseApi';
import type { ApiResponse, PageResponse, SavedJobResponse } from './types';

export const savedJobsApi = api.injectEndpoints({
  endpoints: (build) => ({
    listSavedJobs: build.query<PageResponse<SavedJobResponse>, { page?: number; size?: number } | void>({
      query: (p) => ({ url: '/jobseekers/me/saved-jobs', params: p ?? undefined }),
      providesTags: ['SavedJob'],
    }),
    saveJob: build.mutation<SavedJobResponse, string>({
      query: (jobId) => ({ url: `/jobseekers/me/saved-jobs/${jobId}`, method: 'POST' }),
      invalidatesTags: ['SavedJob'],
    }),
    unsaveJob: build.mutation<ApiResponse<void>, string>({
      query: (jobId) => ({ url: `/jobseekers/me/saved-jobs/${jobId}`, method: 'DELETE' }),
      invalidatesTags: ['SavedJob'],
    }),
  }),
});

export const { useListSavedJobsQuery, useSaveJobMutation, useUnsaveJobMutation } = savedJobsApi;
