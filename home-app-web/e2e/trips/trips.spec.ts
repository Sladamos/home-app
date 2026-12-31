import { expect, test } from './test';

test('a planned trip and an idea land in their own groups', async ({ page, planner }) => {
  await planner.open();
  await expect(page).toHaveURL(/\/trips\/planned$/);
  await expect(page.getByTestId('trips-empty')).toBeVisible();

  await page.getByTestId('add-trip').click();
  await page.getByTestId('trip-place-field').fill('Kraków');
  await planner.pickDay('trip-starts', planner.dayFromNow(20));
  await planner.pickDay('trip-ends', planner.dayFromNow(22));
  await planner.save();

  await expect(page).toHaveURL(/\/trips\/trip\//);
  await expect(page.getByTestId('trip-place')).toHaveText('Kraków');
  await expect(page.getByTestId('trip-when')).toContainText('3 dni');
  await expect(page.getByTestId('open-planned')).toHaveAttribute('aria-pressed', 'true');

  await page.getByTestId('open-ideas').click();
  await page.getByTestId('add-trip').click();
  await expect(page.getByTestId('trip-someday')).toHaveAttribute('aria-pressed', 'true');
  await page.getByTestId('trip-place-field').fill('Lizbona');
  await planner.save();
  await expect(page.getByTestId('trip-when')).toHaveText('Kiedyś');

  await page.getByTestId('open-ideas').click();
  await expect(page.getByTestId('trip-card')).toHaveText([/Lizbona/]);
  await page.getByTestId('open-planned').click();
  await expect(page.getByTestId('trip-card')).toHaveText([/Kraków/]);
  await expect(page.getByTestId('open-planned')).toContainText('1');
});

test('a trip without a place is not saved and nothing typed is lost by accident', async ({
  page,
  planner,
}) => {
  await planner.open();
  await page.getByTestId('add-trip').click();
  await page.getByTestId('save').click();
  await expect(planner.dialog()).toContainText('Wpisz, dokąd jedziecie');
  await expect(planner.dialog()).toContainText('Wybierz pierwszy dzień');

  await page.getByTestId('trip-place-field').fill('Gdańsk');
  await page.keyboard.press('Escape');
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('Porzucić zmiany?');
  await question.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('trip-place-field')).toHaveValue('Gdańsk');
});

test('a trip in the trash comes back with everything in it', async ({ page, planner }) => {
  const trip = await planner.planTrip('Wrocław');
  await planner.addPlace(trip, { name: 'Rynek', day: trip.days[0], sortKey: 1 });
  await planner.open(`trip/${trip.id}`);

  await page.getByTestId('edit-trip').click();
  await page.getByTestId('move-to-trash').click();
  await expect(page).toHaveURL(/\/trips\/planned$/);
  await expect(page.getByTestId('trips-empty')).toBeVisible();

  await page.getByTestId('open-trash').click();
  await expect(page.getByTestId('trashed-TRIP')).toContainText('Wycieczka: Wrocław');
  await page.getByTestId('restore').click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();

  await page.getByTestId('open-planned').click();
  await page.getByTestId('trip-card').click();
  await expect(planner.place('Rynek')).toBeVisible();
});

test('the owner empties the trash after asking', async ({ page, planner }) => {
  const trip = await planner.planTrip('Poznań');
  await planner.open(`trip/${trip.id}`);
  await page.getByTestId('edit-trip').click();
  await page.getByTestId('move-to-trash').click();

  await page.getByTestId('open-trash').click();
  await page.getByTestId('empty-trash').click();
  await page.getByRole('alertdialog').getByRole('button', { name: 'Opróżnij' }).click();

  await expect(page.getByTestId('trash-empty')).toBeVisible();
});
