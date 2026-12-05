import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect, test } from '@playwright/test';
import { LibraryPage, uniqueTitle } from './library';

const onPostgres = process.env['E2E_DATABASE'] === 'postgres';

interface E2ePostgres {
  readonly containerId: string;
  readonly username: string;
  readonly databaseName: string;
}

function phoneScans(isbn: string): void {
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
    `INSERT INTO scanned_isbn (session_id, isbn) SELECT id, '${isbn}' FROM scan_session ON CONFLICT DO NOTHING`,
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
    await expect(page).toHaveURL(/\/books$/);
  });
});
