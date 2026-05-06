import { describe, expect, it, beforeEach } from 'vitest';
import { authReducer, tokensCleared, tokensReceived, userLoaded } from '@/features/auth/authSlice';
import type { AuthState } from '@/features/auth/authSlice';

const empty: AuthState = { user: null, accessToken: null, refreshToken: null };

describe('authSlice', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it('stores tokens and user on tokensReceived', () => {
    const next = authReducer(
      empty,
      tokensReceived({
        accessToken: 'a',
        refreshToken: 'r',
        user: { id: '1', phone: '+9100', role: 'JOBSEEKER' },
      }),
    );
    expect(next.accessToken).toBe('a');
    expect(next.refreshToken).toBe('r');
    expect(next.user?.role).toBe('JOBSEEKER');
    expect(window.localStorage.getItem('nj.auth')).not.toBeNull();
  });

  it('clears all tokens on tokensCleared', () => {
    const populated: AuthState = {
      user: { id: '1', phone: '+9100', role: 'JOBSEEKER' },
      accessToken: 'a',
      refreshToken: 'r',
    };
    const next = authReducer(populated, tokensCleared());
    expect(next).toEqual(empty);
    expect(window.localStorage.getItem('nj.auth')).toBeNull();
  });

  it('updates user via userLoaded', () => {
    const next = authReducer(
      { ...empty, accessToken: 'a' },
      userLoaded({ id: '1', phone: '+9100', role: 'EMPLOYER', fullName: 'Alice' }),
    );
    expect(next.user?.fullName).toBe('Alice');
  });
});
