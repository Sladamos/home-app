import { photo } from '../photo';
import { expect, test } from './test';

test('a flat is added with photos and stays after a reload', async ({ page, flats }) => {
  await flats.open();
  await page.getByTestId('add-flat').click();
  await expect(page.getByTestId('field-name')).toBeFocused();
  await page.keyboard.type('Kwiatowa 12');
  await page.getByTestId('field-link').fill('www.example.com/7');
  await page.getByTestId('field-rent').fill('2 600');
  await page.getByTestId('field-administration').fill('420');
  await page.getByTestId('field-utilities').fill('260');
  await page.getByTestId('field-size').fill('48,5');
  await page.getByTestId('field-floor').fill('0');
  await page.getByTestId('amenity-PETS').click();
  await page.getByTestId('photo-files').setInputFiles([photo('salon.png'), photo('kuchnia.png')]);
  await expect(page.getByTestId('remove-photo')).toHaveCount(2);
  await page.getByTestId('save').click();

  await expect(page.getByTestId('flat-name')).toHaveText('Kwiatowa 12');
  await expect(page.getByTestId('photo')).toHaveCount(2);
  await expect(page.getByTestId('monthly-cost')).toContainText('3280 zł');
  await page.reload();
  await expect(page.getByTestId('flat-main')).toContainText('48,5 m²');
  await expect(page.getByTestId('flat-main')).toContainText('parter');
  await expect(page.getByRole('link', { name: 'Ogłoszenie' })).toHaveAttribute(
    'href',
    'https://www.example.com/7',
  );
});

test('a form with changes asks before every way out', async ({ page, flats }) => {
  await flats.keep('Kwiatowa 12');
  await flats.open();
  await flats.card('Kwiatowa 12').getByTestId('open-flat').click();
  await page.getByTestId('edit-flat').click();
  await page.getByTestId('field-name').fill('Kwiatowa 14');
  const question = page.getByRole('alertdialog');

  for (const leave of ['Escape', 'dialog-close', 'cancel']) {
    if (leave === 'Escape') {
      await page.keyboard.press('Escape');
    } else {
      await page.getByTestId(leave).click();
    }
    await expect(question).toBeVisible();
    await question.getByRole('button', { name: 'Wróć do edycji' }).click();
    await expect(page.getByTestId('field-name')).toHaveValue('Kwiatowa 14');
  }

  await page.keyboard.press('Escape');
  await question.getByRole('button', { name: 'Porzuć' }).click();
  await expect(page.getByTestId('flat-form')).toHaveCount(0);
  await expect(page.getByTestId('flat-name')).toHaveText('Kwiatowa 12');
});

test('a wrong number and a missing name are pointed out', async ({ page, flats }) => {
  await flats.open();
  await page.getByTestId('add-flat').click();
  await page.getByTestId('field-rent').fill('dużo');
  await page.getByTestId('save').click();

  await expect(page.getByRole('alert')).toHaveCount(2);
  await expect(page.getByTestId('field-name')).toBeFocused();
});

test('a removed flat can be brought back at once or from the trash', async ({ page, flats }) => {
  await flats.keep('Kwiatowa 12');
  await flats.open();
  const remove = async () => {
    await flats.card('Kwiatowa 12').getByTestId('open-flat').click();
    await page.getByTestId('edit-flat').click();
    await page.getByTestId('remove-flat').click();
    await expect(page.getByTestId('no-flats')).toBeVisible();
  };

  await remove();
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await remove();
  await page.getByTestId('open-trash').click();
  await expect(page.getByTestId('trashed-flat')).toContainText('zniknie za 30 dni');
  await page.getByTestId('restore').click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.getByTestId('open-flats').click();
  await expect(flats.card('Kwiatowa 12')).toBeVisible();
});

test('flats are filtered by status and put in order', async ({ page, flats }) => {
  await flats.keep('Droga', { status: 'SEEN', costs: { rent: 5000 } });
  await flats.keep('Tania', { status: 'NEW', costs: { rent: 1500 }, facts: { size: 20 } });
  await flats.open();

  await page.getByTestId('order').selectOption('cost');
  await expect(page.getByTestId('open-flat')).toHaveText(['Tania', 'Droga']);
  await page.getByTestId('order').selectOption('size');
  await expect(page.getByTestId('open-flat')).toHaveText(['Droga', 'Tania']);
  await page.getByTestId('filter-SEEN').click();
  await expect(page.getByTestId('open-flat')).toHaveText(['Droga']);
  await page.getByTestId('filter-all').click();
  await expect(page.getByTestId('open-flat')).toHaveCount(2);
});

