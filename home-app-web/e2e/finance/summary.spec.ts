import { expect, test } from './test';

test('money without a purpose is assigned on an account and on cash', async ({ page, budget }) => {
  await budget.open();
  await budget.addIncome('Wypłata', '5000', 'Konto');
  await budget.addTransfer('200', 'Konto', 'Gotówka');
  await budget.startExpense('Zakupy', '3000', 'Konto');
  await budget.save();
  await page.getByTestId('open-summary').click();

  const bank = page.getByTestId('account-pools').filter({ hasText: 'Konto' });
  const cash = page.getByTestId('account-pools').filter({ hasText: 'Gotówka' });
  await expect(bank.getByTestId('pool-MUST')).toContainText('−3 000,00');
  await expect(bank.getByTestId('pool-UNKNOWN')).toContainText('4 800,00');
  await expect(cash.getByTestId('pool-UNKNOWN')).toContainText('200,00');

  await bank.getByTestId('cover-MUST').click();
  await expect(page.getByTestId('amount')).toHaveValue('3000,00');
  await budget.save();
  await expect(bank.getByTestId('cover-MUST')).toHaveCount(0);
  await expect(bank.getByTestId('pool-UNKNOWN')).toContainText('1 800,00');

  await cash.getByTestId('assign').click();
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveCount(1);
  await budget.press('assign-WANT');
  await page.getByTestId('amount').fill('50');
  await budget.save();
  await page.reload();
  await expect(cash.getByTestId('pool-WANT')).toContainText('50,00');
  await expect(cash.getByTestId('pool-UNKNOWN')).toContainText('150,00');
  await expect(page.getByTestId('all-pools').getByTestId('pool-total')).toContainText('2 000,00');

  await cash.getByTestId('assign').click();
  await budget.press('assign-WANT');
  await budget.save();
  await expect(cash.getByTestId('pool-WANT')).toContainText('200,00');
  await expect(cash.getByTestId('pool-UNKNOWN')).toContainText('0,00');
  await expect(cash.getByTestId('assign')).toHaveText('Przypisane');
});

test('an assignment is removed, brought back and not left by accident', async ({
  page,
  budget,
}) => {
  await budget.open();
  await budget.addIncome('Wypłata', '100', 'Konto');
  await page.getByTestId('open-summary').click();
  const bank = page.getByTestId('account-pools').filter({ hasText: 'Konto' });

  await bank.getByTestId('assign').click();
  await budget.press('assign-MUST');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await page.getByTestId('amount').fill('40');
  await budget.save();
  await expect(bank.getByTestId('pool-MUST')).toContainText('40,00');

  await bank.getByTestId('assign').click();
  await page.getByTestId('remove-assignment').click();
  await expect(page.getByTestId('assignment')).toHaveCount(0);
  await expect(page.getByTestId('unassigned')).toContainText('100,00');
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(page.getByTestId('assignment')).toHaveCount(1);
  await expect(page.getByTestId('unassigned')).toContainText('60,00');
});

test('amounts of the summary lead to their operations', async ({ page, budget }) => {
  await budget.open();
  await budget.addIncome('Wypłata', '100', 'Konto');
  await budget.startExpense('Obiad', '30', 'Gotówka');
  await budget.save();
  await budget.startExpense('Kino', '20', 'Konto');
  await budget.chooseKind('Rozrywka');
  await budget.save();

  const paths = [
    ['spent-MUST', 'Obiad'],
    ['spent-WANT', 'Kino'],
    ['income-UNKNOWN', 'Wypłata'],
  ];
  for (const [amount, title] of paths) {
    await page.getByTestId('open-summary').click();
    await page.getByTestId(amount).click();
    await expect(page.getByTestId('operation')).toHaveCount(1);
    await expect(budget.operation(title)).toBeVisible();
  }
  await page.getByTestId('open-summary').click();
  await page.getByTestId('spent-kind').filter({ hasText: 'Rozrywka' }).click();
  await expect(budget.operation('Kino')).toBeVisible();
  await expect(page.getByTestId('operation')).toHaveCount(1);
  await page.getByTestId('open-summary').click();
  await page
    .getByTestId('account-pools')
    .filter({ hasText: 'Konto' })
    .getByTestId('open-account')
    .click();
  await expect(page.getByTestId('operation')).toHaveCount(2);
});

