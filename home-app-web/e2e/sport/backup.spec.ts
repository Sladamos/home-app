import { writeFileSync } from 'node:fs';
import { expect, test } from './test';

test('a backup brings back what was there and forgets what came later', async ({
  page,
  journal,
}, testInfo) => {
  await journal.open('swimming');
  await journal.addSwim('1500', '32:30');
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  expect(download.suggestedFilename()).toMatch(/^sport-.*\.zip$/);
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  await journal.addSwim('2000', '45:00');

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('1 pływanie, 0 pomiarów wagi, 0 pomiarów ciśnienia');
  await expect(question).toContainText('2 pływania');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();

  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');
  await expect(journal.row('swim', '1500 m')).toBeVisible();
  await expect(journal.row('swim', '2000 m')).toHaveCount(0);
});

test('a file that is not a backup changes nothing', async ({ page, journal }, testInfo) => {
  await journal.open('swimming');
  await journal.addSwim('1500', '32:30');
  const other = testInfo.outputPath('other.zip');
  writeFileSync(other, 'not a zip', 'utf-8');

  await page.getByTestId('backup-file').setInputFiles(other);

  await expect(page.getByTestId('toast')).toContainText('To nie jest kopia Sportu');
  await expect(journal.row('swim', '1500 m')).toBeVisible();
});

test('the trash is emptied after a question', async ({ page, journal }) => {
  await journal.open('weight');
  await journal.addWeight('80');
  await journal.row('weight', '80,0 kg').getByRole('button').click();
  await page.getByTestId('move-to-trash').click();
  await page.getByTestId('open-trash').click();

  await page.getByTestId('empty-trash').click();
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('Opróżnić kosz?');
  await question.getByRole('button', { name: 'Opróżnij' }).click();

  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await expect(page.getByTestId('toast')).toContainText('Opróżniono kosz');
});
