import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react';
import type { BaseQueryFn, FetchArgs, FetchBaseQueryError } from '@reduxjs/toolkit/query';
import type { RootState } from '@/app/store';
import { tokensReceived, tokensCleared } from '@/features/auth/authSlice';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '/api/v1';

const rawBaseQuery = fetchBaseQuery({
  baseUrl: API_BASE_URL,
  prepareHeaders: (headers, { getState }) => {
    const token = (getState() as RootState).auth.accessToken;
    if (token) {
      headers.set('Authorization', `Bearer ${token}`);
    }
    headers.set('Accept', 'application/json');
    return headers;
  },
});

/**
 * Wraps the raw query with refresh-token rotation. On a 401 response we attempt
 * to swap the current refresh token for a new access+refresh pair, replay the
 * original request, and otherwise sign the user out.
 */
const baseQueryWithRefresh: BaseQueryFn<string | FetchArgs, unknown, FetchBaseQueryError> = async (
  args,
  api,
  extra,
) => {
  let result = await rawBaseQuery(args, api, extra);

  if (result.error?.status === 401) {
    const refreshToken = (api.getState() as RootState).auth.refreshToken;
    if (refreshToken) {
      const refresh = await rawBaseQuery(
        { url: '/auth/refresh', method: 'POST', body: { refreshToken } },
        api,
        extra,
      );
      if (refresh.data) {
        const { accessToken, refreshToken: newRefresh } = refresh.data as {
          accessToken: string;
          refreshToken: string;
        };
        api.dispatch(tokensReceived({ accessToken, refreshToken: newRefresh }));
        result = await rawBaseQuery(args, api, extra);
      } else {
        api.dispatch(tokensCleared());
      }
    } else {
      api.dispatch(tokensCleared());
    }
  }

  return result;
};

export const api = createApi({
  reducerPath: 'api',
  baseQuery: baseQueryWithRefresh,
  tagTypes: ['Job', 'Application', 'Notification', 'User', 'Profile', 'SavedJob'],
  endpoints: () => ({}),
});
