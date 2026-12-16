import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect } from '@playwright/test';
import { CloudDatabase } from './cloud-database';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

const onPostgres = process.env['E2E_DATABASE'] === 'postgres';
const cloudDatabase = new CloudDatabase('books');

const PHONE_ID = '7b0e9d52-4a1f-4c36-8f6d-2c5b8a9e1d70';
const PHONE_KEY = 'e2e-phone-key';
const PAIRING_SECRET = 'e2e-pairing-secret';

function connectPhone(): void {
  onCloudDatabase(
    `INSERT INTO home_app.phone (id, name, key_hash, last_seen_at)` +
      ` VALUES ('${PHONE_ID}', 'Pixel 8', home_app.hash_of('${PHONE_KEY}'), now()) ON CONFLICT DO NOTHING`,
  );
}

function forgetScannedBookFromOtherTests(): void {
  onCloudDatabase("UPDATE book SET isbn = NULL WHERE replace(isbn, '-', '') = '9788375780598'");
}

function forgetWaitingBooks(): void {
  onCloudDatabase('DELETE FROM scanned_isbn; DELETE FROM scanned_cover');
}

function coverWanted(): string {
  return onCloudDatabase(`SELECT open_scan_session('${PHONE_ID}', '${PHONE_KEY}')->>'coverFor'`);
}

function disconnectPhones(): void {
  onCloudDatabase('DELETE FROM home_app.phone');
}

function phoneReadsTheCode(): void {
  onCloudDatabase(
    `UPDATE home_app.phone_pairing SET secret_hash = home_app.hash_of('${PAIRING_SECRET}')`,
  );
  onCloudDatabase(
    `SELECT claim_phone_pairing(id, '${PAIRING_SECRET}', '${PHONE_ID}', 'Pixel 8', home_app.hash_of('${PHONE_KEY}'))` +
      ' FROM home_app.phone_pairing',
  );
}

function phoneNumber(): string {
  return onCloudDatabase('SELECT number FROM home_app.phone_pairing');
}

function phoneStatus(): string {
  return onCloudDatabase(`SELECT phone_status('${PHONE_ID}', '${PHONE_KEY}')`);
}

function phoneCalls(call: string): string {
  return onCloudDatabase(
    `SELECT ${call} FROM (SELECT (open_scan_session('${PHONE_ID}', '${PHONE_KEY}')->>'session')::uuid AS id) AS opened`,
  );
}

function phoneScans(isbn: string): void {
  const answer = phoneCalls(`add_phone_isbn('${PHONE_ID}', '${PHONE_KEY}', opened.id, '${isbn}')`);
  expect(answer).toBe('added');
}

function phoneSendsCover(isbn: string | null): void {
  const photo = readFileSync(resolve('e2e/fixtures/phone-cover.jpg')).toString('base64');
  const isbnValue = isbn ? `'${isbn}'` : 'NULL';
  const answer = phoneCalls(
    `add_phone_cover('${PHONE_ID}', '${PHONE_KEY}', opened.id, ${isbnValue}, '${photo}')`,
  );
  expect(answer).toBe('added');
}

function onCloudDatabase(sql: string): string {
  return cloudDatabase.run(sql);
}

