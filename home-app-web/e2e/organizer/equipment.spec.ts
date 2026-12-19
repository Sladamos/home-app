import AxeBuilder from '@axe-core/playwright';
import { ManualSite, manualFile } from './manual-files';
import { photo } from './proof-files';
import { expect, test } from './test';

const STANDARD = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'];

test.beforeEach(async ({ agenda }) => {
  await agenda.open('equipment');
});

test('equipment is added with a photo and edited', async ({ page, agenda }) => {
  await expect(page.getByTestId('no-equipment')).toBeVisible();
  await page.getByTestId('new-equipment').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('equipment-form')).toContainText('Podaj nazwę');
  await page.getByTestId('name').fill('Pralka');
  await page.getByTestId('model').fill('Bosch WGB244');
  await page.getByTestId('serial-number').fill('FD 0506');
  await page.getByTestId('photo-file').setInputFiles(photo('pralka.png'));
  await expect(page.getByTestId('draft-photo')).toBeVisible();
  await page.getByTestId('save').click();

  const card = page.getByTestId('equipment-details');
  await expect(page.getByTestId('toast')).toContainText('Dodano: Pralka');
  await expect(card.getByTestId('details-model')).toHaveText('Bosch WGB244');
  await expect(card.getByTestId('details-serial')).toHaveText('FD 0506');
  await expect(page.getByTestId('open-equipment')).toContainText('1');
  await card.getByTestId('photo').click();
  await expect(page.getByTestId('viewed-proof')).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('viewed-proof')).toHaveCount(0);

  await card.getByTestId('edit').click();
  await page.getByTestId('remove-photo').click();
  await page.getByTestId('description').fill('Wąż w piwnicy');
  await page.getByTestId('save').click();
  await expect(card.getByTestId('details-description')).toHaveText('Wąż w piwnicy');
  await expect(card.getByTestId('photo')).toHaveCount(0);

  await page.keyboard.press('Escape');
  await agenda.noDialog();
  await expect(agenda.equipment('Pralka')).toContainText('Bosch WGB244');
});

test('entries are written, changed, removed and brought back', async ({ page, agenda }) => {
  const card = await agenda.addEquipment('Ekspres');
  await card.getByTestId('entry-save').click();
  await expect(card.getByTestId('entry')).toHaveCount(0);
  await card.getByTestId('entry-text').fill('Odkamieniony');
  await agenda.pickDay('entry-day', agenda.dayAfter(-3));
  await card.getByTestId('entry-save').click();
  await expect(card.getByTestId('entry')).toHaveText(/Odkamieniony/);
  await expect(card.getByTestId('entry-text')).toHaveValue('');
  await card.getByTestId('entry-text').fill('Nowy filtr');
  await card.getByTestId('entry-save').click();
  await expect(card.getByTestId('entry')).toHaveText([/Nowy filtr/, /Odkamieniony/]);

  await card.getByTestId('entry-edit').first().click();
  await expect(card.getByTestId('entry-form')).toHaveCount(1);
  await card.getByTestId('entry-text').fill('Nowy filtr wody');
  await card.getByTestId('entry-save').click();
  await expect(card.getByTestId('entry').first()).toContainText('Nowy filtr wody');

  await card.getByTestId('entry-remove').first().click();
  await expect(card.getByTestId('entry')).toHaveCount(1);
  await page.getByTestId('toast').getByRole('button').click();
  await expect(card.getByTestId('entry')).toHaveCount(2);

  await page.keyboard.press('Escape');
  await page.getByTestId('search').fill('filtr wody');
  await expect(agenda.equipment('Ekspres')).toBeVisible();
  await page.getByTestId('search').fill('rower');
  await expect(page.getByTestId('no-equipment')).toContainText('rower');
});

test('an entry and a form that were not saved are not lost without a question', async ({
  page,
  agenda,
}) => {
  const card = await agenda.addEquipment('Rower');
  const question = page.getByRole('alertdialog');
  await card.getByTestId('entry-text').fill('Nowy łańcuch');
  for (const exit of ['edit', 'add-warranty', 'dialog-close']) {
    await card.getByTestId(exit).click();
    await question.getByRole('button', { name: 'Wróć do edycji' }).click();
    await expect(card.getByTestId('entry-text')).toHaveValue('Nowy łańcuch');
  }
  await card.getByTestId('edit').click();
  await question.getByRole('button', { name: 'Porzuć zmiany' }).click();

  await page.getByTestId('model').fill('Kross');
  await page.keyboard.press('Escape');
  await question.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('model')).toHaveValue('Kross');
  await page.getByTestId('cancel').click();
  await question.getByRole('button', { name: 'Porzuć zmiany' }).click();

  await expect(card).toBeVisible();
  await expect(card.getByTestId('details-model')).toHaveCount(0);
});

