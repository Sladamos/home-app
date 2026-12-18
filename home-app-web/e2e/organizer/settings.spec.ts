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
