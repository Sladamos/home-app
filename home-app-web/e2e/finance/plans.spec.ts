import { Page } from '@playwright/test';
import { expect, test } from './test';

async function fillRecurring(page: Page, title: string, amount: string): Promise<void> {
  await page.getByTestId('add-recurring').click();
  await page.getByTestId('title').fill(title);
  await page.getByTestId('amount').fill(amount);
  await page.getByTestId('kind-select').selectOption({ label: 'Jedzenie' });
}

test('a recurring expense waits for a check, can be changed and removed', async ({
  page,
  budget,
}) => {
  await budget.open('recurring');
  await expect(page.getByTestId('no-recurring')).toBeVisible();
  await fillRecurring(page, 'Spotify', '20');
  const note = page.getByTestId('next-date');
  await expect(note).toHaveText('Od razu do sprawdzenia: 1');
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
  await expect(page.getByTestId('operation')).toHaveCount(0);

  await page.getByTestId('open-to-check').click();
  const waiting = page.getByTestId('waiting-month').filter({ hasText: 'Spotify' });
  await expect(waiting).toContainText('25,00');
  await waiting.getByTestId('book-month').click();
  await expect(waiting).toHaveCount(0);
  await page.getByTestId('open-operations').click();
  await expect(budget.operation('Spotify')).toContainText('25,00');

  await page.getByTestId('open-recurring').click();
  await spotify.getByTestId('edit-recurring').click();
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('no-recurring')).toBeVisible();
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(spotify).toBeVisible();
  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('operation')).toHaveCount(1);
});

test('a recurring income is booked with the amount that came or skipped', async ({
  page,
  budget,
}) => {
  await budget.open('recurring');
  for (const [title, amount, source] of [
    ['Wypłata', '9000', 'SALARY'],
    ['Odsetki', '12', 'INTEREST'],
  ]) {
    await page.getByTestId('add-recurring').click();
    await page.getByTestId('type-INCOME').click();
    await page.getByTestId('title').fill(title);
    await page.getByTestId('amount').fill(amount);
    await page.getByTestId('source').selectOption(source);
    await budget.save();
  }
  await expect(page.getByTestId('recurring-sum')).toContainText('9 012,00');

  await page.getByTestId('open-to-check').click();
  const salary = page.getByTestId('waiting-month').filter({ hasText: 'Wypłata' });
  await salary.getByTestId('correct-month').click();
  await page.getByTestId('amount').fill('9200');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('amount')).toHaveValue('9200');
  await page.getByTestId('save').click();
  await expect(salary).toHaveCount(0);
  const interest = page.getByTestId('waiting-month').filter({ hasText: 'Odsetki' });
  await interest.getByTestId('skip-month').click();
  await expect(interest).toHaveCount(0);

  await page.getByTestId('open-operations').click();
  await expect(budget.operation('Wypłata')).toContainText('200,00');
  await expect(budget.operation('Odsetki')).toHaveCount(0);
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

test('an account with recurring operations is archived only after they leave it', async ({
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
  await page.getByTestId('open-to-check').click();
  await page.getByTestId('book-month').click();
  await expect(page.getByTestId('waiting-month')).toHaveCount(0);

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

async function addSalary(page: Page, title: string, amount: string): Promise<void> {
  await page.getByTestId('add-recurring').click();
  await page.getByTestId('type-INCOME').click();
  await page.getByTestId('title').fill(title);
  await page.getByTestId('amount').fill(amount);
  await page.getByTestId('to').selectOption({ label: 'Konto' });
}

test('a salary also transfers and assigns what was planned, or what was changed this month', async ({
  page,
  budget,
}) => {
  await budget.open('accounts');
  await budget.addAccount('Mieszkanie', 'SAVINGS');
  await page.getByTestId('open-recurring').click();
  await addSalary(page, 'Wypłata', '9000');
  await page.getByTestId('step-add-TRANSFER').click();
  await page.getByTestId('step-add-ASSIGNMENT').click();
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveCount(2);
  const steps = page.getByTestId('income-step');
  const transfer = steps.nth(0);
  await expect(transfer).toContainText('Przelew');
  await expect(transfer.getByTestId('step-account').locator('option:checked')).toHaveText(
    'Gotówka',
  );
  await expect(transfer.locator('option', { hasText: /^\s*Konto\s*$/ })).toHaveCount(0);
  await transfer.getByTestId('step-amount').fill('2000');
  await transfer.getByTestId('step-account').selectOption({ label: 'Mieszkanie' });
  await steps.nth(1).getByTestId('step-amount').fill('7000,01');
  await steps.nth(1).getByTestId('step-WANT').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('steps-too-much')).toBeVisible();
  await steps.nth(1).getByTestId('step-amount').fill('1000');
  await expect(page.getByTestId('steps-too-much')).toHaveCount(0);
  await budget.save();
  const salaryRow = page.getByTestId('recurring').filter({ hasText: 'Wypłata' });
  await expect(salaryRow.getByTestId('recurring-steps')).toContainText('2 000,00 zł na Mieszkanie');
  await expect(salaryRow.getByTestId('recurring-steps')).toContainText('1 000,00 zł jako Chcę');

  await addSalary(page, 'Premia', '3000');
  await page.getByTestId('step-add-TRANSFER').click();
  await steps.nth(0).getByTestId('step-amount').fill('500');
  await steps.nth(0).getByTestId('step-account').selectOption({ label: 'Mieszkanie' });
  await budget.save();

  await page.getByTestId('open-to-check').click();
  await page
    .getByTestId('waiting-month')
    .filter({ hasText: 'Wypłata' })
    .getByTestId('book-month')
    .click();
  const bonus = page.getByTestId('waiting-month').filter({ hasText: 'Premia' });
  await bonus.getByTestId('correct-month').click();
  await expect(steps).toHaveCount(1);
  await steps.nth(0).getByTestId('step-amount').fill('800');
  await budget.save();
  await expect(page.getByTestId('waiting-month')).toHaveCount(0);

  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('operation')).toHaveCount(4);
  await expect(budget.operation('Wypłata').filter({ hasText: '2 000,00' })).toHaveCount(1);
  await expect(budget.operation('Premia').filter({ hasText: '800,00' })).toHaveCount(1);
  await page.getByTestId('open-summary').click();
  const bank = page.getByTestId('account-pools').filter({ hasText: 'Konto' });
  await expect(bank.getByTestId('pool-WANT')).toContainText('1 000,00');

  await page.getByTestId('open-recurring').click();
  await page
    .getByTestId('recurring')
    .filter({ hasText: 'Premia' })
    .getByTestId('edit-recurring')
    .click();
  await expect(steps.nth(0).getByTestId('step-amount')).toHaveValue('500,00');
  await steps.nth(0).getByTestId('step-remove').click();
  await budget.save();
  await expect(page.getByTestId('recurring-steps')).toHaveCount(1);
});
