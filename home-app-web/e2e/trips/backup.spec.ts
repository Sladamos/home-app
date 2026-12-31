import { writeFileSync } from 'node:fs';
import { expect, test } from './test';

test('a backup brings back what was there and forgets what came later', async ({
  page,
  planner,
}, testInfo) => {
  await planner.planTrip('Kraków');
  await planner.open();
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  expect(download.suggestedFilename()).toMatch(/^trips-.*\.zip$/);
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  await planner.planTrip('Gdańsk');
  await page.reload();
  await expect(page.getByTestId('trip-card')).toHaveCount(2);

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText(': 1 wycieczka.');
  await expect(question).toContainText('Teraz: 2 wycieczki.');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();

  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');
  await expect(page.getByTestId('trip-card')).toHaveText([/Kraków/]);
});

test('a file that is not a backup changes nothing', async ({ page, planner }, testInfo) => {
  await planner.planTrip('Kraków');
  await planner.open();
  const other = testInfo.outputPath('other.zip');
  writeFileSync(other, 'not a zip', 'utf-8');

  await page.getByTestId('backup-file').setInputFiles(other);

  await expect(page.getByTestId('toast')).toContainText('To nie jest kopia Wycieczek');
  await expect(page.getByTestId('trip-card')).toHaveText([/Kraków/]);
});
