import { expect, test } from './test';

const GPX = `<?xml version="1.0"?>
<gpx version="1.1" xmlns="http://www.topografix.com/GPX/1/1">
  <trk><name>Rysy od Morskiego Oka</name><trkseg>
    <trkpt lat="49.2010" lon="20.0710"><ele>1395</ele><time>2026-08-14T05:00:00Z</time></trkpt>
    <trkpt lat="49.1890" lon="20.0790"><ele>1990</ele><time>2026-08-14T07:30:00Z</time></trkpt>
    <trkpt lat="49.1795" lon="20.0881"><ele>2499</ele><time>2026-08-14T09:15:00Z</time></trkpt>
  </trkseg></trk>
</gpx>`;

test.beforeEach(async ({ journal }) => {
  await journal.open('mountains');
});

test('a hike drawn along the trails fills the table and the tiles', async ({ page, journal }) => {
  await expect(page.getByTestId('trip-empty')).toBeVisible();

  await page.getByTestId('add-trip').click();
  await journal.drawTrail([
    [220, 220],
    [380, 300],
  ]);
  await expect(page.getByTestId('trail-live')).toContainText('150 m');
  await page.getByTestId('trail-name').fill('Giewont');
  await page.getByTestId('trail-time').fill('3:15');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('toast')).toContainText('Dodano wyjście');
  await expect(journal.row('trip', 'Giewont')).toContainText('3:15');
  await expect(page.getByTestId('trail-chosen')).toContainText('Giewont');
  await expect(page.getByTestId('trail-year')).toContainText('1 wyjście');
  await expect(page.getByTestId('open-mountains')).toContainText('1');
  await expect(page.getByTestId('open-bike')).toContainText('0');
});

test('a hike needs a name, a readable time and a line', async ({ page }) => {
  await page.getByTestId('add-trip').click();
  await page.getByTestId('trail-time').fill('3h');
  await page.getByTestId('save').click();

  const form = page.getByTestId('trail-form');
  await expect(form).toContainText('Podaj nazwę');
  await expect(form).toContainText('Wpisz czas jako g:mm, np. 3:15');
  await expect(form).toContainText('Narysuj trasę na mapie albo wczytaj GPX');
});

test('when the trails cannot be followed the points are joined straight', async ({
  page,
  journal,
}) => {
  await page.route('**/api/sport/routing', (route) =>
    route.fulfill({ status: 503, json: { messageKey: 'sport.routing.unavailable' } }),
  );
  await page.getByTestId('add-trip').click();

  await journal.drawTrail([
    [220, 220],
    [380, 300],
  ]);

  await expect(page.getByTestId('toast')).toContainText('łączę prostą linią');
  await expect(page.getByTestId('trail-live-distance')).not.toHaveText('0,0 km');
});

test('the next points can be clicked while the trail is still being routed', async ({ page }) => {
  let release: () => void = () => undefined;
  const held = new Promise<void>((done) => (release = done));
  await page.route('**/api/sport/routing', async (route) => {
    await held;
    await route.continue();
  });
  await page.getByTestId('add-trip').click();
  const map = page.getByTestId('trail-editor-map');
  await expect(map.locator('.leaflet-tile-loaded').first()).toBeVisible();

  for (const [x, y] of [
    [220, 220],
    [380, 300],
    [300, 380],
  ]) {
    await map.click({ position: { x, y } });
  }

  await expect(page.getByTestId('trail-routing')).toBeVisible();
  await expect(page.getByTestId('trail-live-distance')).not.toHaveText('0,0 km');
  await expect(page.getByTestId('save')).toBeDisabled();
  release();
  await expect(page.getByTestId('trail-routing')).toBeHidden();
  await page.getByTestId('trail-name').fill('Giewont');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('toast')).toContainText('Dodano wyjście');
});

test('undo takes back the whole last part and leaving asks first', async ({ page, journal }) => {
  await page.getByTestId('add-trip').click();
  await journal.drawTrail([
    [220, 220],
    [380, 300],
  ]);

  await page.getByTestId('trail-undo').click();

  await expect(page.getByTestId('trail-live-distance')).toHaveText('0,0 km');
  await page.getByTestId('cancel').click();
  await expect(page.getByTestId('confirm')).toBeVisible();
});

