import { PlaywrightTestConfig, defineConfig, devices } from '@playwright/test';

const BACKEND_PORT = 8090;
const WEB_PORT = 4300;

export type E2eDatabase = 'h2' | 'postgres';

export function e2eConfig(database: E2eDatabase): PlaywrightTestConfig {
  const onPostgres = database === 'postgres';
  process.env['E2E_DATABASE'] = database;
  return defineConfig({
    testDir: './e2e',
    outputDir: `test-results${onPostgres ? '-postgres' : ''}`,
    fullyParallel: false,
    workers: 1,
    forbidOnly: !!process.env['CI'],
    retries: process.env['CI'] ? 1 : 0,
    reporter: process.env['CI'] ? [['list'], ['html', { open: 'never' }]] : 'list',
    use: {
      baseURL: `http://localhost:${WEB_PORT}`,
      locale: 'pl-PL',
      trace: 'retain-on-failure',
      screenshot: 'only-on-failure',
    },
    projects: [
      {
        name: 'chromium',
        use: { ...devices['Desktop Chrome'], viewport: { width: 1440, height: 960 } },
      },
    ],
    webServer: [
      {
        command: `node e2e/start-backend.mjs ${BACKEND_PORT} ${database}`,
        url: `http://localhost:${BACKEND_PORT}/actuator/health`,
        reuseExistingServer: !process.env['CI'] && !onPostgres,
        timeout: onPostgres ? 240_000 : 120_000,
      },
      {
        command: `npx ng serve books --port ${WEB_PORT} --proxy-config e2e/proxy.e2e.json`,
        url: `http://localhost:${WEB_PORT}/books/`,
        reuseExistingServer: !process.env['CI'],
        timeout: 180_000,
      },
    ],
  });
}
