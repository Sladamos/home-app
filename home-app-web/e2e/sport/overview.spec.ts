import { APIRequestContext, expect as expectResponse } from '@playwright/test';
import { SportJournal } from './journal';
import { expect, test } from './test';

const API = '/api/sport';

async function put(request: APIRequestContext, address: string, body: object): Promise<string> {
  const id = crypto.randomUUID();
  const response = await request.put(`${API}/${address}/${id}`, { data: body });
  expectResponse(response.ok(), `${address}: ${await response.text()}`).toBe(true);
  return id;
}

async function addHike(request: APIRequestContext, journal: SportJournal): Promise<void> {
  const points = [
    { latitude: 49.27, longitude: 19.98, elevation: 1000 },
    { latitude: 49.23, longitude: 19.98, elevation: 1900 },
  ];
  const trackId = await put(request, 'tracks', { points });
  await put(request, 'trips', {
    kind: 'HIKE',
    name: 'Kasprowy Wierch',
    day: journal.dayAgo(0),
    durationSeconds: 14400,
    note: '',
    trackId,
  });
}

test('an empty Sport opens on the overview with nothing to show', async ({ page, journal }) => {
  await journal.open();

  await expect(page).toHaveURL(/\/sport\/overview$/);
  await expect(page.getByTestId('overview-empty')).toBeVisible();
  await expect(page.getByTestId('overview-swim')).toBeHidden();
});

test('the overview sums the month and lists the latest activities', async ({
  page,
  journal,
  request,
}) => {
  await journal.open('swimming');
  await journal.addSwim('1500', '30:00');
  const bench = await put(request, 'exercises', { name: 'Wyciskanie', kind: 'WEIGHTED' });
  await put(request, 'workouts', {
    day: journal.dayAgo(1),
    name: 'Push',
    durationSeconds: 3600,
    note: '',
    exercises: [{ exerciseId: bench, sets: [{ count: 5, weightGrams: 60000 }] }],
  });
  await addHike(request, journal);

  await journal.open('overview');

  await expect(page.getByTestId('overview-swim')).toContainText('1,5 km');
  await expect(page.getByTestId('overview-swim')).toContainText('1 wyjście na basen');
  await expect(page.getByTestId('overview-hike')).toContainText('w górę · 1 wyjście');
  await expect(page.getByTestId('overview-ride')).toBeHidden();
  await expect(page.getByTestId('overview-chess')).toBeHidden();
  const activities = page.getByTestId('overview-activity');
  await expect(activities).toHaveCount(3);
  await expect(activities.nth(0)).toContainText('1500 m · kraul');
  await expect(activities.nth(1)).toContainText('Kasprowy Wierch');
  await expect(activities.nth(2)).toContainText('Push');
  await expect(activities.nth(2)).toContainText('1 ćwiczenie · 300 kg objętości');

  await activities.nth(0).click();
  await expect(page.getByTestId('swim-distance')).toHaveValue('1500');
  await page.getByTestId('dialog-close').click();
  await journal.noDialog();
});

test('the overview shows the chess rating once an account is connected', async ({
  page,
  journal,
  request,
}) => {
  await request.put(`${API}/chess-account`, { data: { login: 'Ola_K' } });

  await journal.open('overview');

  await expect(page.getByTestId('overview-chess')).toContainText('1210');
  await expect(page.getByTestId('overview-chess')).toContainText('najwyżej 1260');
});
