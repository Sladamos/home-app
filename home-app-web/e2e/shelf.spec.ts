import { Locator, Page, expect } from '@playwright/test';
import { LibraryPage, seedBook, seedSeries, uniqueTitle } from './library';
import { test } from './test';

async function scrollUntilVisible(page: Page, book: Locator): Promise<void> {
  await expect(async () => {
    await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight));
    await expect(book).toBeInViewport({ timeout: 500 });
  }).toPass();
}

test.describe('shelf', () => {
  test('pages through a long search result', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Seria');
    for (let volume = 1; volume <= 14; volume++) {
      await seedBook(request, { title: `${prefix} tom ${String(volume).padStart(2, '0')}` });
    }
    await library.open();

    await library.search(prefix);
    await expect(page.getByTestId('count')).toContainText('14 z');
    await expect(library.card(prefix)).toHaveCount(12);
    await page.getByTestId('load-more').click();
    await expect(library.card(prefix)).toHaveCount(14);
    await expect(page.getByText('To już wszystkie książki (14).')).toBeVisible();
  });

  test('filters by reading and sorts by rating', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Półka');
    await seedBook(request, { title: `${prefix} A`, rating: 2 });
    await seedBook(request, { title: `${prefix} B`, rating: 5 });
    await seedBook(request, { title: `${prefix} C`, reading: 'FINISHED' });
    await library.open();

    await library.search(prefix);
    await page.getByTestId('sort').selectOption('RATING');
    await expect(library.card(prefix).first()).toContainText(`${prefix} B`);

    await page.getByTestId('filter-reading').selectOption('FINISHED');
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(prefix)).toContainText(`${prefix} C`);
  });

  test('shows all, read and unread books from the hero', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Czytanie');
    await seedBook(request, { title: `${prefix} przeczytana`, reading: 'FINISHED' });
    await seedBook(request, { title: `${prefix} nieprzeczytana` });
    await seedBook(request, {
      title: `${prefix} na liście`,
      reading: 'FINISHED',
      copy: 'WISHLIST',
    });
    await library.open();
    await library.search(prefix);

    await expect(page.getByTestId('hero').getByRole('button')).toHaveCount(3);
    await page.getByTestId('hero-FINISHED').click();
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(prefix)).toContainText(`${prefix} przeczytana`);
    await expect(page.getByTestId('hero-FINISHED')).toHaveAttribute('aria-pressed', 'true');

    await page.getByTestId('hero-NOT_FINISHED').click();
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(prefix)).toContainText(`${prefix} nieprzeczytana`);

    await page.getByTestId('hero-ALL').click();
    await expect(library.card(prefix)).toHaveCount(3);
    await expect(page.getByTestId('hero-ALL')).toHaveAttribute('aria-pressed', 'true');
  });

  test('counts the read and unread books outside the wishlist and shows them', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const read = page.getByTestId('reading-FINISHED');
    const unread = page.getByTestId('reading-NOT_FINISHED');
    await library.open();
    const readBefore = Number(await read.locator('b').textContent());
    const unreadBefore = Number(await unread.locator('b').textContent());
    const prefix = uniqueTitle('Postęp');
    await seedBook(request, { title: `${prefix} przeczytana`, reading: 'FINISHED' });
    await seedBook(request, { title: `${prefix} czytana`, reading: 'READING' });
    await seedBook(request, { title: `${prefix} nieruszona` });
    await seedBook(request, { title: `${prefix} wymarzona`, copy: 'WISHLIST' });

    await library.open();

    await expect(read.locator('b')).toHaveText(String(readBefore + 1));
    await expect(unread.locator('b')).toHaveText(String(unreadBefore + 2));
    await unread.click();
    await expect(unread).toHaveAttribute('aria-pressed', 'true');
    await library.search(prefix);
    await expect(library.card(prefix)).toHaveCount(2);
    await expect(library.card(`${prefix} czytana`)).toBeVisible();
    await expect(library.card(`${prefix} nieruszona`)).toBeVisible();
    await read.click();
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(`${prefix} przeczytana`)).toBeVisible();
    await page.getByTestId('shelf-ALL').click();
    await expect(read).toHaveAttribute('aria-pressed', 'false');
    await expect(library.card(prefix)).toHaveCount(4);
  });

  test('shows the wishlist from the side menu', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const wishlist = page.getByTestId('shelf-WISHLIST');
    await library.open();
    const wishedBefore = Number(await wishlist.locator('b').textContent());
    const prefix = uniqueTitle('Marzenie');
    await seedBook(request, { title: `${prefix} wymarzona`, copy: 'WISHLIST' });
    await seedBook(request, { title: `${prefix} na półce` });

    await library.open();

    await expect(wishlist.locator('b')).toHaveText(String(wishedBefore + 1));
    await wishlist.click();
    await expect(wishlist).toHaveAttribute('aria-pressed', 'true');
    await expect(page.getByTestId('shelf-ALL')).toHaveAttribute('aria-pressed', 'false');
    await library.search(prefix);
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(`${prefix} wymarzona`)).toBeVisible();
    await page.getByTestId('shelf-ALL').click();
    await expect(wishlist).toHaveAttribute('aria-pressed', 'false');
    await expect(library.card(prefix)).toHaveCount(2);
  });

  test('filters by a cover colour together with its shades', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Kolory');
    await seedBook(request, { title: `${prefix} granat`, coverColor: '#1d2f6b' });
    await seedBook(request, { title: `${prefix} błękit`, coverColor: '#3a6fd8' });
    await seedBook(request, { title: `${prefix} czerwień`, coverColor: '#b3262d' });
    await library.open();

    await library.search(prefix);
    await page.getByTestId('filter-color').selectOption('BLUE');
    await expect(library.card(prefix)).toHaveCount(2);
    await expect(library.card(`${prefix} czerwień`)).toHaveCount(0);

    await page.getByTestId('clear-filters').click();
    await expect(library.card(prefix)).toHaveCount(3);
  });

  test('finds multicoloured books by their own colour', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Perła');
    await seedBook(request, { title: `${prefix} kolorowa`, coverColor: '#c4b5fd' });
    await seedBook(request, { title: `${prefix} fioletowa`, coverColor: '#6d28d9' });
    await library.open();

    await library.search(prefix);
    await page.getByTestId('filter-color').selectOption('MULTICOLOR');
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(prefix)).toContainText('kolorowa');
  });

  test('offers only the languages the library has', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const basque = page.getByTestId('filter-language').locator('option[value="eu"]');
    await library.open();
    await expect(basque).toHaveCount(0);
    const title = uniqueTitle('Baskijska');
    await seedBook(request, { title, language: 'eu' });

    await library.open();

    await expect(basque).toHaveCount(1);
    await page.getByTestId('filter-language').selectOption('eu');
    await expect(library.card(title)).toBeVisible();
  });

  test('says what found nothing and offers to clear the search', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();

    const missing = uniqueTitle('nie ma takiej');
    await library.search(missing);
    await expect(page.getByTestId('empty-shelf')).toContainText(`Brak wyników dla „${missing}”`);
    await page
      .getByTestId('empty-shelf')
      .getByRole('button', { name: 'Wyczyść wyszukiwanie' })
      .click();
    await expect(page.getByTestId('search')).toHaveValue('');
  });

  test('keeps the place on the shelf after another page and after a series', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Miejsce');
    const seriesId = await seedSeries(request, `${prefix} 30 seria`, ['Fantasy']);
    for (let number = 10; number < 40; number++) {
      await seedBook(request, { title: `${prefix} ${number}` });
    }
    for (const part of [1, 2]) {
      await seedBook(request, {
        title: `${prefix} tom ${part}`,
        series: { id: seriesId, slot: 'PART', part },
      });
    }
    await library.open();
    const last = library.card(`${prefix} 39`);
    const stack = page.getByTestId('series-stack').filter({ hasText: prefix });
    await library.search(prefix);
    await scrollUntilVisible(page, last);

    await page.getByTestId('shelf-genres').click();
    await expect(page.getByTestId('hero')).toHaveCount(0);
    await page.getByTestId('shelf-ALL').click();
    await expect(last).toBeInViewport();

    await stack.scrollIntoViewIfNeeded();
    await stack.click();
    await expect(page.getByTestId('series-panel')).toBeVisible();
    await page.getByTestId('series-close').click();
    await expect(stack).toBeInViewport();
    await expect(library.card(prefix)).toHaveCount(30);
  });

  test('clears the search with one click', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Krzyżyk');
    await seedBook(request, { title });
    await library.open();
    const clear = page.getByTestId('search-clear');
    await expect(clear).toBeHidden();
    await library.search(title);
    await expect(library.card(title)).toBeVisible();

    await clear.click();

    await expect(page.getByTestId('search')).toHaveValue('');
    await expect(page.getByTestId('search')).toBeFocused();
    await expect(page.getByTestId('count')).not.toContainText(title);
    await expect(clear).toBeHidden();
  });

  test('keeps the typed search away when it is cleared before it starts', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('search').fill('nic takiego nie ma');
    await page.getByTestId('search-clear').click();

    await expect(page.getByTestId('search')).toHaveValue('');
    await expect(page.getByTestId('empty-shelf')).toHaveCount(0);
  });

  test('goes to the very top when the books are chosen again from the menu', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Góra');
    for (let number = 10; number < 40; number++) {
      await seedBook(request, { title: `${prefix} ${number}`, reading: 'FINISHED' });
    }
    await library.open();
    await library.search(prefix);

    for (const choice of ['shelf-ALL', 'reading-FINISHED', 'reading-FINISHED']) {
      await scrollUntilVisible(page, library.card(`${prefix} 39`));
      await page.getByTestId(choice).click();
      await expect(library.card(prefix)).toHaveCount(12);
      await expect(page.getByTestId('hero')).toBeInViewport({ ratio: 1 });
      await expect(page.getByTestId('search')).toBeInViewport({ ratio: 1 });
    }
  });

  test('filters the wishlist and names the read books plainly', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const prefix = uniqueTitle('Życzenie');
    await seedBook(request, { title: `${prefix} wymarzona`, copy: 'WISHLIST' });
    await seedBook(request, { title: `${prefix} przeczytana`, reading: 'FINISHED' });
    await library.open();
    await library.search(prefix);
    const state = page.getByTestId('filter-copy');

    await state.selectOption('WISHLIST');
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(library.card(prefix)).toContainText('wymarzona');
    await expect(page.getByTestId('count')).toContainText('Lista życzeń');

    await page.getByTestId('clear-filters').click();
    await expect(library.card(prefix)).toHaveCount(2);
    await expect(state).toHaveValue('');

    await page.getByTestId('hero-FINISHED').click();
    await expect(library.card(prefix)).toHaveCount(1);
    await expect(page.getByTestId('count')).toContainText('Przeczytane');
  });
});
