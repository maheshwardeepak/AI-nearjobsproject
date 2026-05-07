var __assign = (this && this.__assign) || function () {
    __assign = Object.assign || function(t) {
        for (var s, i = 1, n = arguments.length; i < n; i++) {
            s = arguments[i];
            for (var p in s) if (Object.prototype.hasOwnProperty.call(s, p))
                t[p] = s[p];
        }
        return t;
    };
    return __assign.apply(this, arguments);
};
var _a;
import { defineConfig, devices } from '@playwright/test';
var baseURL = (_a = process.env.PLAYWRIGHT_BASE_URL) !== null && _a !== void 0 ? _a : 'http://localhost:5173';
export default defineConfig({
    testDir: './tests/e2e',
    fullyParallel: true,
    forbidOnly: !!process.env.CI,
    retries: process.env.CI ? 2 : 0,
    workers: process.env.CI ? 2 : undefined,
    reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
    timeout: 30000,
    expect: { timeout: 7500 },
    use: {
        baseURL: baseURL,
        trace: 'on-first-retry',
        screenshot: 'only-on-failure',
        video: 'retain-on-failure',
    },
    projects: [
        { name: 'chromium', use: __assign({}, devices['Desktop Chrome']) },
        { name: 'firefox', use: __assign({}, devices['Desktop Firefox']) },
        { name: 'webkit', use: __assign({}, devices['Desktop Safari']) },
    ],
    webServer: process.env.PLAYWRIGHT_NO_SERVER
        ? undefined
        : {
            command: 'npm run preview -- --port 5173',
            url: baseURL,
            reuseExistingServer: !process.env.CI,
            timeout: 120000,
        },
});
