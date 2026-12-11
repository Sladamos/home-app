import { expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

test.describe('statistics', () => {
  test('sums up a chosen year and ranks the books of a month', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const best = uniqueTitle('Solaris');
    const second = uniqueTitle('Eden');
    await seedBook(request, { title: best, rating: 5, pages: 200, finishedOn: '2019-03-10' });
    await seedBook(request, { title: second, rating: 3, pages: 300, finishedOn: '2019-03-20' });
    await library.open();

    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2019').click();

    await expect(page.getByTestId('statistics-books')).toHaveText('2');
    await expect(page.getByTestId('statistics-pages')).toHaveText('500');
    await page.getByTestId('statistics-bar-3').click();
    const month = page.getByTestId('statistics-month');
    await expect(month).toContainText('Marzec 2019');
    await expect(month.getByTestId('month-books')).toHaveText('2');
    const ranking = month.getByTestId('month-rank-item');
    await expect(ranking.first()).toContainText(best);
    await expect(ranking.first().getByTestId('month-book-badge')).toBeVisible();

    await ranking.filter({ hasText: second }).getByTestId('make-month-book').click();

    await expect(ranking.filter({ hasText: second }).getByTestId('month-book-badge')).toBeVisible();
    await page.reload();
    await page.getByTestId('statistics-year-2019').click();
    await page.getByTestId('month-select').selectOption('3');
    await expect(
      page
        .getByTestId('month-rank-item')
        .filter({ hasText: second })
        .getByTestId('month-book-badge'),
    ).toBeVisible();
  });

  test('chooses the book of the year among the books of the months', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const march = uniqueTitle('Lalka');
    const july = uniqueTitle('Faraon');
    await seedBook(request, { title: march, rating: 5, pages: 600, finishedOn: '2018-03-10' });
    await seedBook(request, { title: july, rating: 4, pages: 500, finishedOn: '2018-07-20' });
    await library.open();
    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2018').click();

    await page.getByTestId('choose-year-book').click();
    const chooser = page.getByTestId('award-chooser');
    await expect(chooser.getByTestId('award-choice')).toHaveCount(2);
    await chooser.getByTestId('award-choice').filter({ hasText: july }).click();

    await expect(chooser).toBeHidden();
    await expect(page.getByTestId('month-pick-7')).toContainText('Książka roku');
  });

  test('sets the goal of the challenge and asks before losing an unsaved one', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    await seedBook(request, { title: uniqueTitle('Wyzwanie'), finishedOn: '2017-05-10' });
    await library.open();
    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2017').click();
    const challenge = page.getByTestId('statistics-challenge');

    await challenge.getByTestId('challenge-edit').click();
    const dialog = page.getByTestId('challenge-dialog');
    await dialog.getByTestId('challenge-books').fill('12');
    await dialog.getByTestId('challenge-cancel').click();
    await expect(library.confirm()).toContainText('Porzucić zmiany?');
    await library.confirm().getByRole('button', { name: 'Wróć do wyzwania' }).click();
    await expect(dialog).toBeVisible();
    await dialog.getByTestId('challenge-save').click();

    await expect(dialog).toBeHidden();
    await expect(challenge).toContainText('Cel: 12 książek w roku');
    await expect(challenge.getByTestId('challenge-done')).toHaveText('1');

    await challenge.getByTestId('challenge-edit').click();
    await dialog.getByTestId('challenge-books').fill('20');
    await page.goBack();
    await expect(library.confirm()).toContainText('Porzucić zmiany?');
    await library.confirm().getByRole('button', { name: 'Porzuć zmiany' }).click();
    await expect(page.getByTestId('hero')).toBeVisible();
    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2017').click();
    await expect(page.getByTestId('statistics-challenge')).toContainText('Cel: 12 książek w roku');
  });

  test('opens a book of the month summary and shows its pages after they are added', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Bracia');
    await seedBook(request, { title, finishedOn: '2015-08-08' });
    await library.open();
    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2015').click();
    await page.getByTestId('statistics-bar-8').click();

    const row = page.getByTestId('month-rank-item').filter({ hasText: title });
    await row.getByTestId('month-rank-open').click();
    const dialog = page.getByTestId('book-dialog');
    await expect(dialog.getByRole('heading', { name: title })).toBeVisible();
    await dialog.getByTestId('edit').click();
    await dialog.getByTestId('field-pages').fill('321');
    await dialog.getByTestId('back-to-book').click();
    await dialog.getByTestId('save').click();
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
    await dialog.getByTestId('close').click();

    await expect(row).toContainText('321 stron');
  });

  test('opens a recently read book', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Ostatnia');
    await seedBook(request, { title, pages: 120, finishedOn: '2017-03-08' });
    await library.open();
    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2017').click();

    await page.getByTestId('statistics-recent').getByRole('button', { name: title }).click();

    await expect(
      page.getByTestId('book-dialog').getByRole('heading', { name: title }),
    ).toBeVisible();
  });
});

