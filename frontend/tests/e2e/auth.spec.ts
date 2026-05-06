import { test, expect } from '@playwright/test';
import { installMocks } from './fixtures/mockApi';

/**
 * Login flow: enter phone → request OTP → verify OTP → land on jobseeker
 * dashboard. Wrong-code path verifies the error surface. The mock backend
 * accepts only the magic code "123456".
 */
test.describe('Auth - login', () => {
  test('full OTP login lands the user on the jobseeker dashboard', async ({ page }) => {
    await installMocks(page, 'jobseeker');

    await page.goto('/login');
    await page.getByLabel('Phone number').fill('+919900099999');
    await page.getByTestId('request-otp-btn').click();

    await expect(page.getByLabel('Verification code')).toBeVisible();
    await page.getByLabel('Verification code').fill('123456');
    await page.getByTestId('verify-otp-btn').click();

    await expect(page).toHaveURL('/dashboard');
    await expect(page.getByRole('heading', { name: /welcome/i })).toBeVisible();
  });

  test('rejected OTP shows an error message', async ({ page }) => {
    await installMocks(page, 'jobseeker');

    await page.goto('/login');
    await page.getByLabel('Phone number').fill('+919900099999');
    await page.getByTestId('request-otp-btn').click();
    await page.getByLabel('Verification code').fill('000000');
    await page.getByTestId('verify-otp-btn').click();

    await expect(page.getByRole('alert')).toContainText(/invalid|expired/i);
  });

  test('client-side validation blocks an empty phone', async ({ page }) => {
    await page.goto('/login');
    await page.getByTestId('request-otp-btn').click();
    await expect(page.getByText(/valid international phone/i)).toBeVisible();
  });
});

test.describe('Auth - register', () => {
  test('registering with role=Employer routes to /employer', async ({ page }) => {
    await installMocks(page, 'employer');

    await page.goto('/register');
    await page.getByTestId('role-employer').click();
    await page.getByLabel('Full name').fill('Acme Hiring');
    await page.getByLabel('Phone number').fill('+919900088888');
    await page.getByTestId('submit-register').click();

    await expect(page).toHaveURL('/employer');
    await expect(page.getByRole('heading')).toContainText(/NearJobs Co|dashboard/i);
  });
});
