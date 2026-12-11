import { Locator, Page, expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

function genreRow(page: Page, name: string): Locator {
  return page
    .getByTestId('genre-row')
    .filter({ has: page.locator('.genre-name', { hasText: new RegExp(`^${name}$`) }) });
}

test.describe('book genres', () => {
  test('completes a known genre with Tab and keeps its stored spelling', async ({
    page,
    request,
  }) => {
    const genre = uniqueTitle('Space-Opera');
    const suffix = genre.split(' ')[1];
    await seedBook(request, { title: uniqueTitle('Hyperion'), genres: [genre] });
    const title = uniqueTitle('Upadek Hyperiona');
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Dan Simmons');
    const genres = dialog.getByTestId('field-genres');
    await genres.click();
    await page.keyboard.type(`space opera ${suffix.toUpperCase()}`);
    await expect(dialog.getByTestId('genre-suggestions')).toContainText(genre);
    await page.keyboard.press('Tab');
    await expect(genres).toHaveValue(`${genre}, `);
    await expect(genres).toBeFocused();
    await dialog.getByTestId('add-book').click();
    await expect(dialog).toBeHidden();

    const details = await library.openBook(title);
    await expect(details).toContainText(genre);
  });

  test('offers the known genre when a new one looks like its typo', async ({ page, request }) => {
    const genre = uniqueTitle('Kryminał');
    const suffix = genre.split(' ')[1];
    await seedBook(request, { title: uniqueTitle('Morderstwo'), genres: [genre] });
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    const genres = dialog.getByTestId('field-genres');
    await genres.fill(`Krymnał ${suffix}`);
    await dialog.getByTestId('field-title').click();

    const typo = dialog.getByTestId('genre-typo');
    await expect(typo).toContainText(`Chodziło o „${genre}”?`);
    await typo.getByRole('button').click();
    await expect(genres).toHaveValue(genre);
    await expect(typo).toBeHidden();
  });

  test('renames a genre in every book from the genres page', async ({ page, request }) => {
    const suffix = uniqueTitle('').trim();
    const first = uniqueTitle('Morderstwo');
    await seedBook(request, { title: first, genres: [`Kryminal ${suffix}`] });
    await seedBook(request, { title: uniqueTitle('Zbrodnia'), genres: [`kryminal ${suffix}`] });
    await page.goto('/books/genres');

    await genreRow(page, `Kryminal ${suffix}`).getByTestId('genre-rename').click();
    await page.getByTestId('genre-new-name').fill(`Kryminał ${suffix}`);
    await page.getByTestId('genre-save').click();

    await expect(genreRow(page, `Kryminał ${suffix}`)).toContainText('2 książki');
    await expect(genreRow(page, `Kryminal ${suffix}`)).toHaveCount(0);
    const library = new LibraryPage(page);
    await library.open();
    const details = await library.openBook(first);
    await expect(details).toContainText(`Kryminał ${suffix}`);
  });

  test('merges a misspelled genre into the similar one', async ({ page, request }) => {
    const suffix = uniqueTitle('').trim();
    await seedBook(request, { title: uniqueTitle('Pies'), genres: [`Krymnał ${suffix}`] });
    await seedBook(request, { title: uniqueTitle('Studium'), genres: [`Kryminał ${suffix}`] });
    await seedBook(request, { title: uniqueTitle('Znak'), genres: [`Kryminał ${suffix}`] });
    await page.goto('/books/genres');

    const typo = genreRow(page, `Krymnał ${suffix}`);
    await expect(typo.getByTestId('genre-similar')).toContainText(`Kryminał ${suffix}`);
    await typo.getByTestId('genre-similar').getByRole('button').click();
    const confirm = new LibraryPage(page).confirm();
    await expect(confirm).toContainText('1 książka');
    await confirm.getByRole('button', { name: 'Scal', exact: true }).click();

    await expect(typo).toHaveCount(0);
    await expect(genreRow(page, `Kryminał ${suffix}`)).toContainText('3 książki');
  });
});
