import { writeFileSync } from 'node:fs';
import { expect, test } from './test';

test('a backup brings back what was removed and forgets what came later', async ({
  page,
  agenda,
}, testInfo) => {
  await agenda.open();
  await agenda.add('kran');
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  expect(download.suggestedFilename()).toMatch(/^organizer-.*\.json$/);
  const backup = testInfo.outputPath('backup.json');
  await download.saveAs(backup);
  await agenda.add('później');

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('1 zadanie, 0 gwarancji');
  await expect(question).toContainText('2 zadania');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();

  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');
  await expect(agenda.undated('Kran')).toBeVisible();
  await expect(agenda.undated('Później')).toHaveCount(0);
});

test('a file that is not a backup changes nothing', async ({ page, agenda }, testInfo) => {
  await agenda.open();
  await agenda.add('kran');
  const other = testInfo.outputPath('other.json');
  writeFileSync(other, '{"books":[]}', 'utf-8');

  await page.getByTestId('backup-file').setInputFiles(other);

  await expect(page.getByTestId('toast')).toContainText('To nie jest kopia Organizera');
  await expect(agenda.undated('Kran')).toBeVisible();
});
