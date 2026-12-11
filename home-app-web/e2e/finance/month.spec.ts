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
  await page.getByTestId('part-kind').selectOption({ label: 'Opłaty' });
  await budget.save();
  await budget.startExpense('Kaufland', '30', 'Millennium');
  await page.getByTestId('part-add').click();
  await budget.fillPart(0, 'Jedzenie', '20');
  await budget.fillPart(1, 'Dla mnie', '');
  await budget.save();
  await budget.startExpense('Duże zakupy', '500', 'PKO osobiste');
  await page.getByTestId('part-add').click();
  await page.getByTestId('part-add').click();
  await budget.fillPart(0, 'Jedzenie', '200');
  await budget.fillPart(1, 'Dla mnie', '200');
  await budget.fillPart(2, 'Zakupy', '100');
  await budget.save();

  await page.reload();

  await expect(page.getByTestId('operation')).toHaveCount(12);
  await expect(budget.tile('Millennium')).toContainText('3 295,17');
  await expect(budget.tile('PKO osobiste')).toContainText('400,00');
  await expect(budget.tile('Gotówka')).toContainText('300,00');
  await expect(budget.tile('PKO mieszkaniowe')).toContainText('2 000,00');
  await expect(budget.tile('Lokata')).toContainText('1 000,00');
  await expect(budget.tile('Obligacje')).toContainText('1 000,00');
  await page.getByTestId('open-summary').click();
  await expect(page.getByTestId('stat-income')).toContainText('11 525,17');
  await expect(page.getByTestId('stat-spent')).toContainText('3 530,00');
  await expect(page.getByTestId('stat-saved')).toContainText('4 000,00');
  await expect(page.getByTestId('stat-left')).toContainText('3 995,17');
});
