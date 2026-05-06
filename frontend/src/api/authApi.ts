import { api } from './baseApi';
import type { AuthTokens, ApiResponse, UserResponse, Role } from './types';

export interface OtpRequestBody {
  phone?: string;
  email?: string;
  purpose: 'LOGIN' | 'REGISTER' | 'RESET_PASSWORD' | 'VERIFY_EMAIL' | 'VERIFY_PHONE';
}

export interface OtpVerifyBody extends OtpRequestBody {
  code: string;
}

export interface RegisterBody {
  phone: string;
  email?: string;
  fullName: string;
  role: Role;
  password?: string;
}

export const authApi = api.injectEndpoints({
  endpoints: (build) => ({
    requestOtp: build.mutation<ApiResponse<{ target: string; expiresInSeconds: number }>, OtpRequestBody>({
      query: (body) => ({ url: '/auth/otp/request', method: 'POST', body }),
    }),
    verifyOtp: build.mutation<AuthTokens, OtpVerifyBody>({
      query: (body) => ({ url: '/auth/otp/verify', method: 'POST', body }),
      invalidatesTags: ['User'],
    }),
    register: build.mutation<AuthTokens, RegisterBody>({
      query: (body) => ({ url: '/auth/register', method: 'POST', body }),
      invalidatesTags: ['User'],
    }),
    me: build.query<UserResponse, void>({
      query: () => '/auth/me',
      providesTags: ['User'],
    }),
    logout: build.mutation<ApiResponse<void>, { refreshToken: string }>({
      query: (body) => ({ url: '/auth/logout', method: 'POST', body }),
    }),
  }),
});

export const {
  useRequestOtpMutation,
  useVerifyOtpMutation,
  useRegisterMutation,
  useMeQuery,
  useLogoutMutation,
} = authApi;
