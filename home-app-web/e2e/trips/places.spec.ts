import { expect, test } from './test';

test('places are grouped by day, timed ones show their time, and marks are mine', async ({
  page,
  planner,
}) => {
  const trip = await planner.planTrip('Kraków');
  await planner.open(`trip/${trip.id}`);
  await expect(page.getByTestId('places-empty')).toBeVisible();

  await page.getByTestId('add-place').click();
  await page.getByTestId('place-name-field').fill('Wawel');
  await page.getByTestId('place-day').first().click();
  await page.getByTestId('place-time-field').fill('9.30');
  await page.getByTestId('place-wanted').click();
  await planner.save();

  await page.getByTestId('add-place').click();
  await page.getByTestId('place-name-field').fill('Kazimierz');
  await planner.save();

  const firstDay = page.getByTestId(`day-${trip.days[0]}`);
  await expect(firstDay.getByTestId('place-name')).toHaveText(['Wawel']);
  await expect(firstDay.getByTestId('place-time')).toHaveText(['09:30']);
  await expect(page.getByTestId('day-none').getByTestId('place-name')).toHaveText(['Kazimierz']);
  await expect(planner.place('Wawel').getByTestId('toggle-wanted')).toHaveAttribute(
    'aria-pressed',
    'true',
  );

  await planner.place('Kazimierz').getByTestId('toggle-visited').click();
  await expect(planner.place('Kazimierz').getByTestId('toggle-visited')).toHaveAttribute(
    'aria-pressed',
    'true',
  );

  await page.getByTestId('only-wanted').click();
  await expect(page.getByTestId('place-name')).toHaveText(['Wawel']);
  await page.getByTestId('only-wanted').click();
  await page.getByTestId('only-not-visited').click();
  await expect(page.getByTestId('place-name')).toHaveText(['Wawel']);
  await page.getByTestId('only-wanted').click();
  await planner.place('Wawel').getByTestId('toggle-wanted').click();
  await expect(page.getByTestId('places-filtered')).toBeVisible();
});

test('a place dragged to another day goes before or after the place it is dropped on', async ({
  page,
  planner,
}) => {
  const trip = await planner.planTrip('Gdańsk');
  await planner.addPlace(trip, { name: 'Westerplatte', day: trip.days[0], sortKey: 1 });
  await planner.addPlace(trip, { name: 'Molo', day: trip.days[0], sortKey: 2 });
  await planner.addPlace(trip, { name: 'Oliwa', day: trip.days[1], sortKey: 1 });
  await planner.open(`trip/${trip.id}`);
  const oliwa = planner.place('Oliwa');
  const box = await oliwa.boundingBox();
  const height = box?.height ?? 0;

  await planner.place('Westerplatte').dragTo(oliwa, { targetPosition: { x: 80, y: height - 4 } });
  const secondDay = page.getByTestId(`day-${trip.days[1]}`);
  await expect(secondDay.getByTestId('place-name')).toHaveText(['Oliwa', 'Westerplatte']);

  await planner.place('Molo').dragTo(oliwa, { targetPosition: { x: 80, y: 4 } });
  await expect(secondDay.getByTestId('place-name')).toHaveText(['Molo', 'Oliwa', 'Westerplatte']);
  await expect(page.getByTestId(`day-${trip.days[0]}`)).toBeHidden();
});

test('a place moved to another day in its form keeps the rest of the changes', async ({
  page,
  planner,
}) => {
  const trip = await planner.planTrip('Toruń');
  await planner.addPlace(trip, { name: 'Pierniki', day: trip.days[0], sortKey: 1 });
  await planner.open(`trip/${trip.id}`);

  await planner.place('Pierniki').getByTestId('open-place').click();
  await page.getByTestId('place-name-field').fill('Muzeum Piernika');
  await page.getByTestId('place-day').nth(2).click();
  await planner.save();

  await expect(page.getByTestId(`day-${trip.days[2]}`).getByTestId('place-name')).toHaveText([
    'Muzeum Piernika',
  ]);
});
