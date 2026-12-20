import { writeFileSync } from 'node:fs';
import { manualFile } from './manual-files';
import { pdf, photo } from './proof-files';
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
  expect(download.suggestedFilename()).toMatch(/^organizer-.*\.zip$/);
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  await agenda.add('później');

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText(
    '1 zadanie, 0 notatek, 0 karteczek, 0 list, 0 gwarancji, 0 sprzętów',
  );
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

test('a backup brings back the files of a warranty removed for good', async ({
  page,
  agenda,
  request,
}, testInfo) => {
  await agenda.open('warranties');
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Pralka');
  await page.getByTestId('proof-files').setInputFiles(pdf('faktura.pdf'));
  await page.getByTestId('period-2').click();
  await page.getByTestId('save').click();
  await expect(agenda.warranty('Pralka')).toBeVisible();
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  const [{ id }] = await (await request.get('/api/organizer/warranties')).json();
  await request.put(`/api/organizer/warranty-trash/${id}`);
  await request.delete('/api/organizer/warranty-trash');

  await page.getByTestId('backup-file').setInputFiles(backup);
  await page.getByRole('alertdialog').getByRole('button', { name: 'Wczytaj kopię' }).click();
  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');

  const details = await agenda.openWarranty('Pralka');
  const invoice = details.getByRole('link', { name: 'faktura.pdf' });
  const sent = await request.get((await invoice.getAttribute('href')) ?? '');
  expect(sent.ok()).toBe(true);
});

test('a backup brings back equipment with its photo and manual', async ({
  page,
  agenda,
  request,
}, testInfo) => {
  await agenda.open('equipment');
  await page.getByTestId('new-equipment').click();
  await page.getByTestId('name').fill('Pralka');
  await page.getByTestId('photo-file').setInputFiles(photo('pralka.png'));
  await expect(page.getByTestId('draft-photo')).toBeVisible();
  await page.getByTestId('manual-file').setInputFiles(manualFile('instrukcja.pdf'));
  await page.getByTestId('save').click();
  await expect(page.getByTestId('equipment-details')).toBeVisible();
  await page.keyboard.press('Escape');
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  const [{ id, photoId }] = await (await request.get('/api/organizer/equipment')).json();
  await request.put(`/api/organizer/equipment-trash/${id}`);
  await request.delete('/api/organizer/equipment-trash');

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('1 sprzęt');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();
  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');

  const shown = await request.get(`/api/organizer/equipment/${id}/photos/${photoId}`);
  expect(shown.ok()).toBe(true);
  await agenda.openEquipment('Pralka');
  await page.getByTestId('manual').click();
  await expect(page.getByTestId('manual-page')).toHaveText('1 / 3');
});