test('only money that is there can be assigned and every account is shown', async ({
  page,
  budget,
}) => {
  await budget.open();
  await budget.startExpense('Obiad', '30', 'Konto');
  await budget.save();
  await page.getByTestId('open-summary').click();

  await expect(page.getByTestId('account-pools')).toHaveCount(2);
  await expect(page.getByTestId('assign')).toHaveCount(0);

  await budget.open();
  await budget.addIncome('Zwrot podatku', '30', 'Konto');
  await page.getByTestId('open-summary').click();
  await page.getByTestId('cover-MUST').click();
  await budget.save();
  await page.getByRole('button', { name: 'Przypisane' }).click();
  await expect(page.getByTestId('amount')).toHaveCount(0);
  await page.getByTestId('remove-assignment').click();
  await expect(page.getByTestId('amount')).toBeVisible();
});

test('charts show months and days, a month can be opened from them', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Obiad', '30', 'Konto');
  await budget.save();
  await page.getByTestId('open-summary').click();

  await expect(page.getByTestId('month')).toHaveCount(6);
  await expect(page.getByTestId('month').last()).toHaveAccessibleName(/Wydane 30,00/);
  await page.getByTestId('running-chart').getByRole('slider').focus();
  await page.keyboard.press('ArrowRight');
  await expect(page.getByTestId('running-chart').locator('.chart-tip')).toBeVisible();

  await page.getByTestId('month').first().click();
  await expect(page.getByTestId('stat-spent')).toContainText('0,00');
  await expect(page.getByTestId('kinds-breakdown')).toHaveCount(0);
});

test('money put aside or lent is its own part of the income and leads to its operations', async ({
  page,
  budget,
}) => {
  await budget.open('accounts');
  await budget.addAccount('Mieszkaniowe', 'SAVINGS');
  await budget.open();
  await budget.addIncome('Wypłata', '1000', 'Konto');
  await budget.addTransfer('300', 'Konto', 'Mieszkaniowe');
  await page.getByTestId('open-debts').click();
  await budget.lend('Paulina', '50', 'Konto');
  await page.getByTestId('open-summary').click();

  await expect(page.getByTestId('income-SAVED')).toContainText('300,00');
  await expect(page.getByTestId('income-LENT')).toContainText('50,00');
  await expect(page.getByTestId('income-UNKNOWN')).toContainText('650,00');
  await expect(page.getByTestId('spent-SAVED')).toContainText('300,00');
  await expect(page.getByTestId('spent-UNSPENT')).toContainText('650,00');
  await page.getByTestId('income-SAVED').click();
  await expect(page.getByTestId('operation')).toHaveCount(1);
  await expect(page.getByTestId('operation')).toContainText('Mieszkaniowe');
  await page.getByTestId('open-summary').click();
  await page.getByTestId('income-LENT').click();
  await expect(page.getByTestId('operation')).toHaveCount(1);
  await expect(page.getByTestId('operation')).toContainText('Paulina');
});

test('recent months count the current month and move by their length', async ({ page, budget }) => {
  await page.clock.install({ time: new Date('2026-08-10T10:00:00') });
  await budget.open();
  await budget.startExpense('Obiad', '30', 'Konto');
  await budget.save();
  await page.clock.setSystemTime(new Date('2026-12-16T10:00:00'));
  await budget.open();
  await page.getByTestId('open-summary').click();

  await page.getByTestId('period').click();
  await page.getByTestId('unit-RECENT').click();
  await page.getByTestId('recent-choice').filter({ hasText: '3 miesiące' }).click();
  await expect(page.getByTestId('period')).toHaveText('Ostatnie 3 miesiące');
  await expect(page.getByTestId('stat-spent')).toContainText('0,00');
  await expect(page.getByTestId('next-period')).toBeDisabled();

  await page.getByTestId('previous-period').click();
  await expect(page.getByTestId('period')).toHaveText(/lipiec – wrzesień 2026/i);
  await expect(page.getByTestId('stat-spent')).toContainText('30,00');

  await page.getByTestId('next-period').click();
  await expect(page.getByTestId('period')).toHaveText('Ostatnie 3 miesiące');
  await page.getByTestId('period').click();
  await expect(page.getByTestId('recent-choice').filter({ hasText: '3 miesiące' })).toHaveAttribute(
    'aria-pressed',
    'true',
  );
  await page.getByTestId('recent-choice').filter({ hasText: '12 miesięcy' }).click();
  await expect(page.getByTestId('period')).toHaveText('Ostatnie 12 miesięcy');
  await expect(page.getByTestId('stat-spent')).toContainText('30,00');
  await expect(page.getByTestId('month')).toHaveCount(12);
});
