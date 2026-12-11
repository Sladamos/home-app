import { expect } from '@playwright/test';
import { readFileSync } from 'node:fs';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

test.describe('trash', () => {
  test('moves a book to the trash after confirming and undoes it from the toast', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Dune');
    await seedBook(request, { title, authors: ['Frank Herbert'] });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('to-trash').click();
    await expect(library.confirm()).toContainText('Przenieść do kosza?');
    await library.confirm().getByRole('button', { name: 'Przenieś do kosza' }).click();

    await expect(dialog).toBeHidden();
    await expect(library.card(title)).toHaveCount(0);
    await library.toast().getByRole('button', { name: 'Cofnij' }).click();
    await expect(library.card(title)).toBeVisible();
  });

  test('restores a book from the trash page and empties the trash', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const kept = uniqueTitle('Zbrodnia i kara');
    const purged = uniqueTitle('Sklepy cynamonowe');
    await seedBook(request, { title: kept, volume: [2, 3] });
    await seedBook(request, { title: purged });
    await library.open();

    for (const title of [kept, purged]) {
      const dialog = await library.openBook(title);
      await dialog.getByTestId('to-trash').click();
      await library.confirm().getByRole('button', { name: 'Przenieś do kosza' }).click();
      await expect(dialog).toBeHidden();
    }

    await page.getByTestId('shelf-trash').click();
    const keptItem = page.getByTestId('trash-item').filter({ hasText: kept });
    await expect(keptItem).toContainText('zniknie za 7 dni');
    await expect(keptItem.getByTestId('cover-title')).toHaveText(`${kept} II`);
    await keptItem.getByTestId('restore').click();
    await expect(library.toast()).toContainText(`Przywrócono „${kept}” na półkę.`);
    await expect(keptItem).toHaveCount(0);

    await page.getByTestId('empty-trash').click();
    await expect(library.confirm()).toContainText('Opróżnić kosz?');
    await library.confirm().getByRole('button', { name: 'Usuń na zawsze' }).click();
    await expect(page.getByTestId('trash-empty')).toBeVisible();

    await page.getByTestId('shelf-ALL').click();
    await library.search(kept);
    await expect(library.card(kept)).toBeVisible();
  });

  test('shows the cover photo of a book in the trash', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Lalka');
    const id = await seedBook(request, { title });
    const cover = await request.put(`http://localhost:8090/api/books/${id}/cover`, {
      headers: { 'Content-Type': 'image/png' },
      data: readFileSync('e2e/fixtures/cover.png'),
    });
    expect(cover.ok()).toBe(true);
    const trashed = await request.put(`http://localhost:8090/api/books/${id}/trash`);
    expect(trashed.ok()).toBe(true);
    await library.open();

    await page.getByTestId('shelf-trash').click();
    const item = page.getByTestId('trash-item').filter({ hasText: title });
    await expect(item.locator('.cover img')).toBeVisible();
  });
});
