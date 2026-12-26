import { expect, test } from './test';

test('lent money comes back in part and the rest becomes an expense', async ({ page, budget }) => {
  await budget.open('debts');
  await expect(page.getByTestId('no-debts')).toBeVisible();
  await budget.lend('Paulina', '300', 'Gotówka');
  await expect(page.getByTestId('debts-LENT')).toContainText('−300,00');

  await budget.debt('Paulina').getByTestId('settle').click();
  await page.getByTestId('amount').fill('300,01');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('settlement-form')).toContainText('Zostało 300,00');
  await page.getByTestId('amount').fill('200');
  await budget.save();
  await expect(budget.debt('Paulina')).toContainText('zostało 100,00');

  await budget.debt('Paulina').getByTestId('settle').click();
  await budget.press('settle-EXPENSE');
  await budget.chooseKind('Rozrywka');
  await expect(page.getByTestId('purpose-WANT')).toHaveAttribute('aria-pressed', 'true');
  await page.getByTestId('title').fill('Pizza');
  await budget.save();

  await expect(page.getByTestId('no-debts')).toBeVisible();
  await page.getByTestId('toggle-settled').click();
  await expect(page.getByTestId('settled-debt')).toContainText('przekształcone na wydatek');
  await page.getByTestId('toggle-settled').click();
  await expect(page.getByTestId('settled-debt')).toHaveCount(0);

  await budget.open();
  await expect(budget.operation('Pizza')).toContainText('−100,00');
  await expect(budget.operation('Pizza')).toContainText('z długu: Paulina');
  await expect(budget.operation('+200,00')).toContainText('Zwrot');
  await expect(budget.operation('Pożyczone ode mnie')).toContainText('−200,00');
  await budget.startExpense('Zakupy', '30', 'Gotówka');
  await budget.save();
  await page.getByTestId('filter-debt').selectOption({ label: 'Zwrot' });
  await expect(page.getByTestId('operation')).toHaveCount(2);
  await expect(budget.operation('Pizza')).toContainText('Zwrot');
  await page.getByTestId('clear-filters').click();
  await expect(page.getByTestId('operation')).toHaveCount(4);
  await page.getByTestId('open-summary').click();
  await expect(page.getByTestId('stat-spent')).toContainText('130,00');
  await expect(page.getByTestId('stat-income')).toContainText('0,00');
});

test('a borrowed loan is paid with an expense and with money', async ({ page, budget }) => {
  await budget.open('debts');
  await budget.borrow('Tomek', '150', 'Konto');
  await expect(page.getByTestId('debts-BORROWED')).toContainText('+150,00');

  await budget.debt('Tomek').getByTestId('settle').click();
  await budget.press('settle-EXPENSE');
  await budget.press('mode-several');
  await budget.fillPart(0, 'Jedzenie', '30');
  await budget.fillPart(1, 'Rozrywka', '20');
  await page.getByTestId('from').selectOption({ label: 'Gotówka' });
  await budget.save();
  await expect(budget.debt('Tomek')).toContainText('zostało 100,00');

  await budget.debt('Tomek').getByTestId('settle').click();
  await expect(page.getByTestId('amount')).toHaveValue('100,00');
  await budget.save();
  await expect(budget.debt('Tomek')).toHaveCount(0);

  await page.reload();
  await page.getByTestId('toggle-settled').click();
  await page.getByTestId('open-debt').click();
  await expect(page.getByTestId('settlement')).toHaveCount(2);
});

