import { APIRequestContext } from '@playwright/test';
import { expect, test } from './test';

const GDYNIA = { latitude: 54.52, longitude: 18.55, name: 'Gdynia' };
const HEL = { latitude: 54.61, longitude: 18.8, name: 'Hel' };

async function storeCruise(
  request: APIRequestContext,
  name: string,
  from: string,
  to: string,
): Promise<string> {
  const id = crypto.randomUUID();
  const stored = await request.put(`/api/sport/cruises/${id}`, {
    data: {
      name,
      from,
      to,
      board: { yacht: 'Zawisza Czarny', role: 'WATCH_OFFICER', skipper: 'Marek', crew: 'Ania' },
      sailing: { hours: 20, nightHours: 6 },
      waypoints: [GDYNIA, HEL, GDYNIA],
    },
  });
  expect(stored.status()).toBe(201);
  return id;
}

async function clickSea(page: import('@playwright/test').Page, x: number, y: number) {
  const map = page.getByTestId('sea-map');
  await map.click({ position: { x, y } });
}

test.beforeEach(async ({ journal }) => {
  await journal.open('sailing');
});

test('a planned cruise is counted only once it is done', async ({ page, journal, request }) => {
  await expect(page.getByTestId('cruise-empty')).toBeVisible();

  await page.getByTestId('add-cruise').click();
  await page.getByTestId('cruise-name').fill('Rejs NEST z Gdyni');
  await journal.pickDay('cruise-from', journal.dayAgo(-30));
  await journal.pickDay('cruise-to', journal.dayAgo(-37));
  await page.getByTestId('cruise-role').selectOption('SKIPPER');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await expect(page.getByTestId('toast')).toContainText('Dodano rejs');
  await expect(page.getByTestId('cruise-chosen')).toContainText('Rejs NEST z Gdyni');
  await expect(page.getByTestId('cruise-state')).toContainText('za 30 dni');
  await expect(page.getByTestId('cruise-facts')).toContainText('Kapitan');
  await expect(page.getByTestId('sailing-miles')).toContainText('0,0 Mm');
  await expect(page.getByTestId('open-sailing')).toContainText('1');

  await storeCruise(request, 'Zatoka', journal.dayAgo(40), journal.dayAgo(38));
  await journal.open('sailing');

  await expect(page.getByTestId('sailing-miles')).toContainText('1 rejs');
  await expect(page.getByTestId('sailing-hours')).toContainText('20 h');
  await expect(page.getByTestId('sailing-hours')).toContainText('w tym nocą 6 h');
  await expect(page.getByTestId('sailing-days')).toContainText('3');
  await expect(page.getByTestId('sailing-ports')).toContainText('2');
  await expect(page.getByTestId('cruise-chosen')).toContainText('Rejs NEST z Gdyni');
  await page.getByTestId('cruise-chip').filter({ hasText: 'Zatoka' }).click();
  await expect(page.getByTestId('cruise-state')).toContainText('odbyty');
  await expect(page.getByTestId('cruise-leg')).toHaveCount(2);
  await expect(page.getByTestId('cruise-legs')).toContainText('Gdynia');
  await expect(page.getByTestId('cruise-legs')).toContainText('Razem');
});

test('a cruise needs a name and an end that is not before its start', async ({ page, journal }) => {
  await page.getByTestId('add-cruise').click();
  await journal.pickDay('cruise-to', journal.dayAgo(3));
  await page.getByTestId('cruise-hours').fill('10');
  await page.getByTestId('cruise-night-hours').fill('12');
  await page.getByTestId('save').click();

  const form = page.getByTestId('cruise-form');
  await expect(form).toContainText('Podaj nazwę rejsu');
  await expect(form).toContainText('Koniec jest przed początkiem');
  await expect(form).toContainText('Nocą nie więcej godzin niż w ogóle');

  await page.getByTestId('dialog-close').click();
  await expect(page.getByTestId('confirm')).toBeVisible();
});

