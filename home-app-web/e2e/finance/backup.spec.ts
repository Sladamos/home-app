import { writeFileSync } from 'node:fs';
import { expect, test } from './test';

test('a backup brings back what was removed and forgets what came later', async ({
  page,
  budget,
}, testInfo) => {
  await budget.open();
  await budget.addIncome('Wypłata', '5000', 'Konto');
  await budget.startExpense('Kino', '40', 'Konto');
  await page.getByTestId('part-kind').selectOption({ label: 'Rozrywka' });
  await budget.save();

  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  expect(download.suggestedFilename()).toMatch(/^finance-\d{8}-\d{6}\.json$/);
  const backup = testInfo.outputPath('backup.json');
  await download.saveAs(backup);

  await budget.operation('Kino').click();
  await page.getByTestId('remove').click();
  await expect(budget.operation('Kino')).toHaveCount(0);
  await budget.addIncome('Później', '10', 'Konto');

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('2 operacje');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();

  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');
  await expect(budget.operation('Kino')).toContainText('Rozrywka');
  await expect(budget.operation('Później')).toHaveCount(0);
  await page.reload();
  await expect(page.getByTestId('operation')).toHaveCount(2);
});

test('loading a backup can be given up', async ({ page, budget }, testInfo) => {
  await budget.open();
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  const backup = testInfo.outputPath('backup.json');
  await download.saveAs(backup);
  await budget.addIncome('Wypłata', '5000', 'Konto');

  await page.getByTestId('backup-file').setInputFiles(backup);
  await page.getByRole('alertdialog').getByRole('button', { name: 'Anuluj' }).click();

  await page.reload();
  await expect(budget.operation('Wypłata')).toBeVisible();
});

test('a file that is not a backup changes nothing', async ({ page, budget }, testInfo) => {
  await budget.open();
  await budget.addIncome('Wypłata', '5000', 'Konto');
  const other = testInfo.outputPath('other.json');
  writeFileSync(other, '{"books":[]}', 'utf-8');

  await page.getByTestId('backup-file').setInputFiles(other);

  await expect(page.getByTestId('toast')).toContainText('To nie jest kopia Finansów');
  await expect(page.getByRole('alertdialog')).toHaveCount(0);
  await expect(budget.operation('Wypłata')).toBeVisible();
});