test('things someone bought for me are spent once and paid back from two accounts', async ({
  page,
  budget,
}) => {
  await budget.open('debts');
  await page.getByTestId('add-debt').click();
  await budget.press('loan-BORROWED');
  await budget.press('got-bought');
  await expect(page.getByTestId('to')).toHaveCount(0);
  await page.getByTestId('person').fill('Paulina');
  await budget.press('mode-several');
  await budget.fillPart(0, 'Prezenty', '60');
  await page.getByTestId('part-name').nth(0).fill('Portfel');
  await budget.fillPart(1, 'Prezenty', '60');
  await page.getByTestId('part-name').nth(1).fill('Kawa');
  await budget.save();
  await expect(budget.debt('Paulina')).toContainText('120,00');

  await budget.debt('Paulina').getByTestId('settle').click();
  await page.getByTestId('amount').fill('100');
  await page.getByTestId('from').selectOption({ label: 'Gotówka' });
  await budget.save();
  await budget.debt('Paulina').getByTestId('settle').click();
  await expect(page.getByTestId('amount')).toHaveValue('20,00');
  await page.getByTestId('from').selectOption({ label: 'Konto' });
  await budget.save();
  await expect(page.getByTestId('no-debts')).toBeVisible();

  await page.getByTestId('toggle-settled').click();
  await page.getByTestId('open-debt').click();
  await expect(page.getByTestId('bought-thing')).toHaveText(['Portfel 60,00 zł', 'Kawa 60,00 zł']);
  await expect(page.getByTestId('settlement')).toHaveCount(2);
  await page.getByTestId('edit').click();
  await expect(page.getByTestId('got-bought')).toHaveAttribute('aria-pressed', 'true');
  await expect(page.getByTestId('part-name').nth(0)).toHaveValue('Portfel');
  await expect(page.getByTestId('part-name').nth(1)).toHaveValue('Kawa');
  await page.getByTestId('cancel').click();

  await budget.open();
  await expect(page.getByTestId('operation')).toHaveCount(3);
  await expect(budget.operation('Prezenty')).toContainText('Kupione za mnie');
  await expect(budget.operation('Prezenty')).toContainText('−120,00');
  await page.getByTestId('open-summary').click();
  await expect(page.getByTestId('stat-spent')).toContainText('120,00');
  await expect(page.getByTestId('stat-income')).toContainText('0,00');
  const cash = page.getByTestId('account-pools').filter({ hasText: 'Gotówka' });
  await expect(cash.getByTestId('pool-WANT')).toContainText('−100,00');
  await expect(cash.getByTestId('pool-UNKNOWN')).toContainText('0,00');
});

test('a settlement is changed and removed, the amount goes back to the debt', async ({
  page,
  budget,
}) => {
  await budget.open('debts');
  await budget.lend('Marek', '120', 'Konto');
  await budget.debt('Marek').getByTestId('settle').click();
  await budget.save();
  await page.getByTestId('toggle-settled').click();
  await page.getByTestId('open-debt').click();
  await page.getByTestId('open-settlement').click();
  await page.getByTestId('amount').fill('50');
  await budget.save();
  await expect(budget.debt('Marek')).toContainText('zostało 70,00');

  await budget.debt('Marek').getByTestId('open-debt').click();
  await page.getByTestId('remove-settlement').click();
  await page.getByRole('alertdialog').getByRole('button', { name: 'Usuń' }).click();
  await expect(page.getByTestId('settlement')).toHaveCount(0);
  await expect(page.getByTestId('debt-left')).toContainText('120,00');
});

test('a debt cannot shrink below what was settled and goes away with its settlements', async ({
  page,
  budget,
}) => {
  await budget.open('debts');
  await budget.lend('Marek', '120', 'Konto');
  await budget.debt('Marek').getByTestId('settle').click();
  await page.getByTestId('amount').fill('50');
  await budget.save();

  await budget.debt('Marek').getByTestId('open-debt').click();
  await page.getByTestId('edit').click();
  await page.getByTestId('amount').fill('49');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('operation-form')).toContainText('Rozliczone już 50,00');
  await page.getByTestId('amount').fill('60');
  await budget.save();
  await expect(budget.debt('Marek')).toContainText('zostało 10,00');

  await budget.debt('Marek').getByTestId('open-debt').click();
  await page.getByTestId('remove').click();
  const question = page.getByRole('alertdialog');
  await question.getByRole('button', { name: 'Anuluj' }).click();
  await expect(page.getByTestId('debt-details')).toBeVisible();
  await page.getByTestId('remove').click();
  await question.getByRole('button', { name: 'Usuń' }).click();
  await expect(page.getByTestId('no-debts')).toBeVisible();
  await budget.open();
  await expect(page.getByTestId('operation')).toHaveCount(0);
});

test('a debt can be due in the future and leaving its form asks first', async ({
  page,
  budget,
}) => {
  await budget.open('debts');
  await page.getByTestId('add-debt').click();
  await page.getByTestId('person').fill('Ania');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('person')).toBeFocused();
  await page.getByTestId('amount').fill('10');
  await page.getByTestId('due-date').click();
  await page.getByRole('button', { name: 'Następny miesiąc' }).click();
  await page.locator('.cal-day').last().click();
  await budget.save();

  await expect(budget.debt('Ania')).toContainText('termin ');
});