test('points clicked on the sea make the legs and can be named and removed', async ({
  page,
  journal,
}) => {
  await page.getByTestId('add-cruise').click();
  await page.getByTestId('cruise-name').fill('Bałtyk');
  await page.getByTestId('save').click();
  await journal.noDialog();
  await expect(page.getByTestId('legs-empty')).toBeVisible();
  await expect(page.getByTestId('sea-map').locator('.leaflet-tile-loaded').first()).toBeVisible();

  await clickSea(page, 200, 200);
  await expect(page.getByTestId('cruise-point')).toHaveCount(1);
  await clickSea(page, 320, 260);
  await expect(page.getByTestId('cruise-point')).toHaveCount(2);
  await clickSea(page, 420, 200);
  await expect(page.getByTestId('cruise-point')).toHaveCount(3);
  await expect(page.getByTestId('cruise-leg')).toHaveCount(2);
  await expect(page.getByTestId('cruise-leg').first()).toContainText('punkt 1');

  await page.getByTestId('point-name').first().fill('Gdynia');
  await page.getByTestId('point-name').first().press('Enter');
  await expect(page.getByTestId('cruise-leg').first()).toContainText('Gdynia');

  await page.getByTestId('remove-last-point').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Usuń punkt' }).click();
  await expect(page.getByTestId('cruise-point')).toHaveCount(2);
  await expect(page.getByTestId('cruise-leg')).toHaveCount(1);

  await page.getByTestId('remove-point').first().click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Usuń punkt' }).click();
  await expect(page.getByTestId('cruise-point')).toHaveCount(1);
  await expect(page.getByTestId('point-name').first()).toHaveValue('');
  await expect(page.getByTestId('wind-link')).toHaveAttribute('href', /\/wind\/\d+\.\d\d\//);
});

test('the logbook keeps entries in time order, changes and removes them', async ({
  page,
  journal,
  request,
}) => {
  await storeCruise(request, 'Zatoka', journal.dayAgo(4), journal.dayAgo(2));
  await journal.open('sailing');
  await expect(page.getByTestId('logbook-empty')).toBeVisible();

  await page.getByTestId('add-entry').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('logbook-form')).toContainText('Opisz wpis');
  await page.getByTestId('logbook-time').fill('14:30');
  await page.getByTestId('logbook-force').selectOption('5');
  await page.getByTestId('logbook-direction').selectOption('NW');
  await page.getByTestId('logbook-course').fill('95');
  await page.getByTestId('logbook-text').fill('Hel, zacumowani');
  await page.getByTestId('save').click();
  await journal.noDialog();

  await page.getByTestId('add-entry').click();
  await page.getByTestId('logbook-time').fill('8:00');
  await page.getByTestId('logbook-text').fill('Wyjście z Gdyni');
  await page.getByTestId('save').click();
  await journal.noDialog();

  const rows = page.getByTestId('logbook-row');
  await expect(rows).toHaveCount(2);
  await expect(rows.first()).toContainText('Wyjście z Gdyni');
  await expect(rows.last()).toContainText('NW 5°B');
  await expect(rows.last()).toContainText('95°');

  await rows.last().getByRole('button').click();
  await page.getByTestId('logbook-course').fill('');
  await page.getByTestId('save').click();
  await journal.noDialog();
  await expect(rows.last()).toContainText('–');

  await rows.first().getByRole('button').click();
  await page.getByTestId('remove-entry').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Usuń wpis' }).click();
  await journal.noDialog();
  await expect(rows).toHaveCount(1);
  await expect(page.getByTestId('toast')).toContainText('Usunięto wpis');
});

test('a cruise in the trash keeps its logbook and comes back', async ({
  page,
  journal,
  request,
}) => {
  const id = await storeCruise(request, 'Zatoka', journal.dayAgo(4), journal.dayAgo(2));
  const entry = await request.put(`/api/sport/cruises/${id}/logbook/${crypto.randomUUID()}`, {
    data: {
      at: `${journal.dayAgo(4)}T08:00:00`,
      windForce: 3,
      windDirection: 'W',
      text: 'Wyjście',
    },
  });
  expect(entry.status()).toBe(201);
  await journal.open('sailing');

  await page.getByTestId('edit-cruise').click();
  await page.getByTestId('move-to-trash').click();
  await journal.noDialog();
  await expect(page.getByTestId('cruise-empty')).toBeVisible();

  await page.getByTestId('open-trash').click();
  const trashed = page.getByTestId('trashed-cruise');
  await expect(trashed).toContainText('Rejs: Zatoka');
  await trashed.getByTestId('restore').click();
  await page.getByTestId('open-sailing').click();
  await expect(page.getByTestId('logbook-row')).toContainText('Wyjście');
});
