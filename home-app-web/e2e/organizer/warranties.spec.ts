import { pdf, photo } from './proof-files';
import { expect, test } from './test';

const API = '**/api/organizer/warranties';

test.beforeEach(async ({ agenda }) => {
  await agenda.open('warranties');
});

test('a warranty with a photo and a PDF is added, opened and edited', async ({ page, agenda }) => {
  const today = agenda.dayAfter(0);
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Pralka Bosch');
  await page.getByTestId('shop').fill('Media Expert');
  await page.getByTestId('proof-files').setInputFiles([photo('paragon.png'), pdf('faktura.pdf')]);
  await expect(page.getByTestId('draft-proof')).toHaveCount(2);
  await page.getByTestId('period-5').click();
  await page.getByTestId('save').click();

  await expect(page.getByTestId('toast')).toContainText('Dodano: Pralka Bosch');
  await expect(agenda.warranty('Pralka Bosch')).toContainText('jeszcze 5 lat');
  await expect(page.getByTestId('open-warranties')).toContainText('1');

  const details = await agenda.openWarranty('Pralka Bosch');
  const year = Number(today.slice(0, 4)) + 5;
  await expect(details.getByTestId('details-until')).toContainText(String(year));
  await expect(details.getByTestId('details-shop')).toHaveText('Media Expert');
  await expect(details.getByTestId('details-reminder')).toContainText('1 miesiąc wcześniej');
  const invoice = details.getByRole('link', { name: 'faktura.pdf' });
  const sent = await page.request.get((await invoice.getAttribute('href')) ?? '');
  expect(sent.headers()['content-type']).toBe('application/pdf');

  await page.getByTestId('edit').click();
  await page.getByTestId('remove-proof').last().click();
  await page.getByTestId('description').fill('S/N 5012887');
  await page.getByTestId('save').click();

  await expect(details.getByTestId('details-description')).toHaveText('S/N 5012887');
  await expect(details.getByTestId('proof')).toHaveCount(1);
});

test('a big photo is made smaller and stays readable for the browser', async ({ page, agenda }) => {
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Telefon');
  await page.getByTestId('proof-files').setInputFiles(photo('wielkie.png', 4000, 3000));
  await expect(page.getByTestId('draft-proof')).toHaveCount(1);
  await page.getByTestId('save').click();

  await agenda.openWarranty('Telefon');
  await page.getByTestId('proof').click();

  const shown = page.getByTestId('viewed-proof');
  await expect
    .poll(() => shown.evaluate((image: HTMLImageElement) => image.naturalWidth))
    .toBe(2000);
});

test('photos are viewed one after another and Escape closes only them', async ({
  page,
  agenda,
}) => {
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Słuchawki');
  await page
    .getByTestId('proof-files')
    .setInputFiles([photo('paragon.png'), pdf('faktura.pdf'), photo('karta.png')]);
  await expect(page.getByTestId('draft-proof')).toHaveCount(3);
  await page.getByTestId('save').click();
  const details = await agenda.openWarranty('Słuchawki');
  await details.getByTestId('proof').first().click();

  const viewer = page.getByTestId('proof-viewer');
  await expect(viewer).toHaveAccessibleName('paragon.jpg');
  await page.getByTestId('proof-next').click();
  await expect(viewer).toHaveAccessibleName('karta.jpg');
  await page.keyboard.press('ArrowRight');
  await expect(viewer).toHaveAccessibleName('paragon.jpg');
  await page.getByTestId('viewed-proof').click();
  await page.keyboard.press('Escape');

  await expect(viewer).toHaveCount(0);
  await expect(details).toBeVisible();
  await page.keyboard.press('Escape');
  await agenda.noDialog();
});

test('a file that is neither a photo nor a PDF is refused', async ({ page }) => {
  await page.getByTestId('new-warranty').click();
  const text = { name: 'notatka.txt', mimeType: 'text/plain', buffer: Buffer.from('tekst') };
  await page.getByTestId('proof-files').setInputFiles([text, photo('paragon.png')]);

  await expect(page.getByTestId('toast')).toContainText('notatka.txt');
  await expect(page.getByTestId('draft-proof')).toHaveCount(1);
});

test('a forgotten day of purchase needs the end of the warranty', async ({ page, agenda }) => {
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('warranty-form')).toContainText('Podaj, co ma gwarancję');
  await page.getByTestId('name').fill('Lampa');
  await page.getByTestId('bought-on').click();
  await page.getByRole('button', { name: 'Nie pamiętam' }).last().click();

  await expect(page.getByTestId('period-2')).toBeDisabled();
  await agenda.pickDay('valid-until', agenda.dayAfter(1));
  await page.getByTestId('reminder-NONE').click();
  await page.getByTestId('save').click();

  await expect(agenda.warranty('Lampa')).toContainText('kończy się jutro');
  const details = await agenda.openWarranty('Lampa');
  await expect(details.getByTestId('details-bought')).toHaveCount(0);
  await expect(details.getByTestId('details-reminder')).toHaveText('bez przypomnienia');
});

