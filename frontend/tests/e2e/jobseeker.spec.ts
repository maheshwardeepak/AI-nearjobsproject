import { test, expect } from '@playwright/test';
import { authenticate, installMocks, seekerUser } from './fixtures/mockApi';

test.describe('Jobseeker', () => {
  test.beforeEach(async ({ page }) => {
    await authenticate(page, seekerUser());
    await installMocks(page, 'jobseeker');
  });

  test('jobs feed renders search results', async ({ page }) => {
    await page.goto('/jobs');
    await expect(page.getByRole('heading', { name: /find jobs near you/i })).toBeVisible();
    await expect(page.getByTestId('jobs-grid').getByTestId('job-card').first()).toBeVisible();
    await expect(page.getByText(/Senior React Engineer/)).toBeVisible();
  });

  test('clicking a job loads details and lets the user apply once', async ({ page }) => {
    await page.goto('/jobs');
    await page.getByText(/Senior React Engineer/).click();

    // Job details page
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Senior React Engineer');
    await expect(page.getByTestId('apply-form')).toBeVisible();

    // Apply
    await page.getByLabel(/cover letter/i).fill('Excited to contribute.');
    await page.getByTestId('apply-submit').click();
    await expect(page.getByRole('status')).toContainText(/submitted/i);

    // Second apply attempt yields the duplicate-apply 409
    await page.getByTestId('apply-submit').click();
    await expect(page.getByRole('status')).toContainText(/already applied/i);
  });

  test('save and unsave from the job details page', async ({ page }) => {
    await page.goto('/jobs');
    await page.getByText(/Senior React Engineer/).click();
    const toggle = page.getByTestId('save-toggle');
    await expect(toggle).toContainText(/save/i);
    await toggle.click();
    await expect(toggle).toContainText(/unsave/i);
    await toggle.click();
    await expect(toggle).toContainText(/save/i);
  });

  test('profile form saves edits', async ({ page }) => {
    await page.goto('/jobseeker/profile');
    await expect(page.getByTestId('jobseeker-profile-form')).toBeVisible();
    await page.getByLabel(/headline/i).fill('Lead React engineer');
    await page.getByTestId('save-profile').click();
    await expect(page.getByRole('status')).toContainText(/saved/i);
  });

  test('notification bell shows the unread count from the API', async ({ page }) => {
    await page.goto('/dashboard');
    await expect(page.getByTestId('notif-bell-badge')).toContainText('2');
  });

  test('notifications page mark-all-read clears the badge', async ({ page }) => {
    await page.goto('/notifications');
    await page.getByTestId('mark-all-read').click();
    // After mark-all-read the bell polls every 30s; force a navigation to refetch.
    await page.goto('/dashboard');
    await expect(page.getByTestId('notif-bell-badge')).toHaveCount(0);
  });
});