test('a warranty added on the card belongs to the equipment on both sides', async ({
  page,
  agenda,
}) => {
  await page.getByTestId('new-equipment').click();
  await page.getByTestId('name').fill('Pralka');
  await page.getByTestId('model').fill('Bosch');
  await page.getByTestId('save').click();
  const card = page.getByTestId('equipment-details');
  await card.getByTestId('add-warranty').click();
  await expect(page.getByTestId('name')).toHaveValue('Pralka Bosch');
  await expect(page.getByTestId('equipment-choice').locator('option:checked')).toHaveText('Pralka');
  await page.getByTestId('save').click();

  await card.getByTestId('warranty').filter({ hasText: 'Pralka Bosch' }).click();
  await page.getByTestId('details-equipment').click();
  await expect(card).toBeVisible();
  await page.keyboard.press('Escape');
  const year = String(Number(agenda.dayAfter(0).slice(0, 4)) + 2);
  await expect(agenda.equipment('Pralka')).toContainText(year);

  await page.getByTestId('open-warranties').click();
  await agenda.openWarranty('Pralka Bosch');
  await page.getByTestId('edit').click();
  await page.getByTestId('equipment-choice').selectOption('');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('warranty-details')).toBeVisible();
  await expect(page.getByTestId('details-equipment')).toHaveCount(0);
});

test('a warranty is pinned and taken off in the form', async ({ page, agenda }) => {
  await page.getByTestId('open-warranties').click();
  await agenda.addWarranty('Karta z pudełka', agenda.dayAfter(100));
  await page.getByTestId('open-equipment').click();
  await page.getByTestId('new-equipment').click();
  await page.getByTestId('name').fill('Lampa');
  await page.getByTestId('pin-warranty').selectOption({ label: 'Karta z pudełka' });
  await expect(page.getByTestId('pinned-warranty')).toContainText('Karta z pudełka');
  await page.getByTestId('save').click();

  const card = page.getByTestId('equipment-details');
  await expect(card.getByTestId('warranty')).toHaveCount(1);
  await card.getByTestId('edit').click();
  await page.getByTestId('unpin-warranty').click();
  await page.getByTestId('save').click();

  await expect(card).toBeVisible();
  await expect(card.getByTestId('warranty')).toHaveCount(0);
});

test('removed equipment goes to the trash and its warranty stays', async ({ page, agenda }) => {
  const card = await agenda.addEquipment('Fotel');
  await card.getByTestId('add-warranty').click();
  await page.getByTestId('save').click();
  await expect(card.getByTestId('warranty')).toHaveCount(1);
  await card.getByTestId('remove').click();
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('Gwarancje zostaną');
  await question.getByRole('button', { name: 'Usuń' }).click();
  await agenda.noDialog();
  await expect(agenda.equipment('Fotel')).toHaveCount(0);

  await page.getByTestId('open-warranties').click();
  await expect(agenda.warranty('Fotel')).toBeVisible();
  await page.getByTestId('open-trash').click();
  await expect(page.getByTestId('trashed-equipment')).toContainText('Sprzęt: Fotel');
  await page.getByTestId('restore').click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();

  await page.getByTestId('open-equipment').click();
  await agenda.openEquipment('Fotel');
  await expect(card.getByTestId('warranty')).toHaveCount(1);
});

test('a manual from a file is read, searched and paged', async ({ page, agenda }) => {
  await page.getByTestId('new-equipment').click();
  await page.getByTestId('name').fill('Pralka');
  const text = { name: 'notatka.txt', mimeType: 'text/plain', buffer: Buffer.from('tekst') };
  await page.getByTestId('manual-file').setInputFiles(text);
  await expect(page.getByTestId('toast')).toContainText('notatka.txt');
  await page.getByTestId('manual-file').setInputFiles(manualFile('instrukcja.pdf'));
  await page.getByTestId('save').click();

  await page.getByTestId('manual').click();
  const shownPage = page.getByTestId('manual-page');
  await expect(shownPage).toHaveText('1 / 3');
  await expect(page.getByTestId('manual-pages')).toContainText('Read it before the first use');
  await page.getByTestId('manual-next').click();
  await expect(shownPage).toHaveText('2 / 3');
  await page.getByTestId('manual-contents').getByRole('button', { name: 'Cleaning' }).click();
  await expect(shownPage).toHaveText('3 / 3');
  await expect(page.getByTestId('manual-next')).toBeDisabled();

  await page.keyboard.press('Control+f');
  await expect(page.getByTestId('manual-search')).toBeFocused();
  await page.keyboard.type('filter');
  const matches = page.getByTestId('manual-matches');
  await expect(matches).toHaveText(/ z 2$/);
  const first = await matches.textContent();
  await page.keyboard.press('Enter');
  await expect(matches).not.toHaveText(first ?? '');
  await page.keyboard.press('Shift+Enter');
  await expect(matches).toHaveText(first ?? '');
  await page.getByTestId('manual-search').fill('rower');
  await expect(matches).toHaveText('0 z 0');

  const zoom = await page.getByTestId('manual-zoom').textContent();
  await page.getByTestId('manual-bigger').click();
  await expect(page.getByTestId('manual-zoom')).not.toHaveText(zoom ?? '');
  await page.getByTestId('manual-smaller').click();

  await page.keyboard.press('Escape');
  await expect(page.getByTestId('manual-reader')).toHaveCount(0);
  await expect(page.getByTestId('equipment-details')).toBeVisible();
  await page.keyboard.press('Escape');
  await agenda.noDialog();
});

