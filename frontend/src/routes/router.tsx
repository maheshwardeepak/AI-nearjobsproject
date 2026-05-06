import { createBrowserRouter } from 'react-router-dom';

import { RootLayout } from '@/components/layout/RootLayout';
import { HomePage } from '@/pages/HomePage';
import { NotFoundPage } from '@/pages/NotFoundPage';
import { LoginPage } from '@/pages/LoginPage';
import { RegisterPage } from '@/pages/RegisterPage';
import { JobsFeedPage } from '@/pages/JobsFeedPage';
import { JobDetailsPage } from '@/pages/JobDetailsPage';
import { NotificationsPage } from '@/pages/NotificationsPage';
import { ProtectedRoute } from '@/routes/ProtectedRoute';

import { JobseekerDashboardPage } from '@/pages/jobseeker/JobseekerDashboardPage';
import { JobseekerApplicationsPage } from '@/pages/jobseeker/JobseekerApplicationsPage';
import { SavedJobsPage } from '@/pages/jobseeker/SavedJobsPage';
import { JobseekerProfilePage } from '@/pages/jobseeker/JobseekerProfilePage';

import { EmployerDashboardPage } from '@/pages/employer/EmployerDashboardPage';
import { EmployerJobsPage } from '@/pages/employer/EmployerJobsPage';
import { JobFormPage } from '@/pages/employer/JobFormPage';
import { EmployerApplicantsPage } from '@/pages/employer/EmployerApplicantsPage';
import { EmployerProfilePage } from '@/pages/employer/EmployerProfilePage';

import { AdminDashboardPage } from '@/pages/admin/AdminDashboardPage';
import { AdminJobsPage } from '@/pages/admin/AdminJobsPage';
import { AdminUsersPage } from '@/pages/admin/AdminUsersPage';
import { AdminReportsPage } from '@/pages/admin/AdminReportsPage';

export const router = createBrowserRouter([
  {
    path: '/',
    element: <RootLayout />,
    errorElement: <NotFoundPage />,
    children: [
      { index: true, element: <HomePage /> },

      // Public auth
      { path: 'login', element: <LoginPage /> },
      { path: 'register', element: <RegisterPage /> },

      // Public job browsing
      { path: 'jobs', element: <JobsFeedPage /> },
      { path: 'jobs/:slug', element: <JobDetailsPage /> },

      // Notifications (any authenticated)
      {
        path: 'notifications',
        element: (
          <ProtectedRoute>
            <NotificationsPage />
          </ProtectedRoute>
        ),
      },

      // Jobseeker
      {
        path: 'dashboard',
        element: (
          <ProtectedRoute roles={['JOBSEEKER']}>
            <JobseekerDashboardPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'jobseeker/applications',
        element: (
          <ProtectedRoute roles={['JOBSEEKER']}>
            <JobseekerApplicationsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'jobseeker/saved',
        element: (
          <ProtectedRoute roles={['JOBSEEKER']}>
            <SavedJobsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'jobseeker/profile',
        element: (
          <ProtectedRoute roles={['JOBSEEKER']}>
            <JobseekerProfilePage />
          </ProtectedRoute>
        ),
      },

      // Employer
      {
        path: 'employer',
        element: (
          <ProtectedRoute roles={['EMPLOYER']}>
            <EmployerDashboardPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'employer/jobs',
        element: (
          <ProtectedRoute roles={['EMPLOYER']}>
            <EmployerJobsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'employer/jobs/new',
        element: (
          <ProtectedRoute roles={['EMPLOYER']}>
            <JobFormPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'employer/jobs/:id',
        element: (
          <ProtectedRoute roles={['EMPLOYER']}>
            <JobFormPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'employer/jobs/:jobId/applicants',
        element: (
          <ProtectedRoute roles={['EMPLOYER']}>
            <EmployerApplicantsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'employer/profile',
        element: (
          <ProtectedRoute roles={['EMPLOYER']}>
            <EmployerProfilePage />
          </ProtectedRoute>
        ),
      },

      // Admin
      {
        path: 'admin',
        element: (
          <ProtectedRoute roles={['ADMIN']}>
            <AdminDashboardPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'admin/jobs',
        element: (
          <ProtectedRoute roles={['ADMIN']}>
            <AdminJobsPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'admin/users',
        element: (
          <ProtectedRoute roles={['ADMIN']}>
            <AdminUsersPage />
          </ProtectedRoute>
        ),
      },
      {
        path: 'admin/reports',
        element: (
          <ProtectedRoute roles={['ADMIN']}>
            <AdminReportsPage />
          </ProtectedRoute>
        ),
      },

      { path: '*', element: <NotFoundPage /> },
    ],
  },
]);
