import { readFileSync } from 'node:fs';
import { expect } from '@playwright/test';
import { LibraryPage, seedBook, seedSeries, uniqueTitle } from './library';
import { test } from './test';

test.describe('book data from the internet', () => {
  test('fills a new book with the chosen and corrected data', async ({ page }) => {
    const title = uniqueTitle('Sezon burz');
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill('Sezon');
    await dialog.getByTestId('field-isbn').fill('978-83-7578-059-8');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel.getByTestId('lookup-sources')).toContainText(
      'Biblioteka Narodowa: znaleziono',
    );
    const titleRow = panel.locator('[data-field="title"]');
    await expect(titleRow.getByTestId('lookup-choose')).not.toBeChecked();
    await expect(
      panel.locator('[data-field="authors"]').getByTestId('lookup-choose'),
    ).toBeChecked();
    await titleRow.getByTestId('lookup-value').fill(title);
    await expect(titleRow.getByTestId('lookup-choose')).toBeChecked();
    await panel.locator('[data-field="pages"]').getByTestId('lookup-choose').uncheck();
    await panel.getByTestId('lookup-apply').click();

    await expect(panel).toBeHidden();
    await expect(dialog.getByTestId('field-title')).toHaveValue(title);
    await expect(dialog.getByTestId('field-authors')).toHaveValue('Andrzej Sapkowski');
    await expect(dialog.getByTestId('field-pages')).toHaveValue('');
    await expect(dialog.getByTestId('field-series')).toHaveValue('Wiedźmin');
    await expect(dialog.getByTestId('field-series-part')).toHaveValue('8');
    await expect(dialog.getByTestId('field-genres')).toHaveValue(/Fantasy/);
    await expect(dialog.getByRole('button', { name: 'Usuń zdjęcie' })).toBeVisible();
    await dialog.getByTestId('add-book').click();
    await expect(dialog).toBeHidden();

    const details = await library.openBook(title);
    await expect(details).toContainText('SuperNowa');
    await expect(details.getByTestId('details-series')).toContainText('Wiedźmin');
  });

  test('goes through a whole series book by book', async ({ page, request }) => {
    const name = uniqueTitle('Wiedźmin');
    const seriesId = await seedSeries(request, name, ['Fantasy']);
    const withIsbn = uniqueTitle('Sezon');
    const withoutIsbn = uniqueTitle('Coś bez numeru');
    await seedBook(request, {
      title: withIsbn,
      isbn: '9788375780598',
      series: { id: seriesId, slot: 'PART', part: 1 },
    });
    await seedBook(request, {
      title: withoutIsbn,
      series: { id: seriesId, slot: 'PART', part: 2 },
    });
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('filter-series').selectOption({ value: seriesId });
    await expect(page.getByTestId('book-card')).toHaveCount(2);

    await page.getByTestId('series-walk-start').click();
    const dialog = page.getByTestId('book-dialog');
    const walk = dialog.getByTestId('book-walk');
    await expect(walk).toContainText('Książka 1 z 2');
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel.getByTestId('lookup-sources')).toContainText(
      'Biblioteka Narodowa: znaleziono',
    );
    await panel.locator('[data-field="series"]').getByTestId('lookup-choose').uncheck();
    await panel.getByTestId('lookup-apply').click();
    await expect(panel).toBeHidden();
    await expect(dialog.locator('#book-publisher')).toHaveValue('SuperNowa');
    const walkState = dialog.getByTestId('walk-book-state');
    await walkState.getByTestId('reading-FINISHED').click();
    await walk.getByTestId('book-walk-next').click();

    await expect(walk).toContainText('Książka 2 z 2');
    await expect(dialog).toContainText(withoutIsbn);
    await expect(walk.getByTestId('book-walk-no-isbn')).toBeVisible();
    await expect(panel).toBeHidden();
    const candidates = page.getByTestId('isbn-candidates');
    await expect(candidates.getByTestId('candidates-nothing')).toBeVisible();
    await candidates.getByTestId('candidates-close').click();
    await walk.getByTestId('book-walk-next').click();

    await expect(dialog).toBeHidden();
    await expect(page.getByText(`Przejrzano całą serię „${name}”.`)).toBeVisible();
    const details = await library.openBook(withIsbn);
    await expect(details).toContainText('SuperNowa');
    await expect(details.getByTestId('reading-FINISHED')).toHaveAttribute('aria-pressed', 'true');
  });

  test('says so when no source knows the ISBN and keeps the form open', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await expect(dialog.getByTestId('isbn-lookup')).toBeDisabled();
    await dialog.getByTestId('field-isbn').fill('978-0-306-40615-7');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel.getByTestId('lookup-nothing')).toBeVisible();
    await expect(panel.getByTestId('lookup-apply')).toBeDisabled();
    await page.keyboard.press('Escape');

    await expect(panel).toBeHidden();
    await expect(dialog).toBeVisible();
    await expect(dialog.getByTestId('field-isbn')).toHaveValue('978-0-306-40615-7');
  });

  test('offers the publisher cover and different covers of other editions', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-isbn').fill('978-83-11-16146-7');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    const options = panel.getByTestId('lookup-cover-option');
    await expect(panel.getByTestId('lookup-cover-loading')).toHaveCount(0);
    await expect(options).toHaveCount(3);
    await expect(options.first()).toHaveAttribute('aria-checked', 'true');
    await expect(options.first()).toContainText('To wydanie');
    await expect(options.nth(1)).toContainText('Inne wydanie');
    await expect(
      panel.locator('[data-field="description"]').getByTestId('lookup-value'),
    ).toHaveValue(/^Odrzucana przez/);

    await options.nth(1).click();
    await expect(options.nth(1)).toHaveAttribute('aria-checked', 'true');
    await expect(options.first()).toHaveAttribute('aria-checked', 'false');
    await panel.getByTestId('lookup-apply').click();

    await expect(panel).toBeHidden();
    await expect(dialog.getByTestId('field-title')).toHaveValue('Folwark zwierzęcy');
    await expect(dialog.getByRole('button', { name: 'Usuń zdjęcie' })).toBeVisible();
  });

  test('fills an English book with Polish genres and its language', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-isbn').fill('978-0-06-267118-9');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel.getByTestId('lookup-sources')).toContainText(
      'Biblioteka Kongresu USA: znaleziono',
    );
    await expect(panel.getByTestId('lookup-genre')).toContainText(['Historyczna']);
    await panel.getByTestId('lookup-apply').click();

    await expect(panel).toBeHidden();
    await expect(dialog.getByTestId('field-title')).toHaveValue('The Night Watchman');
    await expect(dialog.getByTestId('field-authors')).toHaveValue('Louise Erdrich');
    await expect(dialog.getByTestId('field-language')).toHaveValue('en');
    await expect(dialog.getByTestId('field-genres')).toHaveValue(/Historyczna/);
  });

  test('puts the volume apart from the title and finds covers in the Internet Archive', async ({
    page,
  }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-isbn').fill('978-83-08-06017-9');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel.locator('[data-field="volume"]').getByTestId('lookup-value')).toHaveValue(
      '1',
    );
    await expect(panel.getByTestId('lookup-cover-loading')).toHaveCount(0);
    await expect(panel.getByTestId('lookup-cover-option').first()).toContainText('Inne wydanie');
    await panel.getByTestId('lookup-apply').click();

    await expect(panel).toBeHidden();
    await expect(dialog.getByTestId('field-title')).toHaveValue('Potop');
    await expect(dialog.getByLabel('Numer tomu')).toHaveValue('1');
  });

  test('takes a cover the user found and pasted when no source has it', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-title').fill('Potop');
    await dialog.getByTestId('field-isbn').fill('978-0-306-40615-7');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    await expect(panel.getByTestId('lookup-nothing')).toBeVisible();
    await expect(panel.getByTestId('lookup-search-cover')).toHaveAttribute(
      'href',
      /google\.com\/search\?tbm=isch&q=Potop/,
    );
    const paste = panel.getByTestId('lookup-paste-cover');
    await paste.fill('to nie jest link');
    await paste.press('Enter');
    await expect(panel.getByTestId('lookup-paste-failed')).toBeVisible();

    const picture = [...readFileSync('e2e/fixtures/other-edition-cover-a.png')];
    await paste.evaluate((field, bytes) => {
      const clipboard = new DataTransfer();
      clipboard.items.add(new File([new Uint8Array(bytes)], 'okladka.png', { type: 'image/png' }));
      field.dispatchEvent(new ClipboardEvent('paste', { clipboardData: clipboard, bubbles: true }));
    }, picture);
    const pasted = panel.locator('[data-cover="pasted"]');
    await expect(pasted).toHaveAttribute('aria-checked', 'true');
    await expect(pasted).toContainText('Wklejona');
    await panel.getByTestId('lookup-apply').click();

    await expect(panel).toBeHidden();
    await expect(dialog.getByRole('button', { name: 'Usuń zdjęcie' })).toBeVisible();
  });

  test('fetches a cover from a pasted link', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    await page.getByTestId('add-book-open').click();
    const dialog = page.getByTestId('new-book-dialog');
    await dialog.getByTestId('field-isbn').fill('978-83-08-06017-9');

    await dialog.getByTestId('isbn-lookup').click();
    const panel = page.getByTestId('isbn-lookup-panel');
    const paste = panel.getByTestId('lookup-paste-cover');
    await paste.fill('http://localhost:8091/elibri/potop-wielka-kolekcja.jpg');
    await paste.press('Enter');

    const pasted = panel.locator('[data-cover="pasted"]');
    await expect(pasted).toHaveAttribute('aria-checked', 'true');
    await expect(panel.getByTestId('lookup-cover-option').first()).toHaveAttribute(
      'data-cover',
      'pasted',
    );
  });

  test('completes the chosen missing data book by book from the side menu', async ({
    page,
    request,
  }) => {
    await seedBook(request, { title: uniqueTitle('Bez numeru') });
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('complete-data').click();
    const isbnRow = page.getByTestId('missing-ISBN');
    await expect(isbnRow).toContainText(/\d+\s*książ/);
    await expect(page.getByTestId('complete-start')).toBeDisabled();
    await isbnRow.click();
    await expect(isbnRow).toHaveAttribute('aria-pressed', 'true');
    await page.getByTestId('complete-start').click();

    const walk = page.getByTestId('book-dialog').getByTestId('book-walk');
    await expect(walk).toContainText('Uzupełniasz brakujące dane');
    await expect(walk).toContainText(/Książka 1 z \d+/);
    await expect(walk.getByTestId('book-walk-missing')).toHaveText('Brakuje: ISBN');
    await expect(page.getByTestId('book-dialog').getByTestId('field-title')).toBeVisible();
    await expect(page.getByTestId('isbn-candidates')).toBeHidden();
    await expect(page.getByTestId('isbn-lookup-panel')).toBeHidden();
    await walk.getByTestId('book-walk-stop').click();
    await expect(walk).toBeHidden();
  });
});
