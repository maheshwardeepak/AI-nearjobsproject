import type { Role } from '@/api/types';

/** Map a role to the right dashboard root. */
export function dashboardPathFor(role: Role | undefined): string {
  switch (role) {
    case 'EMPLOYER': return '/employer';
    case 'ADMIN':    return '/admin';
    case 'JOBSEEKER':
    default:         return '/dashboard';
  }
}
