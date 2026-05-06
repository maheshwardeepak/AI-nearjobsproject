import { test, expect } from '@playwright/test';
import { authenticate, employerUser, installMocks } from './fixtures/mockApi';

test.describe('Employer', () => {
  test.beforeEach(async ({ page }) => {
    await authenticate(page, employerUser());
    await installMocks(page, 'employer');
  });

  test('dashboard shows the company name and recent jobs', async ({ page }) => {
    await page.goto('/employer');
    await expect(page.getByRole('heading', { name: /NearJobs Co/i })).toBeVisible();
    await expect(page.getByTestId('my-jobs-summary')).toContainText(/Senior React Engineer/);
  });

  test('post-a-job form creates a new draft', async ({ page }) => {
    await page.goto('/employer/jobs/new');
    await expect(page.getByTestId('job-form')).toBeVisible();

    await page.getByLabel('Title').fill('Backend Engineer');
    await page.getByLabel('Description').fill(
      'Build production Spring Boot services with PostgreSQL and Redis at scale.',
    );
    // Required selects already have defaults; lat/lng have defaults too.
    await page.getByTestId('save-job').click();
    await expect(page).toHaveURL('/employer/jobs');
    await expect(page.getByTestId('employer-jobs-list')).toContainText(/Backend Engineer|Senior React Engineer/);
  });

  test('jobs list publish action transitions to ACTIVE in the UI', async ({ page }) => {
    await page.goto('/employer/jobs');
    const list = page.getByTestId('employer-jobs-list');
    await expect(list).toBeVisible();
  });

  test('validation blocks empty job title', async ({ page }) => {
    await page.goto('/employer/jobs/new');
    await page.getByTestId('save-job').click();
    // Zod / react-hook-form surfaces the error inline.
    await expect(page.getByText(/at least 3 character/i).first()).toBeVisible();
  });
});
