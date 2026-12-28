import { expect, test } from './test';

test('weights show the change and keep one a day', async ({ page, journal }) => {
  await journal.open('weight');
  await expect(page.getByTestId('weight-empty')).toBeVisible();

  await journal.addWeight('86,5', 10);
  await journal.addWeight('84,3');

  await expect(page.getByTestId('weight-now')).toContainText('84,3 kg');
  await expect(page.getByTestId('weight-change')).toContainText('−2,2 kg');
  await expect(page.getByTestId('weight-heaviest')).toContainText('86,5 kg');
  await expect(journal.row('weight', '84,3 kg')).toContainText('−2,2 kg');

  await page.getByTestId('add-weight').click();
  await expect(page.getByTestId('weight-kilograms')).toHaveAttribute('placeholder', '84,3');
  await page.getByTestId('weight-kilograms').fill('84');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('weight-form')).toContainText('Tego dnia jest już pomiar wagi');
});

test('a weight outside the limits is refused', async ({ page, journal }) => {
  await journal.open('weight');
  await page.getByTestId('add-weight').click();
  await page.getByTestId('weight-kilograms').fill('19,9');
  await page.getByTestId('save').click();

  await expect(page.getByTestId('weight-form')).toContainText('Podaj wagę od 20 do 400 kg');
});

test('the period hides older weights', async ({ page, journal }) => {
  await journal.open('weight');
  await journal.addWeight('90', 60);
  await journal.addWeight('88');

  await page.getByTestId('range-month').click();
  await expect(journal.row('weight', '90,0 kg')).toHaveCount(0);
  await expect(journal.row('weight', '88,0 kg')).toBeVisible();

  await page.getByTestId('range-quarter').click();
  await expect(journal.row('weight', '90,0 kg')).toBeVisible();
});

test('blood pressure is measured many times a day, with or without the pulse', async ({
  page,
  journal,
}) => {
  await journal.open('blood-pressure');
  await expect(page.getByTestId('pressure-empty')).toBeVisible();

  await journal.addBloodPressure('128', '82', '7:30');
  await page.getByTestId('add-blood-pressure').click();
  await page.getByTestId('pressure-time').fill('21:15');
  await page.getByTestId('pressure-systolic').fill('136');
  await page.getByTestId('pressure-diastolic').fill('88');
  await page.getByTestId('pressure-pulse').fill('64');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('pressure-row')).toHaveCount(2);
  await expect(page.getByTestId('pressure-row').first()).toContainText('136/88');
  await expect(page.getByTestId('pressure-row').first()).toContainText('64');
  await expect(page.getByTestId('pressure-last')).toContainText('puls 64');
  await expect(page.getByTestId('pressure-average')).toContainText('132/85');
  await expect(page.getByTestId('pressure-highest')).toContainText('136/88');
  await expect(page.getByTestId('open-bloodPressure')).toContainText('2');
});

test('the diastolic pressure has to be lower than the systolic', async ({ page, journal }) => {
  await journal.open('blood-pressure');
  await page.getByTestId('add-blood-pressure').click();
  await page.getByTestId('pressure-systolic').fill('120');
  await page.getByTestId('pressure-diastolic').fill('120');
  await page.getByTestId('pressure-pulse').fill('300');
  await page.getByTestId('save').click();

  const form = page.getByTestId('blood-pressure-form');
  await expect(form).toContainText('Rozkurczowe od 30 do 200 i niższe niż skurczowe');
  await expect(form).toContainText('Puls od 25 do 250');
});

test('a restored weight may not take a day already taken', async ({ page, journal }) => {
  await journal.open('weight');
  await journal.addWeight('85');
  await journal.row('weight', '85,0 kg').getByRole('button').click();
  await page.getByTestId('move-to-trash').click();
  await journal.addWeight('84');

  await page.getByTestId('open-trash').click();
  await page.getByTestId('trashed-weight').getByTestId('restore').click();

  await expect(page.getByTestId('toast')).toContainText('Tego dnia jest już pomiar wagi');
  await expect(page.getByTestId('trashed-weight')).toBeVisible();
});