test('changes are not lost without a question', async ({ page, agenda }) => {
  await page.getByTestId('new-warranty').click();
  await expect(page.getByTestId('warranty-form')).toBeVisible();
  await page.keyboard.press('Escape');
  await agenda.noDialog();

  await page.getByTestId('new-warranty').click();
  await page.getByTestId('proof-files').setInputFiles(photo('paragon.png'));
  await expect(page.getByTestId('draft-proof')).toHaveCount(1);
  await page.keyboard.press('Escape');
  const question = page.getByRole('alertdialog');
  await question.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('draft-proof')).toHaveCount(1);
  await page.getByTestId('dialog-close').click();
  await question.getByRole('button', { name: 'Porzuć zmiany' }).click();

  await agenda.noDialog();
  await expect(page.getByTestId('no-warranties')).toBeVisible();
});

test('a photo that was not stored is sent again with the next save', async ({ page, agenda }) => {
  await page.route('**/proofs/*', (route) => route.abort(), { times: 1 });
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Ekspres');
  await page.getByTestId('proof-files').setInputFiles(photo('paragon.png'));
  await expect(page.getByTestId('draft-proof')).toHaveCount(1);
  await page.getByTestId('save').click();
  await expect(page.getByTestId('toast')).toContainText('Brak połączenia');
  await expect(page.getByTestId('warranty-form')).toBeVisible();

  await page.getByTestId('save').click();

  await agenda.noDialog();
  await expect(agenda.warranty('Ekspres')).toHaveCount(1);
  const details = await agenda.openWarranty('Ekspres');
  await expect(details.getByTestId('proof')).toHaveCount(1);
});

test('warranties that ended are folded and found by the search', async ({ page, agenda }) => {
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Żelazko');
  await agenda.pickDay('bought-on', agenda.monthsAfter(agenda.dayAfter(0), -18));
  await page.getByTestId('period-1').click();
  await page.getByTestId('save').click();
  await agenda.addWarranty('Pralka', agenda.dayAfter(100));

  await expect(agenda.warranty('Pralka')).toBeVisible();
  await expect(agenda.warranty('Żelazko')).toHaveCount(0);
  await page.getByTestId('fold-over').click();
  await expect(agenda.warranty('Żelazko')).toContainText('skończyła się 6 miesięcy temu');
  await page.getByTestId('fold-over').click();
  await expect(agenda.warranty('Żelazko')).toHaveCount(0);

  await page.getByTestId('search').fill('zelaz');
  await expect(agenda.warranty('Żelazko')).toBeVisible();
  await expect(agenda.warranty('Pralka')).toHaveCount(0);
  await page.getByTestId('search').fill('rower');
  await expect(page.getByTestId('no-warranties')).toContainText('rower');
});

test('the calendar shows the reminder day and opens the warranty', async ({ page, agenda }) => {
  const end = agenda.monthsAfter(agenda.dayAfter(40), 1);
  await agenda.addWarranty('Telefon', end);
  await page.getByTestId('open-tasks').click();

  const day = await agenda.showDay(agenda.monthsAfter(end, -1));
  await day.getByTestId('warranty-chip').click();

  await expect(page.getByTestId('warranty-details')).toContainText('Telefon');
});

test('the address from the Windows notification opens the warranty once', async ({
  page,
  agenda,
}) => {
  const listed = page.waitForResponse(API);
  await agenda.addWarranty('Buty', agenda.dayAfter(20));
  await listed;
  const response = await page.request.get('/api/organizer/warranties');
  const [{ id }] = await response.json();

  await agenda.open(`warranties?open=${id}`);
  await expect(page.getByTestId('warranty-details')).toContainText('Buty');
  await page.keyboard.press('Escape');
  await agenda.noDialog();
  await page.reload();

  await expect(agenda.warranty('Buty')).toBeVisible();
  await agenda.noDialog();
});

test('a removed warranty comes back from the toast and from the trash', async ({
  page,
  agenda,
}) => {
  await agenda.addWarranty('Fotel', agenda.dayAfter(200));
  const question = page.getByRole('alertdialog');
  await agenda.openWarranty('Fotel');
  await page.getByTestId('remove').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await expect(agenda.warranty('Fotel')).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button').first().click();
  await expect(agenda.warranty('Fotel')).toBeVisible();

  await agenda.openWarranty('Fotel');
  await page.getByTestId('remove').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await agenda.noDialog();
  await page.getByTestId('open-trash').click();
  await expect(page.getByTestId('trashed-warranty')).toContainText('Gwarancja: Fotel');
  await page.getByTestId('restore').click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.getByTestId('open-warranties').click();
  await expect(agenda.warranty('Fotel')).toBeVisible();
});

test('emptying the trash forgets tasks and warranties', async ({ page, agenda }) => {
  await agenda.addWarranty('Fotel', agenda.dayAfter(200));
  const question = page.getByRole('alertdialog');
  await agenda.openWarranty('Fotel');
  await page.getByTestId('remove').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await agenda.noDialog();
  await page.getByTestId('open-tasks').click();
  await agenda.add('kran');
  await agenda.undated('Kran').click();
  await page.getByTestId('remove').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await agenda.noDialog();
  await page.getByTestId('open-trash').click();
  await expect(page.getByTestId('trashed-task')).toBeVisible();
  await expect(page.getByTestId('trashed-warranty')).toBeVisible();

  await page.getByTestId('empty-trash').click();
  await question.getByRole('button', { name: 'Opróżnij' }).click();

  await expect(page.getByTestId('trash-empty')).toBeVisible();
});
