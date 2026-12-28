import { expect, test } from './test';

test.beforeEach(async ({ journal }) => {
  await journal.open('swimming');
});

test('a swim shows its pace and fills the tiles', async ({ page, journal }) => {
  await expect(page.getByTestId('swim-empty')).toBeVisible();

  await page.getByTestId('add-swim').click();
  await page.getByTestId('swim-place').fill('Basen OSiR');
  await page.getByTestId('swim-distance').fill('1500');
  await page.getByTestId('swim-time').fill('32:30');
  await expect(page.getByTestId('swim-live')).toContainText('2:10 / 100 m');
  await expect(page.getByTestId('swim-live')).toContainText('60');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('toast')).toContainText('Dodano pływanie');
  const row = journal.row('swim', 'Basen OSiR');
  await expect(row).toContainText('1500 m');
  await expect(row).toContainText('32:30');
  await expect(row).toContainText('Kraul');
  await expect(page.getByTestId('swim-fastest')).toContainText('2:10 / 100 m');
  await expect(page.getByTestId('swim-year')).toContainText('1,5 km');
  await expect(page.getByTestId('open-swimming')).toContainText('1');
});

test('the next swim starts at the same place', async ({ page, journal }) => {
  await page.getByTestId('add-swim').click();
  await page.getByTestId('swim-place').fill('Jezioro');
  await page.getByTestId('swim-pool-open').click();
  await page.getByTestId('swim-distance').fill('800');
  await page.getByTestId('swim-time').fill('20');
  await page.getByTestId('save').click();
  await journal.noDialog();
  await expect(journal.row('swim', 'Jezioro')).toContainText('Wody otwarte');

  await page.getByTestId('add-swim').click();

  await expect(page.getByTestId('swim-place')).toHaveValue('Jezioro');
  await expect(page.getByTestId('swim-pool-open')).toHaveAttribute('aria-pressed', 'true');
});

test('a swim needs a distance and a time', async ({ page }) => {
  await page.getByTestId('add-swim').click();
  await page.getByTestId('swim-distance').fill('30001');
  await page.getByTestId('swim-time').fill('32:75');
  await page.getByTestId('save').click();

  const form = page.getByTestId('swim-form');
  await expect(form).toContainText('Podaj dystans w metrach, od 1 do 30 000');
  await expect(form).toContainText('Podaj czas, np. 32:30');
});

test('a changed swim keeps the new values', async ({ page, journal }) => {
  await journal.addSwim('1000', '25:00');

  await journal.row('swim', '1000 m').getByRole('button').click();
  await expect(page.getByTestId('swim-distance')).toHaveValue('1000');
  await page.getByTestId('swim-distance').fill('1200');
  await page.getByTestId('swim-style-BREASTSTROKE').click();
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('toast')).toContainText('Zapisano');
  await expect(journal.row('swim', '1200 m')).toContainText('Żabka');
  await expect(journal.row('swim', '1000 m')).toHaveCount(0);
});

test('leaving a changed swim asks first, by every way out', async ({ page, journal }) => {
  await page.getByTestId('add-swim').click();
  await page.getByTestId('swim-distance').fill('500');
  const question = page.getByRole('alertdialog');

  await page.keyboard.press('Escape');
  await expect(question).toContainText('Porzucić zmiany?');
  await question.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('swim-distance')).toHaveValue('500');

  await page.getByTestId('dialog-close').click();
  await question.getByRole('button', { name: 'Wróć do edycji' }).click();
  await page.getByTestId('cancel').click();
  await question.getByRole('button', { name: 'Porzuć zmiany' }).click();

  await journal.noDialog();
  await expect(page.getByTestId('swim-empty')).toBeVisible();
});

test('a swim in the trash comes back with undo and from the trash', async ({ page, journal }) => {
  await journal.addSwim('750', '18:00');

  await journal.row('swim', '750 m').getByRole('button').click();
  await page.getByTestId('move-to-trash').click();
  await journal.noDialog();
  await expect(page.getByTestId('swim-empty')).toBeVisible();
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(journal.row('swim', '750 m')).toBeVisible();

  await journal.row('swim', '750 m').getByRole('button').click();
  await page.getByTestId('move-to-trash').click();
  await page.getByTestId('open-trash').click();
  const trashed = page.getByTestId('trashed-swim');
  await expect(trashed).toContainText('Pływanie: 750 m');
  await expect(trashed).toContainText('zniknie za 30 dni');
  await trashed.getByTestId('restore').click();

  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.getByTestId('open-swimming').click();
  await expect(journal.row('swim', '750 m')).toBeVisible();
});
