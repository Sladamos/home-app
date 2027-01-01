import { randomUUID } from 'node:crypto';
import { Page } from '@playwright/test';
import { CloudDatabase } from '../cloud-database';
import { Budget } from './budget';
import { expect, test } from './test';

const onPostgres = process.env['E2E_DATABASE'] === 'postgres';
const cloudDatabase = new CloudDatabase('finance');
const WRITTEN_ON = new Date().toLocaleDateString('sv-SE');
const PHONE = "'7b0e9d52-4a1f-4c36-8f6d-2c5b8a9e1d70', 'e2e-phone-key'";

function connectPhone(): void {
  cloudDatabase.run(
    'INSERT INTO home_app.phone (id, name, key_hash, last_seen_at)' +
      ` SELECT id::uuid, 'Pixel 8', home_app.hash_of(key), now() FROM (VALUES (${PHONE})) AS phone (id, key)` +
      ' ON CONFLICT DO NOTHING',
  );
}

function phoneSends(id: string, text: string): string {
  return cloudDatabase.run(
    `SELECT add_phone_expense(${PHONE}, '${id}', '${text}', '${WRITTEN_ON}')`,
  );
}

async function receiveFromPhone(page: Page, ...texts: readonly string[]): Promise<void> {
  const waiting = texts.map((text) => ({ id: randomUUID(), text, writtenOn: WRITTEN_ON }));
  await page.route('**/api/finance/phone-expenses', (route) => route.fulfill({ json: waiting }));
}

async function openToCheck(page: Page, budget: Budget): Promise<void> {
  await budget.open();
  await page.getByTestId('open-to-check').click();
}

test('expenses understood from the phone are approved together', async ({ page, budget }) => {
  await receiveFromPhone(
    page,
    'lidl 80 jedzenie gotówką',
    'drobiazg od babci',
    'piekarnia 12 jedzenie',
  );
  await openToCheck(page, budget);
  await expect(page.getByTestId('open-to-check')).toContainText('3');

  await page.getByTestId('approve-ready').click();

  await expect(page.getByTestId('phone-expense')).toHaveCount(1);
  await expect(page.getByTestId('phone-expense')).toContainText('drobiazg od babci');
  await page.getByTestId('open-operations').click();
  await expect(budget.operation('Lidl')).toContainText('80,00');
  await expect(budget.operation('Piekarnia')).toContainText('12,00');
});

test('an unclear expense is completed in the form', async ({ page, budget }) => {
  await receiveFromPhone(page, 'drobiazg od babci');
  await openToCheck(page, budget);
  await expect(page.getByTestId('missing')).toContainText('kwoty');

  await page.getByTestId('complete-phone-expense').click();
  await expect(page.getByTestId('title')).toHaveValue('Drobiazg od babci');
  await page.getByTestId('amount').fill('25');
  await budget.chooseKind('Jedzenie');
  await budget.save();

  await expect(page.getByTestId('no-phone-expenses')).toBeVisible();
  await page.getByTestId('open-operations').click();
  await expect(budget.operation('Drobiazg od babci')).toContainText('25,00');
});

test('a skipped expense comes back with undo', async ({ page, budget }) => {
  await receiveFromPhone(page, 'kebab 32 jedzenie');
  await openToCheck(page, budget);

  await page.getByTestId('skip-phone-expense').click();
  await expect(page.getByTestId('phone-expense')).toHaveCount(0);
  await page.getByRole('button', { name: 'Cofnij' }).click();

  await expect(page.getByTestId('phone-expense')).toHaveCount(1);
});

test('an expense sent by a connected phone is approved once', async ({ page, budget }) => {
  test.skip(!onPostgres, 'phones work with the cloud database');
  const id = randomUUID();
  connectPhone();
  expect(phoneSends(id, 'lidl 80 jedzenie')).toBe('added');
  await openToCheck(page, budget);

  await page.getByTestId('approve-phone-expense').click();
  await expect(page.getByTestId('no-phone-expenses')).toBeVisible();
  expect(phoneSends(id, 'lidl 80 jedzenie')).toBe('added');
  await page.reload();

  await expect(page.getByTestId('no-phone-expenses')).toBeVisible();
  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('operation')).toHaveCount(1);
});

test('the list is not in the menu when no phone can be connected', async ({ page, budget }) => {
  test.skip(onPostgres, 'the cloud database lets phones connect');
  await budget.open();

  await expect(page.getByTestId('open-operations')).toBeVisible();
  await expect(page.getByTestId('open-to-check')).toHaveCount(0);
});

test('expenses sent from the phone show up while the page stays open', async ({ page, budget }) => {
  await page.clock.install();
  let waiting: object[] = [];
  await page.route('**/api/finance/phone-expenses', (route) => route.fulfill({ json: waiting }));
  await budget.open();
  await expect(page.getByTestId('open-to-check').filter({ hasText: '1' })).toHaveCount(0);

  waiting = [{ id: randomUUID(), text: 'lidl 80 jedzenie gotówką', writtenOn: WRITTEN_ON }];
  await page.clock.fastForward(10_000);

  await expect(page.getByTestId('open-to-check')).toContainText('1');
  waiting = [];
  await page.clock.fastForward(10_000);
  await expect(page.getByTestId('open-to-check').filter({ hasText: '1' })).toHaveCount(0);
});
