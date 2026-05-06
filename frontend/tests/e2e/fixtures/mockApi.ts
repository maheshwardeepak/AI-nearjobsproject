import type { Page, Route } from '@playwright/test';

/**
 * Lightweight in-memory mock for the NearJobs backend used by Playwright
 * tests. Routes are matched against {@code /api/v1/...} URLs and resolved
 * with hand-crafted JSON. Mutations update the mock state so subsequent
 * GETs reflect the change — enough fidelity for end-to-end UI flow tests
 * without standing up the real backend.
 */
export interface MockState {
  user: ReturnType<typeof seekerUser>;
  notifications: { count: number };
  applications: Array<Record<string, unknown>>;
  savedJobs: Array<Record<string, unknown>>;
  jobs: Array<Record<string, unknown>>;
  reports: Array<Record<string, unknown>>;
}

export function seekerUser() {
  return {
    id: '11111111-1111-1111-1111-111111111111',
    phone: '+919900099999',
    email: 'seeker@nj.test',
    fullName: 'Test Seeker',
    role: 'JOBSEEKER' as const,
    status: 'ACTIVE' as const,
    phoneVerified: true,
    emailVerified: false,
    locale: 'en',
  };
}

export function employerUser() {
  return {
    id: '22222222-2222-2222-2222-222222222222',
    phone: '+919900088888',
    email: 'employer@nj.test',
    fullName: 'Test Employer',
    role: 'EMPLOYER' as const,
    status: 'ACTIVE' as const,
    phoneVerified: true,
    emailVerified: true,
    locale: 'en',
  };
}

export function adminUser() {
  return {
    id: '33333333-3333-3333-3333-333333333333',
    phone: '+919900077777',
    email: 'admin@nj.test',
    fullName: 'Test Admin',
    role: 'ADMIN' as const,
    status: 'ACTIVE' as const,
    phoneVerified: true,
    emailVerified: true,
    locale: 'en',
  };
}

const BASE = '**/api/v1';

function json(route: Route, body: unknown, status = 200) {
  return route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify(body),
  });
}

function pageOf<T>(items: T[]): Record<string, unknown> {
  return {
    items,
    page: 0,
    size: 20,
    total: items.length,
    totalPages: items.length > 0 ? 1 : 0,
    hasNext: false,
    hasPrev: false,
  };
}

export function sampleJob(overrides: Record<string, unknown> = {}) {
  return {
    id: 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    employerId: 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee',
    companyName: 'NearJobs Co',
    title: 'Senior React Engineer',
    slug: 'senior-react-engineer-abc123',
    description: 'Build production React applications for NearJobs.',
    skillsRequired: ['react', 'typescript', 'redux'],
    jobType: 'FULL_TIME',
    workMode: 'ONSITE',
    experienceMin: 3,
    experienceMax: 8,
    salaryMin: 80000,
    salaryMax: 120000,
    salaryPeriod: 'MONTHLY',
    currency: 'INR',
    location: { latitude: 19.076, longitude: 72.8777 },
    city: 'Mumbai',
    vacancies: 1,
    status: 'ACTIVE',
    viewCount: 42,
    applicationCount: 5,
    publishedAt: '2026-05-01T00:00:00Z',
    distanceMeters: 1500,
    ...overrides,
  };
}

/**
 * Install the standard mock backend on a Page. Tests pass a {@code role}
 * so the mock returns matching identities. All mutations are tracked in
 * the closed-over state record.
 */
