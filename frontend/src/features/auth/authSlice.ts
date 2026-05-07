import { createSlice } from '@reduxjs/toolkit';
import type { PayloadAction } from '@reduxjs/toolkit';

export type Role = 'JOBSEEKER' | 'EMPLOYER' | 'ADMIN';

export type AuthUser = {
  id: string;
  phone?: string;
  email?: string;
  fullName?: string;
  role: "JOBSEEKER" | "EMPLOYER" | "ADMIN";
  status?: string;
  phoneVerified?: boolean;
  emailVerified?: boolean;
  locale?: string;
};

export interface AuthState {
  user: AuthUser | null;
  accessToken: string | null;
  refreshToken: string | null;
}

const STORAGE_KEY = 'nj.auth';

function loadInitial(): AuthState {
  if (typeof window === 'undefined') {
    return { user: null, accessToken: null, refreshToken: null };
  }
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return { user: null, accessToken: null, refreshToken: null };
    const parsed = JSON.parse(raw) as AuthState;
    return parsed;
  } catch {
    return { user: null, accessToken: null, refreshToken: null };
  }
}

function persist(state: AuthState) {
  if (typeof window === 'undefined') return;
  if (state.accessToken) {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } else {
    window.localStorage.removeItem(STORAGE_KEY);
  }
}

const slice = createSlice({
  name: 'auth',
  initialState: loadInitial(),
  reducers: {
    tokensReceived(
      state,
      action: PayloadAction<{ accessToken: string; refreshToken: string; user?: AuthUser }>,
    ) {
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      if (action.payload.user) state.user = action.payload.user;
      persist(state);
    },
    userLoaded(state, action: PayloadAction<AuthUser>) {
      state.user = action.payload;
      persist(state);
    },
    tokensCleared(state) {
      state.user = null;
      state.accessToken = null;
      state.refreshToken = null;
      persist(state);
    },
  },
});

export const { tokensReceived, tokensCleared, userLoaded } = slice.actions;
export const authReducer = slice.reducer;
