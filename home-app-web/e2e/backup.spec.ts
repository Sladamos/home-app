import { writeFileSync } from 'node:fs';
import { expect, test } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';

test.describe('backup', () => {
  test('downloads a backup and loads it back', async ({ page, request }, testInfo) => {
    const library = new LibraryPage(page);
    await seedBook(request, { title: uniqueTitle('Kopia') });
    await library.open();

    await page.getByTestId('backup-download').click();
    const downloading = page.waitForEvent('download');
    await page.getByTestId('backup-download-ZIP').click();
    const download = await downloading;
    expect(download.suggestedFilename()).toMatch(/^books-.*\.zip$/);
    const archive = testInfo.outputPath('backup.zip');
    await download.saveAs(archive);

    await page.getByTestId('backup-file').setInputFiles(archive);
    await expect(library.confirm()).toContainText('Wczytać kopię zapasową?');
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();
    await expect(library.toast()).toContainText('Wczytano książki z kopii:');
  });

  test('downloads the library as an Excel sheet', async ({ page, request }) => {
    const library = new LibraryPage(page);
    await seedBook(request, { title: uniqueTitle('Arkusz') });
    await library.open();

    await page.getByTestId('backup-download').click();
    const downloading = page.waitForEvent('download');
    await page.getByTestId('backup-download-XLSX').click();
    const download = await downloading;

    expect(download.suggestedFilename()).toMatch(/^books-.*\.xlsx$/);
    await expect(page.getByTestId('backup-download-XLSX')).toHaveCount(0);
  });

  test('adds the books of a hand-made sheet', async ({ page }, testInfo) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Z arkusza');
    const sheet = testInfo.outputPath('biblioteczka.csv');
    writeFileSync(sheet, `Lp.;Tytuł;Autor;Str.\n1;${title};Jan Nowak;120\n`, 'utf-8');
    await library.open();

    await page.getByTestId('backup-file').setInputFiles(sheet);
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();
    await expect(library.toast()).toContainText('Wczytano książki z kopii: 1.');

    await library.search(title);
    await expect(library.card(title)).toContainText('Jan Nowak');
  });
});
