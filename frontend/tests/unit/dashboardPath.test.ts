import { describe, expect, it } from 'vitest';
import { dashboardPathFor } from '@/routes/dashboardPath';

describe('dashboardPathFor', () => {
  it('routes employers to /employer', () => {
    expect(dashboardPathFor('EMPLOYER')).toBe('/employer');
  });
  it('routes admins to /admin', () => {
    expect(dashboardPathFor('ADMIN')).toBe('/admin');
  });
  it('routes jobseekers to /dashboard', () => {
    expect(dashboardPathFor('JOBSEEKER')).toBe('/dashboard');
  });
  it('falls back to /dashboard when role is undefined', () => {
    expect(dashboardPathFor(undefined)).toBe('/dashboard');
  });
});
