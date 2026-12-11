import { writeFileSync } from 'node:fs';
import { expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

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
    await library.confirm().getByTestId('confirm-option-findIsbn').uncheck();
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();
    await expect(library.toast()).toContainText('Wczytano książki z kopii: 1.');

    await library.search(title);
    await expect(library.card(title)).toContainText('Jan Nowak');
  });

  test('tells what a sheet changes and keeps the data its empty cells leave out', async ({
    page,
  }, testInfo) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Puste komórki');
    const header = 'Lp.;Tytuł;Autor;Język;Str.\n';
    const full = testInfo.outputPath('full.csv');
    const emptied = testInfo.outputPath('emptied.csv');
    writeFileSync(full, `${header}1;${title};Jan Nowak;polski;120\n`, 'utf-8');
    writeFileSync(emptied, `${header}1;${title};Jan Nowak;;121\n`, 'utf-8');
    await library.open();

    await page.getByTestId('backup-file').setInputFiles(full);
    await expect(library.confirm()).toContainText('Nowe książki: 1.');
    await library.confirm().getByTestId('confirm-option-findIsbn').uncheck();
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();
    await expect(library.toast()).toContainText('Wczytano książki z kopii: 1.');

    await page.getByTestId('backup-file').setInputFiles(emptied);
    await expect(library.confirm()).toContainText(`${title} (liczba stron)`);
    await library.confirm().getByTestId('confirm-option-findIsbn').uncheck();
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();
    await expect(library.confirm()).toBeHidden();

    await library.search(title);
    await library.card(title).click();
    const dialog = page.getByTestId('book-dialog');
    await expect(dialog).toContainText('121');
    await expect(dialog).toContainText('Polski');
  });

  test('loads a sheet and then finds the ISBN of its book among the editions', async ({
    page,
  }, testInfo) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Zostań, jeśli kochasz');
    const sheet = testInfo.outputPath('isbn.csv');
    writeFileSync(
      sheet,
      `Tytuł;Autor;Wydawnictwo;Data wydania\n${title};Gayle Forman;Nasza Księgarnia;2014\n`,
      'utf-8',
    );
    await library.open();

    await page.getByTestId('backup-file').setInputFiles(sheet);
    await expect(library.confirm().getByTestId('confirm-option-findIsbn')).toBeChecked();
    await expect(library.confirm().getByTestId('confirm-option-lookUp')).not.toBeChecked();
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();

    const dialog = page.getByTestId('book-dialog');
    await expect(dialog.getByTestId('book-walk')).toContainText('Przeglądasz wczytane książki');
    const candidates = page.getByTestId('isbn-candidates');
    const best = candidates.getByTestId('isbn-candidate').first();
    await expect(best).toContainText('Pasuje wydawnictwo i rok');
    await expect(best).toContainText('9788310127907');
    await best.click();

    const lookup = page.getByTestId('isbn-lookup-panel');
    await expect(lookup).toBeVisible();
    await lookup.getByRole('button', { name: 'Anuluj' }).click();
    await expect(dialog.getByTestId('field-isbn')).toHaveValue('9788310127907');
    await dialog.getByTestId('book-walk-next').click();
    await expect(library.toast()).toContainText('Przejrzano wczytane książki: 1.');

    await library.search(title);
    await library.card(title).click();
    await expect(dialog).toContainText('9788310127907');
  });

  test('loads a sheet and fetches the data of its book that has an ISBN', async ({
    page,
  }, testInfo) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Sezon burz');
    const sheet = testInfo.outputPath('with-isbn.csv');
    writeFileSync(sheet, `Tytuł;Autor;ISBN\n${title};Andrzej Sapkowski;9788375780598\n`, 'utf-8');
    await library.open();

    await page.getByTestId('backup-file').setInputFiles(sheet);
    await library.confirm().getByTestId('confirm-option-findIsbn').uncheck();
    await library.confirm().getByTestId('confirm-option-lookUp').check();
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();

    const dialog = page.getByTestId('book-dialog');
    await expect(dialog.getByTestId('book-walk')).toContainText('Książka 1 z 1');
    await expect(page.getByTestId('isbn-lookup-panel').getByTestId('lookup-sources')).toContainText(
      'Biblioteka Narodowa: znaleziono',
    );
  });

  test('loads a sheet without going through its books when nothing is checked', async ({
    page,
  }, testInfo) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Bez przeglądania');
    const sheet = testInfo.outputPath('plain.csv');
    writeFileSync(sheet, `Tytuł;Autor\n${title};Jan Nowak\n`, 'utf-8');
    await library.open();

    await page.getByTestId('backup-file').setInputFiles(sheet);
    await library.confirm().getByTestId('confirm-option-findIsbn').uncheck();
    await library.confirm().getByRole('button', { name: 'Wczytaj kopię' }).click();

    await expect(library.toast()).toContainText('Wczytano książki z kopii: 1.');
    await expect(page.getByTestId('book-dialog')).toBeHidden();
  });
});
