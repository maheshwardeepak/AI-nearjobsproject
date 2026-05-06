import { test, expect } from '@playwright/test';
import { adminUser, authenticate, installMocks } from './fixtures/mockApi';

test.describe('Admin', () => {
  test.beforeEach(async ({ page }) => {
    await authenticate(page, adminUser());
    await installMocks(page, 'admin');
  });

  test('dashboard renders analytics tiles and counts', async ({ page }) => {
    await page.goto('/admin');
    await expect(page.getByTestId('admin-dashboard-tiles')).toBeVisible();
    await expect(page.getByTestId('analytics-counts')).toBeVisible();
    await expect(page.getByTestId('stat-total-users')).toContainText('103');
    await expect(page.getByTestId('stat-active-jobs')).toContainText('30');
    await expect(page.getByTestId('stat-open-reports')).toContainText('2');
  });

  test('jobs queue shows pending review and approve action', async ({ page }) => {
    await page.goto('/admin/jobs');
    await expect(page.getByTestId('admin-jobs-list')).toBeVisible();
    // The mock returns one PENDING_REVIEW job; the approve button should be visible.
    await expect(page.getByRole('button', { name: /approve/i }).first()).toBeVisible();
  });

  test('users list filters render', async ({ page }) => {
    await page.goto('/admin/users');
    await expect(page.getByTestId('admin-users-list')).toBeVisible();
  });
});

test.describe('Role guards', () => {
  test('jobseeker cannot reach /admin and is redirected home', async ({ page }) => {
    await authenticate(page, {
      id: 'js-1',
      phone: '+910',
      role: 'JOBSEEKER',
      status: 'ACTIVE',
      phoneVerified: true,
      emailVerified: false,
    });
    await installMocks(page, 'jobseeker');
    await page.goto('/admin');
    await expect(page).toHaveURL('/');
  });

  test('anonymous visitors hitting /dashboard are sent to /login', async ({ page }) => {
    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/login$/);
  });
});