test.describe('reading time', () => {
  test('sets the reading pace in the statistics and a genre factor on the genres page', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const genre = uniqueTitle('Gatunek');
    const comics = uniqueTitle('Komiks');
    await seedBook(request, { title: uniqueTitle('Kaczor'), genres: [comics] });
    await seedBook(request, {
      title: uniqueTitle('Tempo'),
      genres: [genre],
      pages: 300,
      finishedOn: '2016-05-10',
    });
    await library.open();
    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('statistics-year-2016').click();
    await expect(page.getByTestId('statistics-hours')).toContainText('ok. 8 h');

    await page.getByTestId('reading-pace-open').click();
    const dialog = page.getByTestId('reading-pace-dialog');
    await expect(dialog.getByTestId('pace-AVERAGE')).toHaveAttribute('aria-checked', 'true');
    await dialog.getByTestId('pace-FAST').click();
    await expect(dialog).toBeHidden();
    await expect(page.getByTestId('statistics-hours')).toContainText('ok. 5 h');

    await page.getByTestId('shelf-genres').click();
    const row = page
      .getByTestId('genre-row')
      .filter({ has: page.locator('.genre-name', { hasText: genre }) });
    await row.getByTestId('genre-reading-factor').fill('2');
    await row.getByTestId('genre-reading-factor').press('Enter');
    await expect(library.toast()).toContainText(`„${genre}”: czas czytania ×2,0.`);
    await row.getByTestId('genre-reading-factor-reset').click();
    await expect(row.getByTestId('genre-reading-factor')).toHaveValue('1.0');

    await row.getByTestId('genre-merge').selectOption({ label: comics });
    await expect(page.getByRole('alertdialog')).toContainText(
      `Czas czytania zostaje ×0,3, jak w „${comics}”.`,
    );
    await page.getByRole('alertdialog').getByRole('button', { name: 'Anuluj' }).click();

    await page.getByTestId('shelf-statistics').click();
    await page.getByTestId('reading-pace-open').click();
    await page.getByTestId('reading-pace-dialog').getByTestId('pace-AVERAGE').click();
    await expect(page.getByTestId('reading-pace-dialog')).toBeHidden();
  });
});

test.describe('random book', () => {
  test('draws an unread book from the shelf and opens it', async ({ page, request }) => {
    const library = new LibraryPage(page);
    await seedBook(request, { title: uniqueTitle('Do przeczytania') });
    await library.open();

    await page.getByTestId('random-book-open-dialog').click();
    const random = page.getByTestId('random-book');
    const title = random.getByTestId('random-book-title');
    await expect(title).not.toBeEmpty();
    const drawn = (await title.textContent())?.trim() ?? '';
    await random.getByTestId('random-book-open').click();

    await expect(random).toBeHidden();
    await expect(
      page.getByTestId('book-dialog').getByRole('heading', { name: drawn }),
    ).toBeVisible();
  });
});
