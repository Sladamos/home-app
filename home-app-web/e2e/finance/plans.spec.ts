import { Page } from '@playwright/test';
import { expect, test } from './test';

async function fillRecurring(page: Page, title: string, amount: string): Promise<void> {
  await page.getByTestId('add-recurring').click();
  await page.getByTestId('title').fill(title);
  await page.getByTestId('amount').fill(amount);
  await page.getByTestId('kind-select').selectOption({ label: 'Jedzenie' });
}

test('a recurring expense adds itself, can be changed and removed', async ({ page, budget }) => {
  await budget.open('recurring');
  await expect(page.getByTestId('no-recurring')).toBeVisible();
  await fillRecurring(page, 'Spotify', '20');
  const note = page.getByTestId('next-date');
  await expect(note).toHaveText('Wydatki dodane od razu: 1');
  const today = new Date().getDate();
  const otherDay = today === 1 ? 2 : today - 1;
  await page.getByTestId('day').selectOption(String(otherDay));
  await expect(note).toContainText(`Najbliższa: ${otherDay} `);
  await page.getByTestId('day').selectOption(String(today));
  await budget.save();
  const spotify = page.getByTestId('recurring').filter({ hasText: 'Spotify' });
  await expect(spotify).toContainText('20,00');

  await spotify.getByTestId('edit-recurring').click();
  await page.getByTestId('amount').fill('25');
  await budget.save();
  await expect(page.getByTestId('recurring-sum')).toContainText('25,00');
  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('operation')).toHaveCount(1);
  await expect(budget.operation('Spotify')).toContainText('20,00');

  await page.getByTestId('open-recurring').click();
  await spotify.getByTestId('edit-recurring').click();
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('no-recurring')).toBeVisible();
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(spotify).toBeVisible();
  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('operation')).toHaveCount(1);
});

test('a recurring expense needs every field and is not lost by accident', async ({
  page,
  budget,
}) => {
  await budget.open('recurring');
  await page.getByTestId('add-recurring').click();
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveCount(4);
  await page.getByTestId('title').fill('Czynsz');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('title')).toHaveValue('Czynsz');
});

test('an account with recurring expenses is archived only after they leave it', async ({
  page,
  budget,
}) => {
  await budget.open('recurring');
  await fillRecurring(page, 'Spotify', '20');
  await page.getByTestId('from').selectOption({ label: 'Konto' });
  await budget.save();
  await page.getByTestId('open-accounts').click();
  const account = page.getByTestId('account').filter({ hasText: 'Konto' });
  await account.getByTestId('edit-account').click();
  await page.getByTestId('archive').click();
  await expect(page.getByRole('alert')).toContainText('Spotify');
  await page.getByTestId('cancel').click();

  await page.getByTestId('open-recurring').click();
  await page.getByTestId('edit-recurring').click();
  await page.getByTestId('from').selectOption({ label: 'Gotówka' });
  await budget.save();
  await page.getByTestId('open-accounts').click();
  await account.getByTestId('edit-account').click();
  await page.getByTestId('archive').click();
  await expect(page.getByTestId('archived-account')).toContainText('Konto');
});

test('refreshing the page asks before a started form is lost', async ({ page, budget }) => {
  const questions: string[] = [];
  page.on('dialog', async (dialog) => {
    questions.push(dialog.type());
    await dialog.dismiss();
  });
  await budget.open('goals');
  await page.getByTestId('add-goal').click();
  await page.getByTestId('name').fill('Rower');
  await page.evaluate(() => location.reload());
  await expect.poll(() => questions).toEqual(['beforeunload']);
  await expect(page.getByTestId('name')).toHaveValue('Rower');

  await page.getByTestId('name').fill('');
  await expect(page.getByText('Niezapisane zmiany')).toHaveCount(0);
  await page.reload();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(questions).toEqual(['beforeunload']);
});

test('a goal grows with money written by hand and does not touch accounts', async ({
  page,
  budget,
}) => {
  await budget.open('goals');
  await expect(page.getByTestId('no-goals')).toBeVisible();
  await page.getByTestId('add-goal').click();
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveCount(2);
  await page.getByTestId('name').fill('Auto');
  await page.getByTestId('amount').fill('20000');
  await budget.save();
  const goal = page.getByTestId('goal').filter({ hasText: 'Auto' });
  await expect(goal.getByTestId('goal-state')).toContainText('brakuje 20 000,00');

  await goal.getByTestId('put-aside').click();
  await page.getByTestId('amount').fill('500');
  await page.getByTestId('save').click();
  const details = page.getByRole('dialog', { name: 'Auto' });
  await expect(details.getByTestId('goal-saved')).toContainText('500,00');
  await details.getByTestId('edit-goal-entry').click();
  await page.getByTestId('amount').fill('20000');
  await page.getByTestId('save').click();
  await expect(details.getByTestId('goal-state')).toContainText('uzbierane');
  await details.getByTestId('remove-goal-entry').click();
  await expect(details.getByTestId('goal-entry')).toHaveCount(0);
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(details.getByTestId('goal-entry')).toHaveCount(1);

  await details.getByTestId('remove').click();
  await expect(page.getByTestId('no-goals')).toBeVisible();
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(goal.getByTestId('goal-state')).toContainText('uzbierane');
  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('empty')).toBeVisible();
});
