import { APIRequestContext } from '@playwright/test';
import { expect, test } from './test';

const onPostgres = process.env['E2E_DATABASE'] === 'postgres';
const CORE = '/api/core';

interface StoredPlace {
  readonly id: string;
  readonly name: string;
  readonly version: number;
}

async function placeNamed(
  request: APIRequestContext,
  tripId: string,
  name: string,
): Promise<StoredPlace> {
  const response = await request.get(`/api/trips/trips/${tripId}`);
  const trip: { places: StoredPlace[] } = await response.json();
  const place = trip.places.find((candidate) => candidate.name === name);
  expect(place, `the place ${name}`).toBeDefined();
  return place!;
}

async function visitAsGuest(request: APIRequestContext): Promise<string> {
  const named = await request.put(`${CORE}/guests/host`, { data: { name: 'Adam' } });
  expect(named.ok()).toBe(true);
  const guestId = crypto.randomUUID();
  const added = await request.put(`${CORE}/guests/${guestId}`, {
    data: { name: 'Ola', modules: ['trips'] },
  });
  expect(added.ok()).toBe(true);
  const issued = await request.post(`${CORE}/guests/${guestId}/codes`);
  expect(issued.status()).toBe(201);
  const { code } = await issued.json();
  const joined = await request.put(`${CORE}/host-connection`, { data: { code } });
  expect(joined.ok()).toBe(true);
  return guestId;
}

async function leaveAsGuest(request: APIRequestContext, guestId: string): Promise<void> {
  const left = await request.delete(`${CORE}/host-connection`);
  expect(left.ok()).toBe(true);
  const removed = await request.delete(`${CORE}/guests/${guestId}`);
  expect(removed.ok()).toBe(true);
}

test('without the database the last trips stay readable and nothing can be changed', async ({
  page,
  planner,
}) => {
  const trip = await planner.planTrip('Wrocław');
  await planner.addPlace(trip, { name: 'Hala Stulecia', day: trip.days[0], sortKey: 1 });
  await planner.open(`trip/${trip.id}`);
  await expect(planner.place('Hala Stulecia')).toBeVisible();

  await page.route('**/api/trips/**', (route) =>
    route.fulfill({ status: 503, json: { messageKey: 'trips.offline' } }),
  );
  await page.reload();

  await expect(page.getByTestId('read-only')).toContainText('Brak połączenia z bazą');
  await expect(planner.place('Hala Stulecia')).toBeVisible();
  await expect(page.getByTestId('add-place')).toBeDisabled();
  await page.getByTestId('open-planned').click();
  await expect(page.getByTestId('add-trip')).toBeDisabled();

  await page.unroute('**/api/trips/**');
  await page.reload();
  await expect(page.getByTestId('read-only')).toHaveCount(0);
  await expect(page.getByTestId('add-trip')).toBeEnabled();
});

test('a place changed by somebody else meanwhile is not overwritten and can be saved again', async ({
  page,
  request,
  planner,
}) => {
  const trip = await planner.planTrip('Gdańsk');
  await planner.addPlace(trip, { name: 'Żuraw', day: trip.days[0], sortKey: 1 });
  await planner.open(`trip/${trip.id}`);
  await planner.place('Żuraw').getByTestId('open-place').click();
  await page.getByTestId('place-name-field').fill('Żuraw nad Motławą');

  const stored = await placeNamed(request, trip.id, 'Żuraw');
  const changedMeanwhile = await request.patch(`/api/trips/places/${stored.id}`, {
    data: { version: stored.version, time: '10:00' },
  });
  expect(changedMeanwhile.ok()).toBe(true);
  await planner.dialog().getByTestId('save').click();

  await expect(page.getByTestId('toast')).toContainText('Ktoś w międzyczasie to zmienił');
  await expect(planner.place('Żuraw')).toContainText('10:00');
  await expect(page.getByTestId('place-name-field')).toHaveValue('Żuraw nad Motławą');

  await planner.save();
  await expect(planner.place('Żuraw nad Motławą')).toContainText('10:00');
});

test('a guest plans on the host trips but never empties the trash nor touches backups', async ({
  page,
  request,
  planner,
}) => {
  test.skip(!onPostgres, 'guests visit the cloud database of the host');
  const guestId = await visitAsGuest(request);
  try {
    await planner.open();
    await expect(page.getByTestId('visiting')).toContainText('Adam');
    await expect(page.getByTestId('backup-download')).toHaveCount(0);
    await expect(page.getByTestId('backup-restore')).toHaveCount(0);

    await page.getByTestId('add-trip').click();
    await page.getByTestId('trip-place-field').fill('Zakopane');
    await planner.pickDay('trip-starts', planner.dayFromNow(40));
    await planner.pickDay('trip-ends', planner.dayFromNow(41));
    await planner.save();
    await expect(page.getByTestId('trip-place')).toHaveText('Zakopane');
    await page.getByTestId('edit-trip').click();
    await page.getByTestId('move-to-trash').click();
    await expect(page).toHaveURL(/\/trips\/planned$/);

    await page.getByTestId('open-trash').click();
    await expect(page.getByTestId('trashed-TRIP')).toContainText('Zakopane');
    await expect(page.getByTestId('empty-trash')).toHaveCount(0);
    const emptied = await request.delete('/api/trips/trash');
    expect(emptied.ok()).toBe(false);
  } finally {
    await leaveAsGuest(request, guestId);
  }

  await planner.open('trash');
  await expect(page.getByTestId('trashed-TRIP')).toContainText('Zakopane');
  await expect(page.getByTestId('visiting')).toHaveCount(0);
  await expect(page.getByTestId('empty-trash')).toBeVisible();
});
