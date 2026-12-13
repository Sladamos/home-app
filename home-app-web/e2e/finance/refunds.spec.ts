import { Page } from '@playwright/test';
import { expect, test } from './test';

const stat = (page: Page, name: string) => page.getByTestId(`stat-${name}`);

test('one returned product lowers the expenses and can be corrected', async ({ page, budget }) => {
  await budget.open();
  await budget.startPurchase('Galeria', 'Konto');
  await budget.fillPart(0, 'Jedzenie', '50');
  await budget.fillPart(1, 'Ubiór', '200');
  await budget.save();

  await budget.operation('Galeria').click();
  await page.getByTestId('refund-goods').click();
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveText('Zaznacz, co zwracasz');
  const clothes = page.getByTestId('refund-item').filter({ hasText: 'Ubiór' });
  await clothes.getByTestId('refund-chosen').check();
  await expect(page.getByTestId('refund-sum')).toContainText('200,00');
  await clothes.getByTestId('refund-amount').fill('201');
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toContainText('Zostało 200,00');
  await clothes.getByTestId('refund-amount').fill('150');
  await page.getByTestId('to').selectOption({ label: 'Gotówka' });
  await budget.save();

  const refund = page.getByTestId('operation').filter({ hasText: 'Zwrot towaru' });
  await expect(refund).toContainText('+150,00');
  await expect(page.getByTestId('count')).toContainText('2 operacje');
  await page.getByTestId('open-operations').click();
  await stat(page, 'EXPENSE').click();
  await expect(page.getByTestId('count')).toContainText('razem 100,00');

  await refund.click();
  await page.getByTestId('edit').click();
  await clothes.getByTestId('refund-amount').fill('200');
  await budget.save();
  await expect(page.getByTestId('count')).toContainText('razem 50,00');

  await page.getByTestId('open-summary').click();
  await expect(stat(page, 'spent')).toContainText('50,00');
});

test('removing an expense takes its return along and undo brings both back', async ({
  page,
  budget,
}) => {
  await budget.open();
  await budget.startExpense('Buty', '300', 'Konto');
  await budget.save();
  await budget.operation('Buty').click();
  await page.getByTestId('refund-goods').click();
  await expect(page.getByTestId('amount')).toHaveValue('300,00');
  await budget.save();
  await expect(page.getByTestId('operation')).toHaveCount(2);

  await budget.operation('Buty').filter({ hasNotText: 'Zwrot towaru' }).click();
  await expect(page.getByTestId('refund')).toHaveCount(1);
  await expect(page.getByTestId('refund-goods')).toHaveCount(0);
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('operation')).toHaveCount(0);
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(page.getByTestId('operation')).toHaveCount(2);
});
