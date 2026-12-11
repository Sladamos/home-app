import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

const onPostgres = process.env['E2E_DATABASE'] === 'postgres';

interface E2ePostgres {
  readonly containerId: string;
  readonly username: string;
  readonly databaseName: string;
}

function phoneScans(isbn: string): void {
  onCloudDatabase(
    `INSERT INTO scanned_isbn (session_id, isbn) SELECT id, '${isbn}' FROM scan_session ON CONFLICT DO NOTHING`,
  );
}

function phoneSendsCover(isbn: string | null): void {
  const photo = readFileSync(resolve('e2e/fixtures/phone-cover.jpg')).toString('base64');
  const isbnValue = isbn ? `'${isbn}'` : 'NULL';
  onCloudDatabase(
    `INSERT INTO scanned_cover (session_id, isbn, photo) SELECT id, ${isbnValue}, decode('${photo}', 'base64')` +
      ' FROM scan_session ON CONFLICT DO NOTHING',
  );
}

function onCloudDatabase(sql: string): void {
  const postgres = JSON.parse(
    readFileSync(resolve('../home-app-books/target/e2e-postgres/postgres.json'), 'utf-8'),
  ) as E2ePostgres;
  execFileSync('docker', [
    'exec',
    postgres.containerId,
    'psql',
    '-U',
    postgres.username,
    '-d',
    postgres.databaseName,
    '-c',
    sql,
  ]);
}

