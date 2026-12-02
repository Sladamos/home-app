import { expect, test } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';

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
    await genres.fill(`Kryminal ${suffix}`);
    await dialog.getByTestId('field-title').click();

    const typo = dialog.getByTestId('genre-typo');
    await expect(typo).toContainText(`Chodziło o „${genre}”?`);
    await typo.getByRole('button').click();
    await expect(genres).toHaveValue(genre);
    await expect(typo).toBeHidden();
  });
});