test.describe('a manual behind a link', () => {
  const manualSite = new ManualSite();

  test.beforeAll(() => manualSite.start());
  test.afterAll(() => manualSite.stop());

  test('is downloaded when it is opened for the first time', async ({ page }) => {
    await page.getByTestId('new-equipment').click();
    await page.getByTestId('name').fill('Pralka');
    await page.getByTestId('manual-link').fill('to nie link');
    await page.getByTestId('save').click();
    await expect(page.getByTestId('equipment-form')).toContainText('To nie jest adres strony');
    await page.getByTestId('manual-link').fill(manualSite.address('washer.pdf'));
    await page.getByTestId('save').click();

    await expect(page.getByTestId('manual')).toContainText('Pobierze się z 127.0.0.1');
    await page.getByTestId('manual').click();
    await expect(page.getByTestId('manual-page')).toHaveText('1 / 3');
    await page.getByTestId('manual-close').click();

    await expect(page.getByTestId('manual')).toContainText('washer.pdf');
    await expect(page.getByTestId('manual')).not.toContainText('Pobierze się');
  });

  test('that leads to a page is replaced with a file', async ({ page }) => {
    await page.getByTestId('new-equipment').click();
    await page.getByTestId('name').fill('Odkurzacz');
    await page.getByTestId('manual-link').fill(manualSite.address('support'));
    await page.getByTestId('save').click();
    await page.getByTestId('manual').click();

    await expect(page.getByTestId('manual-problem')).toContainText('nie do pliku PDF');
    await expect(page.getByTestId('manual-site')).toHaveAttribute(
      'href',
      manualSite.address('support'),
    );
    await page.getByTestId('manual-chosen-file').setInputFiles(manualFile('dyson.pdf'));

    await expect(page.getByTestId('manual-page')).toHaveText('1 / 3');
    await page.getByTestId('manual-close').click();
    await expect(page.getByTestId('manual')).toContainText('dyson.pdf');
  });
});

test('screens of equipment are accessible in both themes', async ({ page, agenda }) => {
  const problemsOn = async (screen: string) => {
    await page.evaluate(() =>
      Promise.allSettled(document.getAnimations().map((animation) => animation.finished)),
    );
    const { violations } = await new AxeBuilder({ page }).withTags(STANDARD).analyze();
    expect(
      violations.map(({ id, nodes }) => `${id}: ${nodes[0].html}`),
      screen,
    ).toEqual([]);
  };
  await page.getByTestId('new-equipment').click();
  await page.getByTestId('name').fill('Pralka');
  await page.getByTestId('photo-file').setInputFiles(photo('pralka.png'));
  await page.getByTestId('manual-file').setInputFiles(manualFile('instrukcja.pdf'));
  await page.getByTestId('save').click();
  const card = page.getByTestId('equipment-details');
  await card.getByTestId('entry-text').fill('Filtr');
  await card.getByTestId('entry-save').click();
  await expect(card.getByTestId('entry')).toHaveCount(1);
  await card.getByTestId('add-warranty').click();
  await page.getByTestId('save').click();
  await expect(card.getByTestId('warranty')).toHaveCount(1);

  for (const theme of ['dark', 'light']) {
    await page.evaluate((chosen) => {
      document.documentElement.dataset['theme'] = chosen;
    }, theme);
    await problemsOn(`${theme} card`);
    await card.getByTestId('edit').click();
    await expect(page.getByTestId('equipment-form')).toBeVisible();
    await problemsOn(`${theme} form`);
    await page.getByTestId('cancel').click();
    await card.getByTestId('manual').click();
    await expect(page.getByTestId('manual-pages')).toContainText('Read it before');
    await problemsOn(`${theme} reader`);
    await page.getByTestId('manual-close').click();
    await expect(page.getByTestId('manual-reader')).toHaveCount(0);
    await page.keyboard.press('Escape');
    await agenda.noDialog();
    await problemsOn(`${theme} page`);
    await agenda.openEquipment('Pralka');
  }
});
