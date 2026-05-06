import { api } from './baseApi';
import type { ApiResponse, NotificationResponse, PageResponse } from './types';

export const notificationsApi = api.injectEndpoints({
  endpoints: (build) => ({
    listNotifications: build.query<
      PageResponse<NotificationResponse>,
      { unread?: boolean; page?: number; size?: number } | void
    >({
      query: (p) => ({ url: '/notifications', params: p ?? undefined }),
      providesTags: ['Notification'],
    }),
    unreadCount: build.query<ApiResponse<{ count: number }>, void>({
      query: () => '/notifications/unread-count',
      providesTags: ['Notification'],
    }),
    markRead: build.mutation<ApiResponse<void>, string>({
      query: (id) => ({ url: `/notifications/${id}/read`, method: 'POST' }),
      invalidatesTags: ['Notification'],
    }),
    markAllRead: build.mutation<ApiResponse<{ updated: number }>, void>({
      query: () => ({ url: '/notifications/read-all', method: 'POST' }),
      invalidatesTags: ['Notification'],
    }),
  }),
});

export const {
  useListNotificationsQuery,
  useUnreadCountQuery,
  useMarkReadMutation,
  useMarkAllReadMutation,
} = notificationsApi;
