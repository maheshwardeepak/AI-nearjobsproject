import { api } from './baseApi';
import type {
  EmployerProfile,
  JobseekerProfile,
  Availability,
  CompanySize,
  GeoPoint,
  UserResponse,
} from './types';

export interface JobseekerProfileBody {
  headline?: string;
  bio?: string;
  skills?: string[];
  experienceYears?: number;
  currentLocation?: GeoPoint;
  address?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
  preferredRadiusKm?: number;
  preferredJobTypes?: string[];
  expectedSalaryMin?: number;
  expectedSalaryMax?: number;
  availability?: Availability;
  languages?: string[];
}

export interface EmployerProfileBody {
  companyName: string;
  companyLogoUrl?: string;
  companySize?: CompanySize;
  industry?: string;
  website?: string;
  description?: string;
  gstNumber?: string;
  primaryLocation?: GeoPoint;
  address?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
}

export interface UpdateUserBody {
  fullName?: string;
  email?: string;
  locale?: string;
}

export const profilesApi = api.injectEndpoints({
  endpoints: (build) => ({
    getMyUser: build.query<UserResponse, void>({
      query: () => '/users/me',
      providesTags: ['User'],
    }),
    updateMyUser: build.mutation<UserResponse, UpdateUserBody>({
      query: (body) => ({ url: '/users/me', method: 'PATCH', body }),
      invalidatesTags: ['User'],
    }),
    getMyJobseekerProfile: build.query<JobseekerProfile, void>({
      query: () => '/jobseekers/me/profile',
      providesTags: ['Profile'],
    }),
    upsertMyJobseekerProfile: build.mutation<JobseekerProfile, JobseekerProfileBody>({
      query: (body) => ({ url: '/jobseekers/me/profile', method: 'PUT', body }),
      invalidatesTags: ['Profile'],
    }),
    getMyEmployerProfile: build.query<EmployerProfile, void>({
      query: () => '/employers/me/profile',
      providesTags: ['Profile'],
    }),
    upsertMyEmployerProfile: build.mutation<EmployerProfile, EmployerProfileBody>({
      query: (body) => ({ url: '/employers/me/profile', method: 'PUT', body }),
      invalidatesTags: ['Profile'],
    }),
  }),
});

export const {
  useGetMyUserQuery,
  useUpdateMyUserMutation,
  useGetMyJobseekerProfileQuery,
  useUpsertMyJobseekerProfileMutation,
  useGetMyEmployerProfileQuery,
  useUpsertMyEmployerProfileMutation,
} = profilesApi;
