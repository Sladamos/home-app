import { expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

test.describe('book details', () => {
  test('saves rating, favourite and reading together with one Save', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Cyberiada');
    await seedBook(request, { title });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('rate-4').click();
    await dialog.getByTestId('favorite').click();
    await dialog.getByTestId('reading-READING').click();
    await expect(dialog.getByTestId('footer')).toContainText(
      'Niezapisane: status przeczytania, ocena, ulubiona',
    );
    await dialog.getByTestId('save').click();

    await expect(library.toast()).toContainText(`Zapisano zmiany w „${title}”.`);
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
    await dialog.getByTestId('close').click();
    await expect(library.card(title)).toContainText('Czytam');
    await expect(library.card(title).getByRole('img', { name: 'Ocena 4 z 5' })).toBeVisible();

    await page.reload();
    const reopened = await library.openBook(title);
    await expect(reopened.getByTestId('favorite')).toHaveAttribute('aria-pressed', 'true');
    await expect(reopened.getByTestId('reading-READING')).toHaveAttribute('aria-pressed', 'true');
  });

  test('lends a book, corrects the borrower and takes it back', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Lalka');
    await seedBook(request, { title, authors: ['Bolesław Prus'] });
    await library.open();

    const dialog = await library.openBook(title);
    await expect(dialog.getByTestId('copy-BORROWED_FROM')).toBeDisabled();
    await dialog.getByTestId('copy-LENT_TO').click();
    await dialog.getByTestId('save').click();
    await expect(dialog).toContainText('Podaj, komu.');

    await dialog.getByTestId('copy-person').fill('Anna');
    await dialog.getByTestId('save').click();
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
    await expect(dialog).toContainText('Anna');

    await dialog.getByRole('button', { name: 'Popraw osobę lub datę' }).click();
    await dialog.getByTestId('copy-person').fill('Ola');
    await dialog.getByTestId('copy-since').click();
    await page.getByRole('button', { name: 'Dzisiaj' }).click();
    await dialog.getByTestId('save').click();
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
    await dialog.getByTestId('close').click();
    await expect(library.card(title)).toContainText('Pożyczona: Ola');

    const again = await library.openBook(title);
    await again.getByTestId('copy-ON_SHELF').click();
    await again.getByTestId('save').click();
    await expect(again.getByTestId('footer')).toContainText('Wszystko zapisane');
    await again.getByTestId('close').click();
    await expect(library.card(title)).toContainText('Na półce');
  });

  test('suggests today when a book becomes finished and lets another day be picked', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Hobbit');
    await seedBook(request, { title });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('reading-FINISHED').click();
    await expect(dialog).not.toContainText('bez daty');
    await dialog.getByTestId('finished-on').click();
    await page.getByRole('button', { name: 'Dzisiaj' }).click();
    await dialog.getByTestId('save').click();

    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
    await expect(dialog).not.toContainText('bez daty');
  });

  test('jumps to a month and year of the calendar with one click on its title', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Luty');
    await seedBook(request, { title });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('reading-FINISHED').click();
    await dialog.getByTestId('finished-on').click();
    await page.getByTestId('date-month-year').click();
    await page.getByTestId('date-year').selectOption('2023');
    await page.getByTestId('date-month-2').click();
    await expect(page.getByTestId('date-month-year')).toHaveText('luty 2023');
    await page.getByRole('button', { name: '14 lutego 2023' }).click();

    await expect(dialog).toContainText('14 lutego 2023');
    await dialog.getByTestId('save').click();
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
  });

  test('takes the day of finishing typed with the keyboard', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Solaris');
    await seedBook(request, { title });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('reading-FINISHED').click();
    await dialog.getByTestId('finished-on').click();
    await expect(dialog.getByRole('textbox', { name: 'Wybierz datę' })).toBeFocused();
    await page.keyboard.type('14022023');
    await page.keyboard.press('Enter');

    await expect(dialog).toContainText('14 lutego 2023');
    await dialog.getByTestId('save').click();
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
  });

  test('asks before throwing away unsaved changes and lists them', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Ferdydurke');
    await seedBook(request, { title, rating: 2 });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('rate-5').click();
    await dialog.getByTestId('edit').click();
    await expect(dialog.getByRole('heading', { name: 'Edytuj książkę' })).toBeVisible();
    await dialog.getByTestId('back-to-book').click();
    await expect(dialog.getByTestId('footer')).toContainText('Niezapisane: ocena');

    await page.keyboard.press('Escape');
    await expect(library.confirm()).toContainText('Porzucić zmiany?');
    await expect(library.confirm()).toContainText('ocena');
    await library.confirm().getByRole('button', { name: 'Wróć do książki' }).click();
    await expect(dialog).toBeVisible();

    await dialog.getByTestId('close').click();
    await library.confirm().getByRole('button', { name: 'Porzuć zmiany' }).click();
    await expect(dialog).toBeHidden();
    await expect(library.card(title).getByRole('img', { name: 'Ocena 2 z 5' })).toBeVisible();
  });

  test('edits the title in the form and saves it in the book window', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Pan Tadeusz');
    const newTitle = `${title} – wydanie II`;
    await seedBook(request, { title, authors: ['Adam Mickiewicz'] });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('edit').click();
    await dialog.getByTestId('field-title').fill(newTitle);
    await dialog.getByTestId('back-to-book').click();
    await expect(dialog.getByTestId('footer')).toContainText('Niezapisane: tytuł');
    await dialog.getByTestId('save').click();

    await expect(dialog.getByRole('heading', { name: newTitle })).toBeVisible();
    await expect(dialog.getByTestId('footer')).toContainText('Wszystko zapisane');
  });

  test('keeps the book window open when the form has errors', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Chłopi');
    await seedBook(request, { title });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('edit').click();
    await dialog.getByTestId('field-title').fill('');
    await dialog.getByTestId('back-to-book').click();
    await dialog.getByTestId('save').click();

    await expect(dialog.getByTestId('footer')).toContainText(
      'Nie zapisano. Popraw w edycji: tytuł',
    );
    await dialog.getByRole('button', { name: 'Popraw dane' }).click();
    await expect(dialog).toContainText('Podaj tytuł.');
  });

  test('duplicates a book under a numbered title', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Bieguni');
    await seedBook(request, { title, authors: ['Olga Tokarczuk'] });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('duplicate').click();

    await expect(dialog.getByRole('heading', { name: `${title} (1)` })).toBeVisible();
    await expect(library.toast()).toContainText(`Dodano duplikat „${title} (1)”.`);
  });

  test('offers the whole description only when it does not fit', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const shortTitle = uniqueTitle('Krótki opis');
    const longTitle = uniqueTitle('Długi opis');
    const sentence = 'Opowieść o podróży przez gwiazdy, pełna przygód i nieoczekiwanych spotkań. ';
    await seedBook(request, { title: shortTitle, description: sentence });
    await seedBook(request, { title: longTitle, description: sentence.repeat(3).trim() });
    await library.open();

    const shortDialog = await library.openBook(shortTitle);
    await expect(shortDialog.getByText('Opowieść o podróży')).toBeVisible();
    await expect(shortDialog.getByRole('button', { name: 'Pokaż cały opis' })).toHaveCount(0);
    await page.keyboard.press('Escape');

    await page.setViewportSize({ width: 390, height: 844 });
    const longDialog = await library.openBook(longTitle);
    await longDialog.getByRole('button', { name: 'Pokaż cały opis' }).click();
    await expect(longDialog.getByRole('button', { name: 'Zwiń opis' })).toBeVisible();
  });

  test('names the changed volume while it is not saved', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Potop');
    await seedBook(request, { title, volume: [1, 3] });
    await library.open();
    const dialog = await library.openBook(title);
    await dialog.getByTestId('edit').click();

    await dialog.getByTestId('field-volume-number').fill('2');
    await dialog.getByTestId('field-volume-count').fill('4');

    await expect(dialog).toContainText('numer tomu, liczba tomów');
  });
});
