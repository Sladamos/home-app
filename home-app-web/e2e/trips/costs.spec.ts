import { expect, test } from './test';

test('a stay with its price and booking shows on the stay tab', async ({ page, planner }) => {
  const trip = await planner.planTrip('Zakopane');
  await planner.open(`trip/${trip.id}`);
  await page.getByTestId('tab-stays').click();
  await expect(page.getByTestId('stays-empty')).toBeVisible();

  await page.getByTestId('add-stay').click();
  await page.getByTestId('stay-name-field').fill('Willa pod Giewontem');
  await page.getByTestId('stay-price-field').fill('840');
  await page.getByTestId('stay-booked-field').click();
  await planner.save();

  const stay = page.getByTestId('stay');
  await expect(stay).toContainText('Willa pod Giewontem');
  await expect(stay).toContainText('2 noce');
  await expect(stay).toContainText('840 zł');
  await expect(stay.getByTestId('stay-booked')).toHaveText('Zarezerwowany');
});

test('costs in euro are counted in złoty and the settlement says who paid more', async ({
  page,
  planner,
}) => {
  const trip = await planner.planTrip('Praga');
  await planner.open(`trip/${trip.id}`);
  await page.getByTestId('tab-costs').click();

  await page.getByTestId('add-cost').click();
  await page.getByTestId('cost-name-field').fill('Bilety');
  await page.getByTestId('cost-amount-field').fill('20');
  await page.getByTestId('cost-currency-field').fill('eur');
  await expect(page.getByTestId('cost-in-zloty')).toHaveText('≈ 85 zł');
  await page.getByTestId('cost-payer').first().click();
  await planner.save();

  await page.getByTestId('add-cost').click();
  await page.getByTestId('cost-name-field').fill('Pamiątki');
  await page.getByTestId('cost-amount-field').fill('15,50');
  await planner.save();

  await expect(page.getByTestId('cost-zloty')).toHaveText(['85 zł', '15,50 zł']);
  await expect(page.getByTestId('cost').nth(1)).toContainText('Jeszcze nikt');
  await expect(page.getByTestId('costs-total')).toContainText('100,50 zł');
  await expect(page.getByTestId('costs-total')).toContainText('jeszcze niezapłacone: 15,50 zł');
  await expect(page.getByTestId('paid-by-person')).toHaveText([/Ja\s*85 zł/]);
});

test('an unknown currency is told before saving', async ({ page, planner }) => {
  const trip = await planner.planTrip('Oslo');
  await planner.open(`trip/${trip.id}`);
  await page.getByTestId('tab-costs').click();

  await page.getByTestId('add-cost').click();
  await page.getByTestId('cost-name-field').fill('Prom');
  await page.getByTestId('cost-amount-field').fill('300');
  await page.getByTestId('cost-currency-field').fill('XYZ');

  await expect(planner.dialog()).toContainText('Bank nie zna tej waluty');
});