test('a GPX file brings its name, day and time and goes out again', async ({ page, journal }) => {
  await page.getByTestId('add-trip').click();

  await page.getByTestId('trail-gpx-file').setInputFiles({
    name: 'rysy.gpx',
    mimeType: 'application/gpx+xml',
    buffer: Buffer.from(GPX),
  });

  await expect(page.getByTestId('trail-name')).toHaveValue('Rysy od Morskiego Oka');
  await expect(page.getByTestId('trail-time')).toHaveValue('4:15');
  await expect(page.getByTestId('trail-live')).toContainText('2499 m n.p.m.');
  const download = page.waitForEvent('download');
  await page.getByTestId('trail-export').click();
  expect((await download).suggestedFilename()).toBe('Rysy od Morskiego Oka.gpx');
  await page.getByTestId('save').click();
  await journal.noDialog();
  await expect(journal.row('trip', 'Rysy od Morskiego Oka')).toContainText('4:15');
  await expect(page.getByTestId('trail-highest')).toContainText('2499 m n.p.m.');
});

test('ready routes can be narrowed to one region', async ({ page, journal }) => {
  await page.getByTestId('tab-routes').click();
  for (const [name, region] of [
    ['Kasprowy', 'Tatry'],
    ['Turbacz', 'Gorce'],
  ]) {
    await page.getByTestId('add-route').click();
    await journal.drawTrail([
      [200, 200],
      [360, 280],
    ]);
    await page.getByTestId('trail-name').fill(name);
    await page.getByTestId('trail-region').fill(region);
    await page.getByTestId('save').click();
    await journal.noDialog();
  }
  await expect(page.getByTestId('route-card')).toHaveCount(2);

  await page.getByTestId('region').filter({ hasText: 'Gorce' }).click();
  await expect(page.getByTestId('route-card')).toHaveCount(1);
  await expect(page.getByTestId('route-card')).toContainText('Turbacz');
  await page.getByTestId('region-all').click();
  await expect(page.getByTestId('route-card')).toHaveCount(2);
});

test('a ready route can be walked and counts as done', async ({ page, journal }) => {
  await page.getByTestId('tab-routes').click();
  await expect(page.getByTestId('route-empty')).toBeVisible();
  await page.getByTestId('add-route').click();
  await journal.drawTrail([
    [200, 200],
    [360, 280],
  ]);
  await page.getByTestId('trail-name').fill('Kasprowy');
  await page.getByTestId('trail-region').fill('Tatry');
  await page.getByTestId('trail-time').fill('4:00');
  await page.getByTestId('save').click();
  await journal.noDialog();
  const card = page.getByTestId('route-card').filter({ hasText: 'Kasprowy' });
  await expect(card).toContainText('jeszcze nie');
  await expect(page.getByTestId('routes-done')).toContainText('zrobione 0 z 1');

  await card.getByTestId('route-done-now').click();
  await expect(page.getByTestId('trail-name')).toHaveValue('Kasprowy');
  await expect(page.getByTestId('trail-time')).toHaveValue('4:00');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(card).toContainText('zrobione 1×');
  await expect(page.getByTestId('routes-done')).toContainText('zrobione 1 z 1');
  await page.getByTestId('tab-trips').click();
  await expect(journal.row('trip', 'Kasprowy')).toBeVisible();
});

test('a hike in the trash can come back', async ({ page, journal }) => {
  await page.getByTestId('add-trip').click();
  await journal.drawTrail([
    [220, 220],
    [380, 300],
  ]);
  await page.getByTestId('trail-name').fill('Sarnia Skała');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await page.getByTestId('edit-trip').click();
  await page.getByTestId('move-to-trash').click();
  await journal.noDialog();
  await expect(page.getByTestId('trip-empty')).toBeVisible();
  await page.getByTestId('open-trash').click();
  const trashed = page.getByTestId('trashed-trip');
  await expect(trashed).toContainText('Sarnia Skała');
  await trashed.getByTestId('restore').click();

  await page.getByTestId('open-mountains').click();
  await expect(journal.row('trip', 'Sarnia Skała')).toBeVisible();
});

test('a ride lives on its own page', async ({ page, journal }) => {
  await journal.open('bike');
  await page.getByTestId('add-trip').click();
  await expect(page.getByTestId('trail-form')).toContainText('Nowy przejazd');
  await journal.drawTrail([
    [220, 220],
    [380, 300],
  ]);
  await page.getByTestId('trail-name').fill('Pętla Helska');
  await page.getByTestId('trail-time').fill('1:30');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(journal.row('trip', 'Pętla Helska')).toBeVisible();
  await expect(page.getByTestId('trail-longest')).toContainText('Pętla Helska');
  await journal.open('mountains');
  await expect(page.getByTestId('trip-empty')).toBeVisible();
});
