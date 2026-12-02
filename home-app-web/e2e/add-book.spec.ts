import { expect, test } from '@playwright/test';
import { LibraryPage, uniqueTitle } from './library';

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
    await dialog.getByRole('button', { name: 'Butelkowa zieleń' }).click();
    await dialog.getByTestId('add-book').click();

    await expect(dialog).toBeHidden();
    await expect(library.toast()).toContainText(`Dodano „${title}”.`);
    await library.search(title);
    await expect(library.card(title)).toContainText('Stanisław Lem');
    await expect(library.card(title)).toContainText('Na półce');
  });

  test('adds a book to the wishlist', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Quo vadis');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Henryk Sienkiewicz');
    await dialog.getByTestId('field-copy').selectOption('WISHLIST');
    await dialog.getByTestId('add-book').click();

    await library.search(title);
    await expect(library.card(title)).toContainText('Lista życzeń');
  });

  test('adds a book that is already lent to someone', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Pan Tadeusz');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Adam Mickiewicz');
    await dialog.getByTestId('field-copy').selectOption('LENT_TO');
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

  test('uploads a cover photo shown on the card', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Okładka');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Bruno Schulz');
    await dialog.getByTestId('field-photo').setInputFiles('e2e/fixtures/cover.png');
    await expect(dialog.locator('.cover img')).toBeVisible();
    await dialog.getByTestId('add-book').click();

    await library.search(title);
    await expect(library.card(title).locator('.cover img')).toBeVisible();
  });
});
