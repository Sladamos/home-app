import { expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

test.describe('adding a book', () => {
  test('adds a book that then stands on the shelf', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Solaris');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Stanisław Lem');
    await dialog.getByTestId('field-pages').fill('204');
    await dialog.getByRole('button', { name: 'Ciemny zielony' }).click();
    await dialog.getByTestId('add-book').click();

    await expect(dialog).toBeHidden();
    await expect(library.toast()).toContainText(`Dodano „${title}”.`);
    await library.search(title);
    await expect(library.card(title)).toContainText('Stanisław Lem');
    await expect(library.card(title)).toContainText('Na półce');
  });

  test('adds a collective work with its edition details', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Encyklopedia');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authorship').selectOption('COLLECTIVE');
    await expect(dialog.getByTestId('field-authors')).toBeHidden();
    await dialog.getByTestId('field-publication-year').fill('1974');
    await dialog.getByTestId('field-binding').selectOption('HARDCOVER');
    await dialog.getByTestId('field-language').selectOption('pl');
    await dialog.getByTestId('field-favorite').click();
    await dialog.getByTestId('add-book').click();

    await expect(dialog).toBeHidden();
    const details = await library.openBook(title);
    await expect(details.getByTestId('details-authors')).toContainText('Praca zbiorowa');
    await expect(details.getByTestId('details-published')).toContainText('1974');
    await expect(details.getByTestId('details-binding')).toContainText('Twarda');
    await expect(details.getByTestId('details-language')).toContainText('Polski');
    await expect(details.getByTestId('favorite')).toHaveAttribute('aria-pressed', 'true');
  });

  test('adds a book to the wishlist', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Quo vadis');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Henryk Sienkiewicz');
    await dialog.getByTestId('copy-WISHLIST').click();
    await dialog.getByTestId('add-book').click();

    await library.search(title);
    await expect(library.card(title)).toContainText('Lista życzeń');
  });

  test('adds a book that is being read right now', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Eragon');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Christopher Paolini');
    await dialog.getByTestId('reading-READING').click();
    await dialog.getByTestId('add-book').click();

    await expect(dialog).toBeHidden();
    await expect(page.getByTestId('hero')).toContainText(title);
  });

  test('adds a book that is already lent to someone', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Pan Tadeusz');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Adam Mickiewicz');
    await dialog.getByTestId('copy-LENT_TO').click();
    await dialog.getByTestId('add-book').click();
    await expect(dialog).toContainText('Podaj, komu.');

    await dialog.getByTestId('field-copy-person').fill('Kasia');
    await dialog.getByTestId('add-book').click();

    await library.search(title);
    await expect(library.card(title)).toContainText('Pożyczona: Kasia');
    await library.card(title).click();
    await expect(page.getByTestId('book-dialog')).toContainText('Kasia');
  });

  test('explains what is missing before sending anything', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-isbn').fill('978-83-240-0000-0');
    await dialog.getByTestId('field-pages').fill('-3');
    await dialog.getByTestId('add-book').click();

    await expect(dialog).toContainText('Podaj tytuł.');
    await expect(dialog).toContainText('Dodaj co najmniej jednego autora.');
    await expect(dialog).toContainText('Ten ISBN ma złą sumę kontrolną. Sprawdź cyfry.');
    await expect(dialog).toContainText('Liczba stron musi być dodatnią liczbą.');

    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
  });

  test('uploads a cover photo shown on the card and keeps its colour', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Okładka');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Bruno Schulz');
    await expect(dialog.getByTestId('cover-colors')).toBeVisible();
    await dialog.getByTestId('photo-sources-open').click();
    await dialog.getByTestId('field-photo').setInputFiles('e2e/fixtures/cover.png');
    await expect(dialog.locator('.cover img')).toBeVisible();
    await expect(dialog.getByTestId('photo-sources')).toBeHidden();
    await dialog.getByTestId('cover-colors').locator('[data-color="GREEN"]').click();
    await dialog.getByTestId('add-book').click();

    await library.search(title);
    await expect(library.card(title).locator('.cover img')).toBeVisible();
    await library.card(title).click();
    await expect(page.getByTestId('book-dialog').getByTestId('details-color')).toHaveText(
      'Zielony',
    );
  });

  test('takes a cover photo found in Google and pasted as a link', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Wklejona');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Andrzej Sapkowski');
    await dialog.getByTestId('photo-sources-open').click();
    const sources = dialog.getByTestId('photo-sources');
    await expect(sources.getByTestId('lookup-search-cover')).toHaveAttribute(
      'href',
      /google\.com\/search\?tbm=isch&q=Wklejona/,
    );
    const paste = sources.getByTestId('lookup-paste-cover');
    await paste.fill('http://localhost:8091/elibri/potop-wielka-kolekcja.jpg');
    await paste.press('Enter');

    await expect(dialog.locator('.cover img')).toBeVisible();
    await expect(sources).toBeHidden();
    await dialog.getByTestId('add-book').click();
    await library.search(title);
    await expect(library.card(title).locator('.cover img')).toBeVisible();
  });

  test('takes a cover found by the ISBN of the book', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Po numerze');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Andrzej Sapkowski');
    await dialog.getByTestId('photo-sources-open').click();
    const sources = dialog.getByTestId('photo-sources');
    await expect(sources.getByTestId('photo-isbn-search')).toBeDisabled();
    await sources.getByRole('button', { name: 'Zamknij' }).click();

    await dialog.getByTestId('field-isbn').fill('978-83-7578-059-8');
    await dialog.getByTestId('photo-sources-open').click();
    await sources.getByTestId('photo-isbn-search').click();
    await sources.getByTestId('photo-isbn-cover').first().click();

    await expect(sources).toBeHidden();
    await expect(dialog.locator('.cover img')).toBeVisible();
    await dialog.getByTestId('add-book').click();
    await library.search(title);
    await expect(library.card(title).locator('.cover img')).toBeVisible();
  });

  test('suggests a publisher already in the library', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const publisher = uniqueTitle('Prószyński i S-ka');
    await seedBook(request, { title: uniqueTitle('Kontakt'), authors: ['Carl Sagan'], publisher });
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');

    const suggestion = dialog.locator(`#known-publishers option[value="${publisher}"]`);
    await expect(suggestion).toHaveCount(1);
  });
});
