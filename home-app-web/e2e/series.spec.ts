import { expect } from '@playwright/test';
import { LibraryPage, seedBook, seedSeries, uniqueTitle } from './library';
import { test } from './test';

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
    await library.showFound(second);
    await expect(library.card(second).getByTestId('card-series')).toHaveText(`${series}, cz. 2`);
  });

  test('adds the next part from the series panel with the details of the last part', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Saga');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    await seedBook(request, {
      title: uniqueTitle('Ostatnie życzenie'),
      authors: ['Andrzej Sapkowski'],
      genres: ['Fantasy'],
      publisher: 'Reporter',
      series: { id: seriesId, slot: 'PART', part: 1 },
    });
    await seedBook(request, {
      title: uniqueTitle('Miecz przeznaczenia'),
      authors: ['Andrzej Sapkowski'],
      genres: ['Fantasy', 'Klasyka'],
      publisher: 'superNOWA',
      series: { id: seriesId, slot: 'PART', part: 2 },
    });
    await library.open();

    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    await expect(page.getByTestId('book-card')).toHaveCount(2);
    await page.getByTestId('series-add-part').click();
    const next = page.getByTestId('new-book-dialog');

    await expect(next.getByTestId('field-series')).toHaveValue(name);
    await expect(next.getByTestId('field-series-part')).toHaveValue('3');
    await expect(next.getByTestId('field-authors')).toHaveValue('Andrzej Sapkowski');
    await expect(next.locator('#book-genres')).toHaveValue('Fantasy, Klasyka');
    await expect(next.locator('#book-publisher')).toHaveValue('superNOWA');
  });

  test('adds the next volume of a part split into volumes', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Wiedźmin');
    const title = uniqueTitle('Krew elfów, tom 1');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    await seedBook(request, {
      title,
      series: { id: seriesId, slot: 'PART', part: 3 },
      volume: [1, 2],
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

  test('gives a book volumes without any series', async ({ page }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Ogniem i mieczem');
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill(title);
    await dialog.getByTestId('field-authors').fill('Henryk Sienkiewicz');
    await dialog.getByTestId('field-volume-number').fill('1');
    await dialog.getByTestId('field-volume-count').fill('2');
    await dialog.getByTestId('add-book').click();
    await expect(dialog).toBeHidden();

    const details = await library.openBook(title);
    await expect(details.getByTestId('details-series')).toHaveText('tom 1 z 2');
    await details.getByTestId('add-next-volume').click();
    const next = page.getByTestId('new-book-dialog');
    await expect(next.getByTestId('field-title')).toHaveValue(title);
    await expect(next.getByTestId('field-volume-number')).toHaveValue('2');
  });

  test('stacks the books of a series into one card on the shelf', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Trylogia');
    const seriesId = await seedSeries(request, name, ['Klasyka']);
    const first = uniqueTitle('Ogniem i mieczem');
    const second = uniqueTitle('Potop');
    await seedBook(request, { title: first, series: { id: seriesId, slot: 'PART', part: 1 } });
    await seedBook(request, { title: second, series: { id: seriesId, slot: 'PART', part: 2 } });
    await library.open();

    await page.getByTestId('sort').selectOption('RECENTLY_ADDED');
    const stack = page.getByTestId('series-stack').first();
    await expect(stack).toContainText(name);
    await expect(stack.getByTestId('series-stack-count')).toHaveText('Seria · przeczytane 0 z 2');
    await expect(library.card(first)).toHaveCount(0);

    await stack.click();
    await expect(page.getByTestId('filter-series')).toHaveValue(seriesId);
    await expect(page.getByTestId('book-card')).toHaveCount(2);
    await expect(page.getByTestId('book-card').nth(0)).toContainText(first);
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

    const covers = page.getByTestId('series-book');
    await covers.filter({ hasText: sword }).dragTo(covers.filter({ hasText: lastWish }));
    await expect(page.getByTestId('book-card').nth(1)).toContainText(sword);
    await expect(library.card(sword).getByTestId('card-series')).toHaveText(`${name}, cz. 1`);

    await covers.filter({ hasText: sword }).getByTestId('book-card').press('Alt+ArrowRight');
    await expect(page.getByTestId('book-card').nth(1)).toContainText(lastWish);
    await covers.filter({ hasText: sword }).getByTestId('book-card').press('Alt+ArrowLeft');
    await expect(page.getByTestId('book-card').nth(1)).toContainText(sword);
    await expect(panel.getByTestId('series-save')).toBeEnabled();
    await page.reload();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    await expect(page.getByTestId('book-card').nth(1)).toContainText(lastWish);
    await expect(panel.getByTestId('series-save')).toBeDisabled();

    await covers.filter({ hasText: sword }).dragTo(covers.filter({ hasText: lastWish }));
    const renamed = uniqueTitle('Saga o wiedźminie');
    await panel.getByTestId('series-name').fill(renamed);
    await panel.getByTestId('series-genres').fill('Dark fantasy');
    await panel.getByTestId('series-save').click();
    await expect(library.card(lastWish).getByTestId('card-series')).toHaveText(`${renamed}, cz. 2`);
    await expect(panel.getByTestId('series-save')).toBeDisabled();
    await page.reload();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    await expect(page.getByTestId('book-card').nth(1)).toContainText(sword);
    await library.card(sword).click();
    const details = page.getByTestId('book-dialog');
    await expect(details).toContainText('Dark fantasy, Klasyka');
  });

  test('keeps books without numbers in the order they were dragged to', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('World of Warcraft');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    const first = uniqueTitle('Dzień smoka');
    const arthas = uniqueTitle('Arthas');
    const illidan = uniqueTitle('Illidan');
    const wolfheart = uniqueTitle('Serce wilka');
    await seedBook(request, { title: first, series: { id: seriesId, slot: 'PART', part: 1 } });
    for (const title of [arthas, illidan, wolfheart]) {
      await seedBook(request, { title, series: { id: seriesId, slot: 'UNNUMBERED' } });
    }
    await library.open();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    const panel = page.getByTestId('series-panel');
    const cards = page.getByTestId('book-card');
    await expect(cards.nth(0)).toContainText(first);
    await expect(cards.nth(1)).toContainText(arthas);
    await expect(cards.nth(3)).toContainText(wolfheart);

    const covers = page.getByTestId('series-book');
    await covers.filter({ hasText: wolfheart }).dragTo(covers.filter({ hasText: arthas }));
    await expect(cards.nth(1)).toContainText(wolfheart);
    await expect(cards.nth(2)).toContainText(arthas);
    await covers.filter({ hasText: illidan }).dragTo(covers.filter({ hasText: first }));
    await expect(cards.nth(0)).toContainText(first);
    await expect(cards.nth(3)).toContainText(illidan);
    await panel.getByTestId('series-save').click();
    await expect(panel.getByTestId('series-save')).toBeDisabled();

    await page.reload();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    await expect(cards.nth(1)).toContainText(wolfheart);
    await expect(cards.nth(2)).toContainText(arthas);
    await expect(cards.nth(3)).toContainText(illidan);
    await expect(library.card(wolfheart).getByTestId('card-series')).toHaveText(name);
  });

  test('asks before leaving a series with unsaved changes', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Niezapisana');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    await seedBook(request, {
      title: uniqueTitle('Tom pierwszy'),
      series: { id: seriesId, slot: 'PART', part: 1 },
    });
    await library.open();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    const panel = page.getByTestId('series-panel');
    const confirm = page.getByTestId('confirm');

    await panel.getByTestId('series-close').click();
    await expect(panel).toBeHidden();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });

    await panel.getByTestId('series-name').fill(`${name} zmieniona`);
    await panel.getByTestId('series-close').click();
    await expect(confirm).toBeVisible();
    await confirm.getByRole('button', { name: 'Wróć do serii' }).click();
    await expect(panel.getByTestId('series-name')).toHaveValue(`${name} zmieniona`);

    await page.getByTestId('shelf-genres').click();
    await expect(confirm).toBeVisible();
    await confirm.getByRole('button', { name: 'Wróć do serii' }).click();
    await expect(panel).toBeVisible();
    await expect(page.getByTestId('shelf-genres')).toBeFocused();

    await page.getByTestId('search').pressSequentially('x');
    await expect(confirm).toBeVisible();
    await confirm.getByRole('button', { name: 'Wróć do serii' }).click();
    await expect(page.getByTestId('search')).toHaveValue('');
    await expect(panel.getByTestId('series-name')).toHaveValue(`${name} zmieniona`);

    await panel.getByTestId('series-close').click();
    await confirm.getByRole('button', { name: 'Porzuć zmiany' }).click();
    await expect(panel).toBeHidden();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    await expect(panel.getByTestId('series-name')).toHaveValue(name);
    await expect(panel.getByTestId('series-save')).toBeDisabled();
  });

  test('names the authors of a series written by many people', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Stranger Things');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    const authors = ['Gwenda Bond', 'Brenna Yovanoff', 'Adam Christopher'];
    for (const [index, author] of authors.entries()) {
      await seedBook(request, {
        title: uniqueTitle('Hawkins'),
        authors: [author],
        series: { id: seriesId, slot: 'PART', part: index + 1 },
      });
    }
    await library.open();

    await library.search(name);

    const stack = page.getByTestId('series-stack');
    await expect(stack.getByTestId('series-stack-authors')).toHaveText('Różni autorzy');
  });

  test('finds a whole series by one of its books and searches inside it', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const name = uniqueTitle('Warcraft');
    const sylvanas = uniqueTitle('Sylwana');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    await seedBook(request, { title: sylvanas, series: { id: seriesId, slot: 'PART', part: 2 } });
    await seedBook(request, {
      title: uniqueTitle('Wojna starożytnych'),
      series: { id: seriesId, slot: 'PART', part: 1 },
    });
    await library.open();

    await library.search(sylvanas);
    const stack = page.getByTestId('series-stack');
    await expect(stack).toHaveCount(1);
    await expect(stack).toContainText(name);
    await expect(stack.getByTestId('series-stack-count')).toContainText('2');

    await stack.click();
    const panel = page.getByTestId('series-panel');
    await expect(panel).toBeVisible();
    await expect(page.getByTestId('search')).toHaveValue('');
    await expect(page.getByTestId('count')).toContainText('2 z 2');
    await expect(page.getByTestId('sort')).toBeDisabled();
    await expect(page.getByTestId('filter-color')).toBeDisabled();

    await library.search(sylvanas);
    await expect(page.getByTestId('series-book')).toHaveCount(1);
    await expect(page.getByTestId('count')).toContainText('1 z 2');
    await expect(panel.getByTestId('series-order-hint')).toContainText('Wyczyść wyszukiwanie');

    await library.search('nie ma takiej');
    const nothingFound = page.getByTestId('series-nothing-found');
    await expect(nothingFound).toContainText('Brak wyników');
    await expect(panel.getByTestId('series-walk-start')).toBeDisabled();
    await nothingFound.getByRole('button', { name: 'Wyczyść wyszukiwanie' }).click();
    await expect(page.getByTestId('series-book')).toHaveCount(2);
  });
});
