import { Page } from '@playwright/test';
import { expect, test } from './test';

const limitOf = (page: Page, name: string) => page.getByTestId('limit').filter({ hasText: name });

test('only chosen kinds have a limit and going over it is visible but allowed', async ({
  page,
  budget,
}) => {
  await budget.open();
  await budget.startExpense('Klocki', '250', 'Konto');
  await budget.chooseKind('Dla mnie');
  await budget.save();
  await page.getByTestId('open-summary').click();
  await expect(page.getByTestId('limits')).toHaveCount(0);

  await page.getByTestId('edit-limits').click();
  await page.getByLabel('Dla mnie', { exact: true }).fill('300');
  await page.getByLabel('Chcę, wszystkie rodzaje razem').fill('1000');
  await budget.save();
  await expect(page.getByTestId('limit')).toHaveCount(2);
  await expect(limitOf(page, 'Dla mnie')).toContainText('zostało tylko 50,00');
  await expect(limitOf(page, 'Chcę')).toContainText('zostało 750,00');

  await budget.open();
  await budget.startExpense('Gra', '100', 'Konto');
  await budget.chooseKind('Dla mnie');
  await budget.save();
  await page.getByTestId('open-summary').click();
  await expect(limitOf(page, 'Dla mnie')).toContainText('przekroczony o 50,00');

  await limitOf(page, 'Dla mnie').click();
  await expect(page.getByTestId('operation')).toHaveCount(2);
});

test('a limit is corrected, removed and not lost by accident', async ({ page, budget }) => {
  await budget.open('kinds');
  await page.getByTestId('edit-limits').click();
  await page.getByLabel('Jedzenie', { exact: true }).fill('abc');
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveCount(1);
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await page.getByLabel('Jedzenie', { exact: true }).fill('1500');
  await budget.save();
  const food = page.getByTestId('kind').filter({ hasText: 'Jedzenie' });
  await expect(food).toContainText('limit 1 500,00');
  await page.reload();
  await expect(food).toContainText('limit 1 500,00');

  await page.getByTestId('edit-limits').click();
  await page.getByLabel('Jedzenie', { exact: true }).fill('');
  await budget.save();
  await expect(food).not.toContainText('limit');
});

test('the summary shows who has not settled a debt yet', async ({ page, budget }) => {
  await budget.open('debts');
  await budget.lend('Paulina', '300', 'Gotówka');
  await page.getByTestId('open-summary').click();

  const lent = page.getByTestId('open-debts-LENT');
  await expect(lent).toContainText('300,00');
  await expect(page.getByTestId('open-debts-BORROWED')).toHaveCount(0);
  await lent.getByTestId('open-debt').click();
  await expect(page.getByRole('dialog')).toContainText('Paulina');
  await page.getByTestId('dialog-close').click();
  await lent.getByTestId('all-debts').click();
  await expect(page.getByTestId('debt')).toHaveCount(1);
});
