import { expect, test } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';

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
    await page.getByRole('button', { name: 'Wyczyść wyszukiwanie' }).click();
    await expect(page.getByTestId('search')).toHaveValue('');
  });
});