test('notes and stars are kept by themselves', async ({ page, flats }) => {
  const id = await flats.keep('Kwiatowa 12');
  await flats.open(`flats/${id}`);
  await page.getByTestId('notes').fill('Klucz u portiera');
  await page.getByTestId('star-4').click();
  await page.getByTestId('back-to-flats').click();
  await flats.card('Kwiatowa 12').getByTestId('open-flat').click();
  await page.reload();

  await expect(page.getByTestId('notes')).toHaveValue('Klucz u portiera');
  await expect(page.getByTestId('star-4')).toHaveAttribute('aria-pressed', 'true');
});

test('a requirement that must be met changes the ranking', async ({ page, flats }) => {
  await flats.keep('Bez chomika', { amenities: ['BALCONY', 'LIFT', 'WASHER', 'STORAGE'] });
  await flats.keep('Z chomikiem', { amenities: ['PETS'] });
  await flats.open('requirements');
  const ranking = page.getByTestId('ranking').getByRole('link');
  await expect(ranking.first()).toContainText('Bez chomika');

  await page.getByTestId('need-PETS').getByTestId('required').click();

  await expect(ranking.first()).toContainText('Z chomikiem');
  await expect(ranking.last()).toContainText('Odpada: Zgoda na chomika');
  await page.reload();
  await expect(ranking.first()).toContainText('Z chomikiem');
});

test('a visit is checked point by point', async ({ page, flats }) => {
  const id = await flats.keep('Kwiatowa 12', { status: 'VISIT', visitAt: '2099-05-04T17:30:00' });
  await flats.open(`visits/${id}`);
  await page.getByTestId('check-DAMP').getByTestId('BAD').click();
  await page.getByTestId('check-WATER').getByTestId('GOOD').click();
  await page.getByTestId('check-NOISE').getByTestId('GOOD').click();
  await page.getByTestId('check-NOISE').getByTestId('GOOD').click();
  await expect(page.getByTestId('checked-count')).toHaveText('Sprawdzone 2 z 18');

  await page.getByTestId('open-flats').click();
  await expect(flats.card('Kwiatowa 12')).toContainText('Problemy: 1');
  await page.getByTestId('open-compare').click();
  await expect(page.getByTestId('comparison')).toContainText('Wilgoć i grzyb');
  await page.getByTestId('compare-pick').click();
  await expect(page.getByTestId('comparison')).toHaveCount(0);
});

test('buying is counted while sliding and kept', async ({ page, flats }) => {
  await flats.open('purchase');
  const cash = page.getByTestId('cash');
  await expect(cash).toHaveText('156 000 zł');
  await page.getByTestId('purchase-price').fill('1000000');
  await expect(cash).toHaveText('180 000 zł');
  await page.getByTestId('step-NOTARY').click();
  await page.reload();

  await expect(cash).toHaveText('180 000 zł');
  await expect(page.getByTestId('step-NOTARY')).toHaveAttribute('aria-checked', 'true');
});

test('a backup brings back what was removed', async ({ page, flats }, testInfo) => {
  await flats.keep('Kwiatowa 12');
  await flats.open();
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  await flats.keep('Późniejsza');
  await page.reload();
  await expect(flats.card('Późniejsza')).toBeVisible();

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('1 mieszkanie');
  await expect(question).toContainText('2 mieszkania');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();

  await expect(page.getByTestId('toast')).toContainText('Wczytano kopię');
  await expect(page.getByTestId('open-flat')).toHaveText(['Kwiatowa 12']);
});

test('a wrong code from the other person changes nothing', async ({ page, flats }) => {
  await flats.keep('Kwiatowa 12');
  await flats.open('settings');
  await page.getByTestId('sharing-name').fill('Adam');
  await page.getByTestId('sharing-connect').click();
  await expect(page.getByRole('alert')).toHaveText('Wklej kod.');
  await page.getByTestId('sharing-code').fill('cokolwiek');
  await page.getByTestId('sharing-connect').click();

  await expect(page.getByTestId('toast')).toContainText('Nieprawidłowy kod');
  await page.getByTestId('open-flats').click();
  await expect(flats.card('Kwiatowa 12')).toBeVisible();
});
