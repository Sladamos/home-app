import { randomUUID } from 'node:crypto';
import { Page } from '@playwright/test';
import { CloudDatabase } from '../cloud-database';
import { Agenda } from './agenda';
import { expect, test } from './test';

const onPostgres = process.env['E2E_DATABASE'] === 'postgres';
const cloudDatabase = new CloudDatabase('organizer');
const PHONE = "'7b0e9d52-4a1f-4c36-8f6d-2c5b8a9e1d70', 'e2e-phone-key'";

function connectPhone(): void {
  cloudDatabase.run(
    'INSERT INTO home_app.phone (id, name, key_hash, last_seen_at)' +
      ` SELECT id::uuid, 'Pixel 8', home_app.hash_of(key), now() FROM (VALUES (${PHONE})) AS phone (id, key)` +
      ' ON CONFLICT DO NOTHING',
  );
}

function phoneSends(id: string, text: string, day: string): string {
  return cloudDatabase.run(`SELECT put_phone_task(${PHONE}, '${id}', '${text}', '${day}T09:30')`);
}

async function receiveFromPhone(page: Page, agenda: Agenda, ...texts: string[]): Promise<void> {
  const writtenAt = `${agenda.dayAfter(0)}T09:30:00`;
  const waiting = texts.map((text) => ({
    id: randomUUID(),
    text,
    description: 'Kod 1234',
    writtenAt,
  }));
  await page.route('**/api/organizer/phone-tasks', (route) => route.fulfill({ json: waiting }));
}

test('sentences from the phone are approved together', async ({ page, agenda }) => {
  await receiveFromPhone(page, agenda, 'jutro 18 odebrać paczkę', 'jutro', 'oddać książkę');
  await agenda.open();
  await expect(page.getByTestId('open-toCheck')).toContainText('3');
  await page.getByTestId('open-toCheck').click();
  await expect(page.getByTestId('phone-task').first()).toContainText('jutro, 18:00');
  await expect(page.getByTestId('phone-description').first()).toHaveText('Kod 1234');

  await page.getByTestId('approve-ready').click();

  await expect(page.getByTestId('phone-task')).toHaveCount(1);
  await expect(page.getByTestId('missing')).toBeVisible();
  await page.getByTestId('open-tasks').click();
  await expect(await agenda.taskOn('Odebrać paczkę', agenda.dayAfter(1))).toContainText('18:00');
  await expect(agenda.undated('Oddać książkę')).toBeVisible();
});

test('a sentence without a title is completed in the form', async ({ page, agenda }) => {
  await receiveFromPhone(page, agenda, 'jutro');
  await agenda.open('to-check');

  await page.getByTestId('edit').click();
  await expect(page.getByTestId('task-form')).toBeVisible();
  await page.keyboard.press('Escape');
  await agenda.noDialog();
  await page.getByTestId('edit').click();
  await page.getByTestId('title').fill('Dentysta');
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('confirm')).toBeVisible();
  await page.keyboard.press('Escape');
  await page.getByTestId('save').click();

  await expect(page.getByTestId('no-phone-tasks')).toBeVisible();
  await page.getByTestId('open-tasks').click();
  await expect(await agenda.taskOn('Dentysta', agenda.dayAfter(1))).toBeVisible();
});

test('a skipped sentence comes back with undo', async ({ page, agenda }) => {
  await receiveFromPhone(page, agenda, 'oddać książkę');
  await agenda.open('to-check');

  await page.getByTestId('skip').click();
  await expect(page.getByTestId('phone-task')).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();

  await expect(page.getByTestId('phone-task')).toHaveCount(1);
});

test('a sentence sent by a connected phone is approved once', async ({ page, agenda }) => {
  test.skip(!onPostgres, 'phones work with the cloud database');
  const id = randomUUID();
  connectPhone();
  expect(phoneSends(id, 'jutro dentysta', agenda.dayAfter(0))).toBe('added');
  await agenda.open('to-check');

  await page.getByTestId('approve').click();
  await expect(page.getByTestId('no-phone-tasks')).toBeVisible();
  expect(phoneSends(id, 'jutro dentysta', agenda.dayAfter(0))).toBe('added');
  await page.reload();

  await expect(page.getByTestId('no-phone-tasks')).toBeVisible();
  await page.getByTestId('open-tasks').click();
  await expect(page.getByTestId('task-chip')).toHaveCount(1);
});

test('the list is not in the menu when no phone can be connected', async ({ page, agenda }) => {
  test.skip(onPostgres, 'the cloud database lets phones connect');
  await agenda.open();

  await expect(page.getByTestId('open-tasks')).toBeVisible();
  await expect(page.getByTestId('open-toCheck')).toHaveCount(0);
});
