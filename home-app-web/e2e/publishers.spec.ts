import { Locator, Page, expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

function publisherRow(page: Page, name: string): Locator {
  return page
    .getByTestId('publisher-row')
    .filter({ has: page.locator('.genre-name', { hasText: new RegExp(`^${name}$`) }) });
}

test.describe('book publishers', () => {
  test('finds the book with a stray spelling and merges it into the common one', async ({
    page,
    request,
  }) => {
    const suffix = uniqueTitle('x').split(' ')[1];
    const common = `HarperCollins${suffix}`;
    const stray = `Harper Collins${suffix}`;
    const strayTitle = uniqueTitle('Śmierć na Nilu');
    await seedBook(request, {
      title: uniqueTitle('Morderstwo w Orient Expressie'),
      publisher: common,
    });
    await seedBook(request, { title: uniqueTitle('Dziesięciu Murzynków'), publisher: common });
    await seedBook(request, { title: strayTitle, publisher: stray });
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('shelf-publishers').click();
    const strayRow = publisherRow(page, stray);
    await expect(strayRow.getByTestId('publisher-similar')).toContainText(
      `Podobne do „${common}”.`,
    );
    await expect(publisherRow(page, common).getByTestId('publisher-similar')).toHaveCount(0);

    await strayRow.getByTestId('publisher-books').click();
    await expect(page.getByTestId('search')).toHaveValue(stray);
    await expect(page.getByTestId('book-card')).toHaveCount(1);
    await expect(page.getByTestId('book-card')).toContainText(strayTitle);

    await page.getByTestId('shelf-publishers').click();
    await publisherRow(page, stray)
      .getByRole('button', { name: `Połącz z „${common}”` })
      .click();
    const confirm = library.confirm();
    await expect(confirm).toContainText('1 książka');
    await confirm.getByRole('button', { name: 'Połącz', exact: true }).click();

    await expect(publisherRow(page, stray)).toHaveCount(0);
    await expect(publisherRow(page, common).getByTestId('publisher-books')).toContainText(
      '3 książki',
    );
  });

  test('renames a publisher in every book', async ({ page, request }) => {
    const suffix = uniqueTitle('x').split(' ')[1];
    const typo = `Wydawnictwo Literackie${suffix}`;
    const fixed = `Literackie${suffix}`;
    const title = uniqueTitle('Solaris');
    await seedBook(request, { title, publisher: typo });
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('shelf-publishers').click();
    await publisherRow(page, typo).getByTestId('publisher-rename').click();
    await page.getByTestId('publisher-new-name').fill(fixed);
    await page.getByTestId('publisher-save').click();

    await expect(publisherRow(page, fixed)).toHaveCount(1);
    await expect(publisherRow(page, typo)).toHaveCount(0);
    await page.getByTestId('shelf-ALL').click();
    const details = await library.openBook(title);
    await expect(details).toContainText(fixed);
  });
});
