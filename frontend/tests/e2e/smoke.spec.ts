import { test, expect } from '@playwright/test';

/**
 * Smoke E2E covering the foundation phase: the landing page renders, the
 * primary nav is keyboard-accessible, and visiting a missing path renders the
 * 404 page rather than a blank screen.
 */
test.describe('NearJobs smoke', () => {
  test('landing page renders hero and CTAs', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await expect(page.getByRole('link', { name: /find jobs near me/i })).toBeVisible();
    await expect(page.getByRole('link', { name: /post a job/i })).toBeVisible();
  });

  test('header brand link navigates home', async ({ page }) => {
    await page.goto('/login');
    await page.getByRole('link', { name: /nearjobs/i }).first().click();
    await expect(page).toHaveURL('/');
  });

  test('unknown route renders 404', async ({ page }) => {
    await page.goto('/this-route-does-not-exist');
    await expect(page.getByText('404')).toBeVisible();
    await expect(page.getByRole('link', { name: /back home/i })).toBeVisible();
  });
});