export async function installMocks(
  page: Page,
  role: 'jobseeker' | 'employer' | 'admin' | 'anonymous' = 'jobseeker',
): Promise<MockState> {
  const state: MockState = {
    user:
      role === 'employer'
        ? (employerUser() as ReturnType<typeof seekerUser>)
        : role === 'admin'
        ? (adminUser() as ReturnType<typeof seekerUser>)
        : seekerUser(),
    notifications: { count: 2 },
    applications: [],
    savedJobs: [],
    jobs: [sampleJob()],
    reports: [],
  };

  // ---------- Auth ----------
  await page.route(`${BASE}/auth/otp/request`, (r) =>
    json(r, {
      success: true,
      data: { target: '*****99999', expiresInSeconds: 600, maxAttempts: 5 },
      message: 'OTP sent',
    }, 202),
  );

  await page.route(`${BASE}/auth/otp/verify`, async (r) => {
    const body = JSON.parse(r.request().postData() ?? '{}');
    if (body.code !== '123456') {
      return json(r, { code: 'unauthorized', detail: 'Invalid or expired OTP' }, 401);
    }
    return json(r, {
      accessToken: 'mock-access-token',
      refreshToken: 'mock-refresh-token',
      expiresInSeconds: 900,
      user: state.user,
    });
  });

  await page.route(`${BASE}/auth/register`, async (r) => {
    const body = JSON.parse(r.request().postData() ?? '{}');
    state.user = { ...state.user, role: body.role, fullName: body.fullName, phone: body.phone };
    return json(r, {
      accessToken: 'mock-access-token',
      refreshToken: 'mock-refresh-token',
      expiresInSeconds: 900,
      user: state.user,
    }, 201);
  });

  await page.route(`${BASE}/auth/me`, (r) => json(r, state.user));

  await page.route(`${BASE}/auth/logout`, (r) =>
    json(r, { success: true, message: 'Signed out' }),
  );

  // ---------- User profile ----------
  await page.route(`${BASE}/users/me`, (r) => json(r, state.user));

  await page.route(`${BASE}/jobseekers/me/profile`, (r) =>
    json(r, {
      id: 'pppppppp-pppp-pppp-pppp-pppppppppppp',
      userId: state.user.id,
      headline: 'Senior engineer',
      bio: '',
      skills: ['react', 'typescript'],
      experienceYears: 5,
      preferredRadiusKm: 25,
      preferredJobTypes: [],
      availability: 'FLEXIBLE',
      languages: ['en'],
      city: 'Mumbai',
    }),
  );

  await page.route(`${BASE}/employers/me/profile`, (r) =>
    json(r, {
      id: 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee',
      userId: state.user.id,
      companyName: 'NearJobs Co',
      verified: true,
      city: 'Mumbai',
      industry: 'SaaS',
      companySize: 'SMALL',
    }),
  );

  // ---------- Jobs ----------
  await page.route(new RegExp(`${BASE.replace('**', '.*')}/jobs/search.*`), (r) =>
    json(r, pageOf(state.jobs.map((j) => ({
      id: j.id,
      slug: j.slug,
      title: j.title,
      city: j.city,
      jobType: j.jobType,
      workMode: j.workMode,
      salaryMin: j.salaryMin,
      salaryMax: j.salaryMax,
      currency: j.currency,
      employerId: j.employerId,
      companyName: j.companyName,
      distanceMeters: j.distanceMeters,
      relevanceScore: 0.8,
      publishedAt: j.publishedAt,
    })))),
  );

  await page.route(new RegExp(`${BASE.replace('**', '.*')}/jobs/[^/]+/by-slug$`), (r) =>
    json(r, state.jobs[0]),
  );

  await page.route(`${BASE}/employers/me/jobs**`, (r) =>
    json(r, pageOf(state.jobs)),
  );

  await page.route(`${BASE}/jobs`, async (r) => {
    if (r.request().method() === 'POST') {
      const body = JSON.parse(r.request().postData() ?? '{}');
      const created = sampleJob({
        id: 'new-job-' + state.jobs.length,
        slug: 'new-job-' + state.jobs.length,
        title: body.title,
        status: 'DRAFT',
      });
      state.jobs = [created, ...state.jobs];
      return json(r, created, 201);
    }
    return json(r, { code: 'not_found' }, 404);
  });

  await page.route(new RegExp(`${BASE.replace('**', '.*')}/jobs/[^/]+/publish$`), (r) => {
    if (state.jobs[0]) state.jobs[0] = { ...state.jobs[0], status: 'ACTIVE' };
    return json(r, { ...state.jobs[0], status: 'ACTIVE' });
  });

  // ---------- Applications ----------
  await page.route(new RegExp(`${BASE.replace('**', '.*')}/jobs/[^/]+/apply$`), async (r) => {
    const exists = state.applications.length > 0;
    if (exists) {
      return json(r, { code: 'conflict', detail: 'You have already applied to this job' }, 409);
    }
    const created = {
      id: 'app-1',
      jobId: state.jobs[0].id,
      jobTitle: state.jobs[0].title,
      jobseekerId: 'pppppppp-pppp-pppp-pppp-pppppppppppp',
      status: 'SUBMITTED',
      statusHistory: [],
      appliedAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    state.applications.push(created);
    return json(r, created, 201);
  });

  await page.route(`${BASE}/jobseekers/me/applications**`, (r) =>
    json(r, pageOf(state.applications)),
  );

  await page.route(`${BASE}/employers/me/applications**`, (r) =>
    json(r, pageOf(state.applications)),
  );

  // ---------- Saved jobs ----------
  await page.route(`${BASE}/jobseekers/me/saved-jobs**`, async (r) => {
    if (r.request().method() === 'GET') return json(r, pageOf(state.savedJobs));
    return json(r, { code: 'not_found' }, 404);
  });

  await page.route(new RegExp(`${BASE.replace('**', '.*')}/jobseekers/me/saved-jobs/[^/]+$`), async (r) => {
    if (r.request().method() === 'POST') {
      const created = {
        id: 'saved-1',
        savedAt: new Date().toISOString(),
        job: state.jobs[0],
      };
      state.savedJobs.push(created);
      return json(r, created, 201);
    }
    if (r.request().method() === 'DELETE') {
      state.savedJobs = [];
      return json(r, { success: true, message: 'Removed' });
    }
    return json(r, { code: 'method_not_allowed' }, 405);
  });

  // ---------- Notifications ----------
  await page.route(`${BASE}/notifications/unread-count`, (r) =>
    json(r, { success: true, data: { count: state.notifications.count } }),
  );

  await page.route(`${BASE}/notifications**`, async (r) => {
    if (r.request().method() === 'GET' && !r.request().url().includes('/read')) {
      return json(r, pageOf([
        {
          id: 'n-1',
          type: 'APPLICATION_STATUS_CHANGED',
          title: 'Application update: SHORTLISTED',
          body: 'You were shortlisted',
          payload: {},
          channel: 'IN_APP',
          delivered: true,
          createdAt: new Date().toISOString(),
        },
      ]));
    }
    return json(r, { success: true });
  });

  await page.route(`${BASE}/notifications/read-all`, (r) => {
    state.notifications.count = 0;
    return json(r, { success: true, data: { updated: 1 } });
  });

  // ---------- Admin ----------
  await page.route(`${BASE}/admin/analytics`, (r) =>
    json(r, {
      users: { ACTIVE: 100, SUSPENDED: 2, DELETED: 1 },
      usersByRole: { JOBSEEKER: 80, EMPLOYER: 20, ADMIN: 3 },
      jobs: { ACTIVE: 30, PENDING_REVIEW: 5, CLOSED: 10, DRAFT: 2, PAUSED: 1, REJECTED: 1 },
      applications: { SUBMITTED: 15, VIEWED: 8, SHORTLISTED: 3, INTERVIEW_SCHEDULED: 1, HIRED: 2, REJECTED: 4, WITHDRAWN: 1 },
      reports: { OPEN: 2, REVIEWING: 1, RESOLVED: 5, DISMISSED: 1 },
      activeJobs: 30,
      verifiedEmployers: 15,
      totalJobs: 49,
      totalUsers: 103,
      totalApplications: 34,
      openReports: 2,
    }),
  );

  await page.route(`${BASE}/admin/jobs**`, (r) => json(r, pageOf(state.jobs.map((j) => ({ ...j, status: 'PENDING_REVIEW' })))));
  await page.route(`${BASE}/admin/users**`, (r) => json(r, pageOf([state.user])));
  await page.route(`${BASE}/admin/reports**`, (r) => json(r, pageOf(state.reports)));

  await page.route(new RegExp(`${BASE.replace('**', '.*')}/admin/jobs/[^/]+/(approve|reject)$`), (r) => {
    state.jobs[0] = { ...state.jobs[0], status: r.request().url().endsWith('approve') ? 'ACTIVE' : 'REJECTED' };
    return json(r, state.jobs[0]);
  });

  return state;
}

/**
 * Pre-load the auth slice into localStorage so the app boots already
 * authenticated as the given user. The tokens themselves are never
 * inspected by the mock backend, so any string works.
 */
export async function authenticate(page: Page, user: ReturnType<typeof seekerUser>) {
  await page.addInitScript((u) => {
    window.localStorage.setItem(
      'nj.auth',
      JSON.stringify({
        user: u,
        accessToken: 'mock-access-token',
        refreshToken: 'mock-refresh-token',
      }),
    );
  }, user);
}
