import { expect, test } from './test';

test('an operation is changed, removed and brought back', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Kino', '40', 'Konto');
  await budget.chooseKind('Rozrywka');
  await budget.save();

  await budget.operation('Kino').click();
  await page.getByTestId('edit').click();
  await page.getByTestId('amount').fill('45,50');
  await budget.save();
  await page.reload();
  await expect(budget.operation('Kino')).toContainText('45,50');

  await budget.operation('Kino').click();
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('operation')).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button').click();
  await expect(budget.operation('Kino')).toContainText('Rozrywka');
  await page.reload();
  await expect(budget.operation('Kino')).toContainText('45,50');
});

test('a form that could not be saved stays open with its data', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Kino', '40', 'Konto');
  await page.route('**/api/finance/operations/*', (route) => route.abort());
  await page.getByTestId('save').click();

  await expect(page.getByTestId('toast')).toContainText('Brak połączenia');
  await expect(page.getByTestId('title')).toHaveValue('Kino');

  await page.unroute('**/api/finance/operations/*');
  await budget.save();
  await expect(page.getByTestId('operation')).toHaveCount(1);
});

test('leaving a changed form asks first', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Kino', '40', 'Konto');
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('confirm')).toBeVisible();
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('title')).toHaveValue('Kino');

  await page.getByTestId('dialog-close').click();
  await page.getByRole('button', { name: 'Porzuć zmiany' }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(page.getByTestId('operation')).toHaveCount(0);
});

test('a failed start can be repeated', async ({ page, budget }) => {
  await page.route('**/api/finance/operations', (route) => route.abort());
  await budget.open();
  await expect(page.getByTestId('load-failed')).toBeVisible();

  await page.unroute('**/api/finance/operations');
  await page.getByTestId('retry').click();
  await expect(page.getByTestId('hero')).toBeVisible();
});

test('two rides of one day are joined by dragging one onto the other and can be split back', async ({
  page,
  budget,
}) => {
  await budget.open();
  await budget.startExpense('Transport Elbląg', '10', 'Gotówka');
  await budget.chooseKind('Transport');
  await budget.save();
  await budget.startExpense('Powrót', '12', 'Gotówka');
  await budget.chooseKind('Transport');
  await budget.save();
  await budget.startExpense('Obiad', '30', 'Konto');
  await budget.save();

  await budget.operation('Powrót').dragTo(budget.operation('Obiad'));
  await expect(page.getByTestId('operation')).toHaveCount(3);

  await budget.operation('Powrót').dragTo(budget.operation('Transport Elbląg'));
  await expect(page.getByTestId('operation')).toHaveCount(2);
  await expect(budget.operation('Transport Elbląg')).toContainText('22,00');
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(page.getByTestId('operation')).toHaveCount(3);
  await expect(budget.operation('Transport Elbląg')).toContainText('10,00');
  await expect(budget.operation('Powrót')).toContainText('12,00');
});

test('each day shows what was spent from every account', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Obiad', '20', 'Gotówka');
  await budget.save();
  await budget.startExpense('Lidl', '50', 'Konto');
  await budget.save();
  await budget.addIncome('Wypłata', '5000', 'Konto');

  const spent = page.getByTestId('day-spent').first();
  await expect(spent).toContainText('Gotówka');
  await expect(spent).toContainText('−20,00 zł');
  await expect(spent).toContainText('−50,00 zł');
  await expect(spent).toContainText('razem −70,00 zł');

  await page.getByTestId('filter-account').selectOption({ label: 'Gotówka' });
  await expect(spent).toContainText('−20,00 zł');
  await expect(spent).not.toContainText('Konto');
});

test('an operation can be dated in the future', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Słuchawki', '404', 'Konto');
  await page.getByTestId('date').click();
  await page.getByRole('button', { name: 'Następny miesiąc' }).click();

  await expect(page.locator('.cal-day:disabled')).toHaveCount(0);
  await page.locator('.cal-day').first().click();
  await budget.save();
  await expect(page.getByTestId('operation')).toHaveCount(0);
  await page.getByTestId('next-period').click();
  await expect(budget.operation('Słuchawki')).toBeVisible();
  await expect(page.getByTestId('next-period')).toBeDisabled();
});
