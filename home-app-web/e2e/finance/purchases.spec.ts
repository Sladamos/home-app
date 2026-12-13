import { expect, test } from './test';

test('a product is found in the whole history with its price, shop and return', async ({
  page,
  budget,
}) => {
  await budget.open('purchases');
  await expect(page.getByTestId('no-purchases')).toHaveText('Brak zakupów');
  await budget.open();
  await budget.startPurchase('Galeria', 'Konto');
  await budget.fillPart(0, 'Ubiór', '250');
  await page.getByTestId('part-name').first().fill('Żółte buty');
  await budget.fillPart(1, 'Jedzenie', '30');
  await budget.save();
  await budget.startExpense('Buty do biegania', '350', 'Konto');
  await budget.save();
  await budget.addIncome('Buty sprzedane', '50', 'Konto');

  await page.getByTestId('open-purchases').click();
  const purchases = page.getByTestId('purchase');
  await expect(purchases).toHaveCount(3);
  await page.getByTestId('purchase-search').fill('buty');
  await expect(purchases).toHaveCount(2);
  const sums = page.getByTestId('purchase-sums');
  await expect(sums).toContainText('2 zakupy');
  await expect(sums).toContainText('razem 600,00');
  await expect(sums).toContainText('od 250,00');

  await page.getByTestId('purchase-search').fill('zolte galeria');
  await expect(purchases).toHaveCount(1);
  await purchases.click();
  await page.getByTestId('refund-goods').click();
  await page.getByTestId('refund-chosen').first().check();
  await budget.save();
  await expect(purchases).toContainText('zwrócone');
  await expect(sums).toContainText('razem 0,00');

  await page.getByTestId('purchase-search').fill('rower');
  await expect(page.getByTestId('no-purchases')).toHaveText('Nic nie znaleziono');
  await page.getByTestId('purchase-search-clear').click();
  await expect(purchases).toHaveCount(3);
});
