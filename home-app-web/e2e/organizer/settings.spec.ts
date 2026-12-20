import { expect, test } from './test';

test('one button in the settings downloads the backup of everything', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('settings-open').click();
  const downloading = page.waitForEvent('download');

  await page.getByTestId('whole-backup').click();

  const download = await downloading;
  expect(download.suggestedFilename()).toMatch(/^homeapp-.*\.zip$/);
  await expect(page.getByTestId('toast')).toContainText('Kopia jest w pobranych plikach');
});

test('modules are turned on in the settings and work after a restart', async ({ page, agenda }) => {
  const choice = '**/api/core/module-choice';
  const organizer = {
    id: 'organizer',
    names: { pl: 'Organizer', en: 'Organizer' },
    version: '1.2.0',
    requiredCore: '2.5.0',
    installed: true,
    downloadBytes: 0,
    chosen: true,
    available: true,
  };
  const finance = {
    ...organizer,
    id: 'finance',
    names: { pl: 'Finanse', en: 'Finance' },
    installed: false,
    downloadBytes: 4_200_000,
    chosen: false,
  };
  const view = { available: true, downloadableKnown: true, restartNeeded: false };
  await page.route(choice, (route) =>
    route.fulfill({ json: { ...view, modules: [finance, organizer] } }),
  );
  await page.route(`${choice}/modules/finance`, (route) =>
    route.fulfill({
      json: {
        ...view,
        restartNeeded: true,
        modules: [{ ...finance, installed: true, chosen: true }, organizer],
      },
    }),
  );
  await page.route(`${choice}/restart`, (route) => route.fulfill({ status: 202 }));
  await agenda.open();
  await page.getByTestId('settings-open').click();

  await page.getByRole('switch', { name: /Finanse/ }).click();
  await expect(page.getByRole('switch', { name: /Finanse/ })).toBeChecked();
  await page.getByTestId('restart').click();

  await expect(page.getByTestId('restarting')).toBeVisible();
});

test('reminders are set in the settings and kept at once', async ({ page, agenda }) => {
  await agenda.open();
  await expect(page.getByTestId('open-tasks')).toBeVisible();
  await expect(page.getByTestId('open-reminders')).toHaveCount(0);
  await page.getByTestId('settings-open').click();
  await page.getByTestId('reminder-hour').click();
  await page.getByTestId('hour-07').click();
  await page.getByTestId('minute-30').click();
  const saved = page.waitForResponse(
    (response) =>
      response.url().endsWith('/api/organizer/settings') &&
      response.request().method() === 'PUT' &&
      !response.request().postDataJSON().desktopNotices,
  );
  await page.getByTestId('desktop-notices').uncheck();
  await saved;

  await page.reload();
  await expect(page.getByTestId('reminder-hour')).toContainText('07:30');
  await expect(page.getByTestId('desktop-notices')).not.toBeChecked();
});

test('a reminder setting that was not saved goes back', async ({ page, agenda }) => {
  await agenda.open('settings');
  await page.route('**/api/organizer/settings', (route) => route.abort());
  await page.getByTestId('desktop-notices').click();

  await expect(page.getByTestId('toast')).toContainText('Brak połączenia');
  await expect(page.getByTestId('desktop-notices')).toBeChecked();
});

test('quiet hours can be moved and turned off', async ({ page, agenda }) => {
  const saved = () =>
    page.waitForResponse(
      (response) =>
        response.url().endsWith('/api/organizer/settings') && response.request().method() === 'PUT',
    );
  await agenda.open('settings');
  await page.getByTestId('quiet-from').click();
  await page.getByTestId('hour-23').click();
  const moved = saved();
  await page.getByTestId('minute-30').click();
  expect((await moved).ok()).toBe(true);
  await page.reload();
  await expect(page.getByTestId('quiet-from')).toContainText('23:30');

  const typed = saved();
  await page.getByTestId('quiet-from').click();
  await page.keyboard.type('2115');
  await page.keyboard.press('Enter');
  expect((await typed).request().postDataJSON().quietHours.from).toContain('21:15');
  await expect(page.getByTestId('quiet-from')).toContainText('21:15');

  const turnedOff = saved();
  await page.getByTestId('quiet-hours').uncheck();
  expect((await turnedOff).ok()).toBe(true);
  await expect(page.getByTestId('quiet-from')).toHaveCount(0);
  await page.reload();
  await expect(page.getByTestId('quiet-hours')).not.toBeChecked();
});