test.describe('connected phones', () => {
  test.skip(!onPostgres, 'phones work with the cloud database');

  test.beforeEach(() => {
    disconnectPhones();
    forgetWaitingBooks();
    forgetScannedBookFromOtherTests();
  });

  test('a phone is connected once, after its number is confirmed, and can be disconnected', async ({
    page,
  }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('settings-open').click();
    await expect(page.getByTestId('no-phones')).toBeVisible();
    await page.getByTestId('phone-connect').click();
    await expect(page.getByTestId('phone-pairing-code')).toBeVisible();
    await expect(page.getByTestId('phone-app')).toHaveAttribute(
      'href',
      'https://github.com/Sladamos/home-app/releases?q=telefon',
    );

    phoneReadsTheCode();
    const waiting = page.getByTestId('waiting-phone');
    await expect(waiting).toContainText('Pixel 8');
    await expect(waiting).toContainText(phoneNumber());
    expect(phoneStatus()).toBe('waiting');
    await waiting.getByTestId('phone-confirm').click();

    const phone = page.getByTestId('phone');
    await expect(phone).toContainText('Pixel 8');
    await expect(waiting).toHaveCount(0);
    expect(phoneStatus()).toBe('connected');

    await phone.getByTestId('phone-disconnect').click();
    await library.confirm().getByRole('button', { name: 'Anuluj' }).click();
    await expect(phone).toHaveCount(1);
    await phone.getByTestId('phone-disconnect').click();
    await library.confirm().getByRole('button', { name: 'Odłącz' }).click();
    await expect(page.getByTestId('no-phones')).toBeVisible();
    expect(phoneStatus()).toBe('disconnected');
  });

  test('a rejected phone stays disconnected', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('settings-open').click();
    await page.getByTestId('phone-connect').click();
    await expect(page.getByTestId('phone-pairing-code')).toBeVisible();

    phoneReadsTheCode();
    await page.getByTestId('waiting-phone').getByTestId('phone-reject').click();

    await expect(page.getByTestId('phone-pairing-code')).toBeVisible();
    expect(phoneStatus()).toBe('disconnected');
  });

  test('the scanner connects a phone when there is none yet', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('phone-pairing-code')).toBeVisible();

    phoneReadsTheCode();
    await page.getByTestId('phone-confirm').click();

    await expect(page.getByTestId('connected-phone')).toHaveText('Pixel 8');
    phoneScans('9788375780598');
    await expect(page.getByTestId('scanned-book')).toHaveCount(1);
  });
});

test.describe('scanning books with a phone', () => {
  test.beforeEach(() => {
    if (onPostgres) {
      connectPhone();
      forgetWaitingBooks();
      forgetScannedBookFromOtherTests();
    }
  });

  test('is not offered while the library is on this computer', async ({ page }) => {
    test.skip(onPostgres, 'the PostgreSQL run plays the cloud library');
    const library = new LibraryPage(page);
    await library.open();

    await expect(page.getByTestId('shelf-scanner')).toHaveCount(0);
    await page.goto('/books/scanner');
    await expect(page.getByTestId('scanner-unavailable')).toBeVisible();
    await page.goto('/books/phones');
    await expect(page.getByTestId('phones-unavailable')).toBeVisible();
    await expect(page.getByTestId('shelf-ALL')).toHaveAttribute('aria-pressed', 'false');
  });

  test('adds a book that the phone scanned', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const title = uniqueTitle('Sezon burz');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('connected-phone')).toBeVisible();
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
    await expect(page.getByTestId('connected-phone')).toBeVisible();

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
    await expect(page.getByTestId('connected-phone')).toBeVisible();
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

  test('keeps books scanned while the library was not open on the scanned list', async ({
    page,
  }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    phoneScans('9788375780598');
    const library = new LibraryPage(page);
    await library.open();
    await expect(page.getByTestId('shelf-scanner')).toContainText('1');

    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanned-book')).toHaveCount(1);
    await page.getByRole('link', { name: 'Wróć do półek' }).click();
    await expect(page).toHaveURL(/\/books\/?$/);
    await expect(library.confirm()).toHaveCount(0);
    await page.reload();

    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('scanned-book')).toHaveCount(1);
  });

  test('adds a scanned book with the cover photo taken by the phone', async ({ page }) => {
    test.skip(!onPostgres, 'needs the cloud database that the phone writes to');
    const title = uniqueTitle('Burza z okładką');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('shelf-scanner').click();
    await expect(page.getByTestId('connected-phone')).toBeVisible();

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
    await expect(page.getByTestId('connected-phone')).toBeVisible();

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
    await expect(phoneCover.getByTestId('phone-cover-waiting')).toBeVisible();
    await expect.poll(coverWanted).toBe(title);
    phoneSendsCover(null);

    await expect(phoneCover).toBeHidden();
    await expect(page.getByTestId('toast')).toContainText('Okładka z telefonu jest w książce.');
    await expect(dialog.locator('.cover img')).toBeVisible();
  });
});

test('books scanned by the phone are counted while the library stays open', async ({ page }) => {
  await page.clock.install();
  let waitingBooks = 0;
  await page.route('**/api/books/scanner', (route) =>
    route.fulfill({ json: { available: true, waiting: { books: waitingBooks } } }),
  );
  const library = new LibraryPage(page);
  await library.open();
  await expect(page.getByTestId('shelf-scanner')).toContainText('0');

  waitingBooks = 2;
  await page.clock.fastForward(10_000);

  await expect(page.getByTestId('shelf-scanner')).toContainText('2');
});
