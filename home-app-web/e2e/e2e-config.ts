import { PlaywrightTestConfig, defineConfig, devices } from '@playwright/test';

const MODULES = {
  books: {
    backendPort: 8090,
    webPort: 4300,
    testDir: './e2e',
    testIgnore: ['**/e2e/finance/**', '**/e2e/organizer/**', '**/e2e/sport/**', '**/e2e/trips/**'],
  },
  finance: { backendPort: 8094, webPort: 4301, testDir: './e2e/finance', testIgnore: [] },
  organizer: { backendPort: 8096, webPort: 4302, testDir: './e2e/organizer', testIgnore: [] },
  sport: { backendPort: 8098, webPort: 4303, testDir: './e2e/sport', testIgnore: [] },
  trips: { backendPort: 8100, webPort: 4304, testDir: './e2e/trips', testIgnore: [] },
};

export type E2eDatabase = 'h2' | 'postgres';
export type E2eModule = keyof typeof MODULES;

export function e2eConfig(
  database: E2eDatabase,
  module: E2eModule = 'books',
): PlaywrightTestConfig {
  const { backendPort, webPort, testDir, testIgnore } = MODULES[module];
  const onPostgres = database === 'postgres';
  process.env['E2E_DATABASE'] = database;
  return defineConfig({
    testDir,
    testIgnore,
    outputDir: `test-results${onPostgres ? '-postgres' : ''}`,
    fullyParallel: false,
    workers: 1,
    forbidOnly: !!process.env['CI'],
    retries: process.env['CI'] ? 1 : 0,
    reporter: process.env['CI'] ? [['list'], ['html', { open: 'never' }]] : 'list',
    use: {
      baseURL: `http://localhost:${webPort}`,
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
        command: `node e2e/start-backend.mjs ${backendPort} ${database} ${module}`,
        url: `http://localhost:${backendPort}/actuator/health`,
        reuseExistingServer: !process.env['CI'] && !onPostgres,
        timeout: onPostgres ? 240_000 : 120_000,
      },
      {
        command: `npx ng serve ${module} --port ${webPort} --proxy-config e2e/proxy.${module}.json`,
        url: `http://localhost:${webPort}/${module}/`,
        reuseExistingServer: !process.env['CI'],
        timeout: 180_000,
      },
    ],
  });
}
