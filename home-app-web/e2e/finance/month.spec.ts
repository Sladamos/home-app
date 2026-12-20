import { expect, test } from './test';

test('a whole month is counted as in the specification and stays after a reload', async ({
  page,
  budget,
}) => {
  test.slow();
  await budget.open('accounts');
  await page.getByTestId('edit-account').first().click();
  await page.getByTestId('name').fill('Millennium');
  await budget.save();
  await budget.addAccount('PKO osobiste', 'CURRENT');
  await budget.addAccount('PKO mieszkaniowe', 'SAVINGS');
  await budget.addAccount('Lokata', 'DEPOSIT');
  await budget.addAccount('Obligacje', 'INVESTMENT');
  await budget.open();
  await budget.addIncome('Wypłata', '10000', 'Millennium');
  await budget.addIncome('Powrót lokaty', '1025,17', 'Millennium');
  await budget.addIncome('Od babci', '500', 'Gotówka');
  await budget.addTransfer('2000', 'Millennium', 'PKO mieszkaniowe');
  await budget.addTransfer('1000', 'Millennium', 'PKO osobiste');
  await budget.addTransfer('1000', 'Millennium', 'Obligacje');
  await budget.addTransfer('300', 'Gotówka', 'Millennium');
  await budget.addTransfer('1000', 'Millennium', 'Lokata');
  await budget.addTransfer('100', 'PKO osobiste', 'Gotówka');
  await budget.startExpense('Czynsz', '3000', 'Millennium');
  await budget.chooseKind('Opłaty');
  await budget.save();
  await budget.startPurchase('Kaufland', 'Millennium');
  await budget.fillPart(0, 'Jedzenie', '20');
  await budget.fillPart(1, 'Dla mnie', '10');
  await expect(page.getByTestId('parts-sum')).toContainText('30,00');
  await budget.save();
  await budget.startPurchase('Duże zakupy', 'PKO osobiste');
  await page.getByTestId('part-add').click();
  await budget.fillPart(0, 'Jedzenie', '200');
  await budget.fillPart(1, 'Dla mnie', '200');
  await budget.fillPart(2, 'Zakupy', '100');
  await budget.save();

  await page.getByTestId('open-debts').click();
  await budget.lend('Paulina', '300', 'Gotówka');
  await budget.debt('Paulina').getByTestId('settle').click();
  await page.getByTestId('amount').fill('200');
  await budget.save();
  await budget.debt('Paulina').getByTestId('settle').click();
  await budget.press('settle-EXPENSE');
  await budget.chooseKind('Rozrywka');
  await page.getByTestId('title').fill('pizza');
  await budget.save();
  await budget.open();

  await expect(page.getByTestId('operation')).toHaveCount(15);
  await expect(budget.tile('Millennium')).toContainText('3 295,17');
  await expect(budget.tile('PKO osobiste')).toContainText('400,00');
  await expect(budget.tile('Gotówka')).toContainText('200,00');
  await expect(budget.tile('PKO mieszkaniowe')).toContainText('2 000,00');
  await expect(budget.tile('Lokata')).toHaveCount(0);
  await page.getByTestId('filter-account').selectOption({ label: 'Lokata' });
  await expect(page.getByTestId('operation')).toHaveCount(1);
  await page.getByTestId('filter-account').selectOption({ index: 0 });
  await expect(budget.tile('Obligacje')).toContainText('1 000,00');
  await page.getByTestId('open-summary').click();
  await expect(page.getByTestId('stat-income')).toContainText('11 525,17');
  await expect(page.getByTestId('stat-spent')).toContainText('3 630,00');
  await expect(page.getByTestId('stat-saved')).toContainText('4 000,00');
  await expect(page.getByTestId('stat-left')).toContainText('3 895,17');
  const poolsOf = (account: string) =>
    page.getByTestId('account-pools').filter({ hasText: account }).getByTestId('pool-total');
  await expect(poolsOf('Millennium')).toContainText('3 295,17');
  await expect(poolsOf('PKO osobiste')).toContainText('400,00');
  await expect(poolsOf('Gotówka')).toContainText('200,00');
  await expect(page.getByTestId('all-pools').getByTestId('pool-total')).toContainText('3 895,17');
});

test('a range of days is typed with the keyboard', async ({ page, budget }) => {
  await budget.open();
  await page.getByTestId('period').click();
  const panel = page.getByTestId('period-panel');
  await page.getByTestId('unit-RANGE').click();
  for (const [field, day] of [
    ['range-from', '05.01.2026'],
    ['range-to', '25022026'],
  ]) {
    await panel.getByTestId(field).click();
    await expect(panel.locator(`input[data-testid='${field}']`)).toBeFocused();
    await page.keyboard.type(day);
    await page.keyboard.press('Enter');
  }
  await expect(panel.getByTestId('range-from')).toContainText('5 sty 2026');
  await expect(panel.getByTestId('range-to')).toContainText('25 lut 2026');
  await page.getByTestId('range-show').click();

  await expect(page.getByTestId('period')).toContainText('2026');
  await expect(panel).toHaveCount(0);
});
