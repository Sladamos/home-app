import { expect, test } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';

test.describe('backup', () => {
  test('downloads a backup and loads it back', async ({ page, request }, testInfo) => {
    const library = new LibraryPage(page);
    await seedBook(request, { title: uniqueTitle('Kopia') });
    await library.open();

    const downloading = page.waitForEvent('download');
    await page.getByTestId('backup-download').click();
    const download = await downloading;
    expect(download.suggestedFilename()).toMatch(/^books-.*\.zip$/);
    const archive = testInfo.outputPath('backup.zip');
    await download.saveAs(archive);

    await page.getByTestId('backup-file').setInputFiles(archive);
    await expect(library.confirm()).toContainText('Wczytać kopię zapasową?');
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();
    await expect(library.toast()).toContainText('Wczytano książki z kopii:');
  });
});
