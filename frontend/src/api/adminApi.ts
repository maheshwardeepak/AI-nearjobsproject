import { api } from './baseApi';
import type {
  AnalyticsSnapshot,
  EmployerProfile,
  JobResponse,
  JobStatus,
  PageResponse,
  ReportResponse,
  ReportStatus,
  ReportTarget,
  Role,
  UserResponse,
  UserStatus,
} from './types';

export const adminApi = api.injectEndpoints({
  endpoints: (build) => ({
    adminListUsers: build.query<
      PageResponse<UserResponse>,
      { role?: Role; status?: UserStatus; q?: string; page?: number; size?: number } | void
    >({
      query: (p) => ({ url: '/admin/users', params: p ?? undefined }),
      providesTags: ['User'],
    }),
    adminSuspendUser: build.mutation<UserResponse, { id: string; reason?: string }>({
      query: ({ id, reason }) => ({
        url: `/admin/users/${id}/suspend`,
        method: 'POST',
        params: reason ? { reason } : undefined,
      }),
      invalidatesTags: ['User'],
    }),
    adminReactivateUser: build.mutation<UserResponse, { id: string; reason?: string }>({
      query: ({ id, reason }) => ({
        url: `/admin/users/${id}/reactivate`,
        method: 'POST',
        params: reason ? { reason } : undefined,
      }),
      invalidatesTags: ['User'],
    }),
    adminListJobs: build.query<
      PageResponse<JobResponse>,
      { status?: JobStatus; page?: number; size?: number } | void
    >({
      query: (p) => ({ url: '/admin/jobs', params: p ?? undefined }),
      providesTags: ['Job'],
    }),
    adminApproveJob: build.mutation<JobResponse, { id: string; moderationNotes?: string }>({
      query: ({ id, moderationNotes }) => ({
        url: `/admin/jobs/${id}/approve`,
        method: 'POST',
        body: moderationNotes ? { moderationNotes } : {},
      }),
      invalidatesTags: ['Job'],
    }),
    adminRejectJob: build.mutation<JobResponse, { id: string; moderationNotes?: string }>({
      query: ({ id, moderationNotes }) => ({
        url: `/admin/jobs/${id}/reject`,
        method: 'POST',
        body: moderationNotes ? { moderationNotes } : {},
      }),
      invalidatesTags: ['Job'],
    }),
    adminVerifyEmployer: build.mutation<
      EmployerProfile,
      { id: string; verified: boolean; notes?: string }
    >({
      query: ({ id, verified, notes }) => ({
        url: `/admin/employers/${id}/verify`,
        method: 'POST',
        body: { verified, notes },
      }),
      invalidatesTags: ['Profile'],
    }),
    adminListReports: build.query<
      PageResponse<ReportResponse>,
      {
        status?: ReportStatus;
        targetType?: ReportTarget;
        targetId?: string;
        page?: number;
        size?: number;
      } | void
    >({
      query: (p) => ({ url: '/admin/reports', params: p ?? undefined }),
    }),
    adminClaimReport: build.mutation<ReportResponse, string>({
      query: (id) => ({ url: `/admin/reports/${id}/claim`, method: 'POST' }),
    }),
    adminResolveReport: build.mutation<
      ReportResponse,
      { id: string; dismiss: boolean; adminNotes?: string }
    >({
      query: ({ id, dismiss, adminNotes }) => ({
        url: `/admin/reports/${id}/resolve`,
        method: 'POST',
        body: { dismiss, adminNotes },
      }),
    }),
    adminAnalytics: build.query<AnalyticsSnapshot, void>({
      query: () => '/admin/analytics',
    }),
  }),
});

export const {
  useAdminListUsersQuery,
  useAdminSuspendUserMutation,
  useAdminReactivateUserMutation,
  useAdminListJobsQuery,
  useAdminApproveJobMutation,
  useAdminRejectJobMutation,
  useAdminVerifyEmployerMutation,
  useAdminListReportsQuery,
  useAdminClaimReportMutation,
  useAdminResolveReportMutation,
  useAdminAnalyticsQuery,
} = adminApi;
