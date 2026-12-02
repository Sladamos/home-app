import { expect, test } from '@playwright/test';
import { LibraryPage, seedBook, seedSeries, uniqueTitle } from './library';

test.describe('book series', () => {
  test('adds a book to a new series and then its next part', async ({ page }) => {
    const library = new LibraryPage(page);
    const series = uniqueTitle('Kroniki Diuny');
    const first = uniqueTitle('Diuna');
    const second = uniqueTitle('Mesjasz Diuny');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(first);
    await dialog.getByTestId('field-authors').fill('Frank Herbert');
    await dialog.locator('#book-genres').fill('Science fiction');
    await dialog.getByTestId('field-series').fill(series);
    await dialog.getByTestId('field-series-part').fill('1');
    await dialog.getByTestId('add-book').click();
    await expect(dialog).toBeHidden();

    const details = await library.openBook(first);
    await expect(details.getByTestId('details-series')).toHaveText(`${series}, cz. 1`);
    await details.getByTestId('add-next-part').click();
    const next = page.getByTestId('new-book-dialog');
    await expect(next.getByTestId('field-series')).toHaveValue(series);
    await expect(next.getByTestId('field-series-part')).toHaveValue('2');
    await expect(next.getByTestId('field-authors')).toHaveValue('Frank Herbert');
    await next.getByTestId('field-title').fill(second);
    await next.getByTestId('add-book').click();
    await expect(next).toBeHidden();

    await library.search(second);
    await expect(library.card(second).getByTestId('card-series')).toHaveText(`${series}, cz. 2`);
  });

  test('adds the next volume of a part split into volumes', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Wiedźmin');
    const title = uniqueTitle('Krew elfów, tom 1');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    await seedBook(request, {
      title,
      series: { id: seriesId, slot: 'PART', part: 3, volumeNumber: 1, volumeCount: 2 },
    });
    await library.open();

    const details = await library.openBook(title);
    await expect(details.getByTestId('details-series')).toHaveText(`${name}, cz. 3 · tom 1 z 2`);
    await details.getByTestId('add-next-volume').click();

    const next = page.getByTestId('new-book-dialog');
    await expect(next.getByTestId('field-series-part')).toHaveValue('3');
    await expect(next.getByTestId('field-volume-number')).toHaveValue('2');
    await expect(next.getByTestId('field-volume-count')).toHaveValue('2');
  });

  test('shows a series in reading order, reorders its parts and renames it', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Saga');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    const lastWish = uniqueTitle('Ostatnie życzenie');
    const sword = uniqueTitle('Miecz przeznaczenia');
    const prequel = uniqueTitle('Sezon burz');
    await seedBook(request, {
      title: sword,
      genres: ['Fantasy', 'Klasyka'],
      series: { id: seriesId, slot: 'PART', part: 2 },
    });
    await seedBook(request, {
      title: lastWish,
      genres: ['Fantasy'],
      series: { id: seriesId, slot: 'PART', part: 1 },
    });
    await seedBook(request, {
      title: prequel,
      series: { id: seriesId, slot: 'EXTRA_BEFORE_FIRST' },
    });
    await library.open();

    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    const panel = page.getByTestId('series-panel');
    await expect(page.getByTestId('book-card')).toHaveCount(3);
    await expect(page.getByTestId('book-card').nth(0)).toContainText(prequel);
    await expect(page.getByTestId('book-card').nth(1)).toContainText(lastWish);
    await expect(page.getByTestId('book-card').nth(2)).toContainText(sword);

    await panel.getByTestId('series-part').nth(1).getByTestId('part-up').click();
    await expect(page.getByTestId('book-card').nth(1)).toContainText(sword);
    await expect(library.card(sword).getByTestId('card-series')).toHaveText(`${name}, cz. 1`);

    const renamed = uniqueTitle('Saga o wiedźminie');
    await panel.getByTestId('series-name').fill(renamed);
    await panel.getByTestId('series-genres').fill('Dark fantasy');
    await panel.getByTestId('series-save').click();
    await expect(library.card(lastWish).getByTestId('card-series')).toHaveText(`${renamed}, cz. 2`);
    await library.card(sword).click();
    const details = page.getByTestId('book-dialog');
    await expect(details).toContainText('Dark fantasy, Klasyka');
  });
});