test.describe('scanning books with a phone', () => {
  test('is not offered while the library is on this computer', async ({ page }) => {
    test.skip(onPostgres, 'the PostgreSQL run plays the cloud library');
    const library = new LibraryPage(page);
    await library.open();

    await expect(page.getByTestId('shelf-scanner')).toHaveCount(0);
    await page.goto('/books/scanner');
    await expect(page.getByTestId('scanner-unavailable')).toBeVisible();
  });

  test('adds a book that the phone scanned and ends the scanning', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const title = uniqueTitle('Sezon burz');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanner-pairing-code')).toBeVisible();
    await expect(page.getByTestId('scanner-nothing-yet')).toBeVisible();
    await expect(page.getByTestId('scanner-phone-app')).toHaveAttribute(
      'href',
      'https://github.com/Sladamos/home-app/releases?q=telefon',
    );

    phoneScans('9788375780598');

    const scanned = page.getByTestId('scanned-book');
    await expect(scanned).toContainText('Andrzej Sapkowski');
    await scanned.getByTestId('scanned-add').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await panel.locator('[data-field="title"]').getByTestId('lookup-value').fill(title);
    await panel.getByTestId('lookup-apply').click();
    const dialog = page.getByTestId('new-book-dialog');
    await expect(dialog.getByTestId('field-isbn')).toHaveValue('9788375780598');
    await dialog.getByTestId('add-book').click();

    await expect(dialog).toBeHidden();
    await expect(scanned).toHaveCount(0);
    await page.getByRole('link', { name: 'Wróć do półek' }).click();
    await expect(library.confirm()).toHaveCount(0);
    const details = await library.openBook(title);
    await expect(details).toContainText('Andrzej Sapkowski');
  });

  test('brings a skipped book back when the skip is undone', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanner-pairing-code')).toBeVisible();

    phoneScans('9788375780598');
    const scanned = page.getByTestId('scanned-book');
    await expect(scanned).toHaveCount(1);
    await scanned.getByTestId('scanned-skip').click();
    await expect(scanned).toHaveCount(0);
    const toast = page.getByTestId('toast');
    await expect(toast).toContainText('Pominięto książkę z telefonu.');

    await toast.getByRole('button', { name: 'Cofnij' }).click();

    await expect(scanned).toHaveCount(1);
    await expect(scanned).toContainText('Andrzej Sapkowski');
  });

  test('lets the phone scan a skipped book again', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanner-pairing-code')).toBeVisible();
    phoneScans('9788375780598');
    const scanned = page.getByTestId('scanned-book');
    await expect(scanned).toHaveCount(1);
    const forgetting = page.waitForResponse(
      (response) =>
        response.request().method() === 'DELETE' && response.url().includes('/books/97'),
    );
    await scanned.getByTestId('scanned-skip').click();
    await expect(scanned).toHaveCount(0);
    await forgetting;

    phoneScans('9788375780598');

    await expect(scanned).toHaveCount(1);
  });

  test('asks before leaving books that were not added', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanner-pairing-code')).toBeVisible();

    phoneScans('9788375780598');
    await expect(page.getByTestId('scanned-book')).toHaveCount(1);
    await page.getByRole('link', { name: 'Wróć do półek' }).click();

    await expect(library.confirm()).toContainText('Porzucić zeskanowane książki?');
    await library.confirm().getByRole('button', { name: 'Wróć do skanowania' }).click();
    await expect(page.getByTestId('scanned-book')).toHaveCount(1);
    await page.getByRole('link', { name: 'Wróć do półek' }).click();
    await library.confirm().getByRole('button', { name: 'Porzuć' }).click();
    await expect(page).toHaveURL(/\/books\/?$/);
  });

  test('adds a scanned book with the cover photo taken by the phone', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const title = uniqueTitle('Burza z okładką');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanner-pairing-code')).toBeVisible();

    phoneScans('9788375780598');
    phoneSendsCover('9788375780598');

    const scanned = page.getByTestId('scanned-book');
    await expect(scanned.getByTestId('scanned-with-cover')).toHaveText('Okładka z telefonu');
    await scanned.getByTestId('scanned-add').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel).toBeVisible();
    await panel.getByRole('button', { name: 'Anuluj' }).click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Andrzej Sapkowski');
    await expect(dialog.locator('.cover img')).toBeVisible();
    await dialog.getByTestId('add-book').click();
    await expect(dialog).toBeHidden();

    await page.getByRole('link', { name: 'Wróć do półek' }).click();
    await library.search(title);
    await expect(library.card(title).locator('.cover img')).toBeVisible();
  });

  test('replaces the cover of a book in the library with a photo from the phone', async ({
    page,
    request,
  }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const title = uniqueTitle('Pan Wołodyjowski');
    await seedBook(request, { title, isbn: '9788373271890', volume: [2, 3] });
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanner-pairing-code')).toBeVisible();

    phoneSendsCover('9788373271890');

    const newCover = page.getByTestId('new-cover').filter({ hasText: title });
    await expect(newCover).toHaveCount(1);
    await expect(newCover.getByTestId('cover-title')).toHaveText(`${title} II`);
    await newCover.getByTestId('new-cover-replace').click();
    await expect(page.getByTestId('toast')).toContainText('Podmieniono okładkę.');
    await expect(newCover).toHaveCount(0);

    await page.getByRole('link', { name: 'Wróć do półek' }).click();
    await library.search(title);
    await expect(library.card(title).locator('.cover img')).toBeVisible();
  });

  test('takes the cover of an open book with the phone', async ({ page, request }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const title = uniqueTitle('Krzyżacy');
    await seedBook(request, { title });
    const library = new LibraryPage(page);
    await library.open();
    await library.search(title);
    await library.card(title).click();
    const dialog = page.getByTestId('book-dialog');
    await dialog.getByTestId('edit').click();

    await dialog.getByTestId('photo-sources-open').click();
    await page.getByTestId('photo-sources').getByTestId('phone-cover-open').click();
    await expect(page.getByTestId('photo-sources')).toBeHidden();
    const phoneCover = page.getByTestId('phone-cover');
    await expect(phoneCover.getByTestId('phone-cover-code')).toBeVisible();
    phoneSendsCover(null);

    await expect(phoneCover).toBeHidden();
    await expect(page.getByTestId('toast')).toContainText('Okładka z telefonu jest w książce.');
    await expect(dialog.locator('.cover img')).toBeVisible();
  });
});
