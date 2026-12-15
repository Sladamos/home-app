import { expect, test } from './test';

test('an ended deposit returns with its interest and goes to the archive', async ({
  page,
  budget,
}) => {
  await budget.open('accounts');
  await budget.addAccount('Lokata', 'DEPOSIT');
  await budget.open();
  await budget.addTransfer('1000', 'Konto', 'Lokata');
  await page.getByTestId('open-accounts').click();
  const deposit = page.getByTestId('account').filter({ hasText: 'Lokata' });
  await expect(deposit.getByTestId('paid-in')).toContainText('1 000,00');
  await page.getByTestId('end-deposit').click();
  await page.getByTestId('returned').fill('1025,17');
  await expect(page.getByTestId('interest')).toHaveValue('25,17');
  await budget.save();

  await expect(page.getByTestId('archived-account')).toContainText('Lokata');
  await budget.open();
  await expect(budget.operation('Odsetki: Lokata')).toContainText('25,17');
  await expect(budget.tile('Konto')).toContainText('25,17');
});

test('accounts keep the chosen order', async ({ page, budget }) => {
  await budget.open();
  const tiles = page.locator('[data-testid^="account-"]');
  await expect(tiles).toContainText(['Konto', 'Gotówka']);
  const orderSaved = page.waitForResponse('**/api/finance/accounts/order');
  await budget.drag('Gotówka', 'Konto');
  await expect(tiles).toContainText(['Gotówka', 'Konto']);
  await orderSaved;

  await page.reload();
  await expect(tiles).toContainText(['Gotówka', 'Konto']);
});

test('an unused account is removed and a used one is archived', async ({ page, budget }) => {
  await budget.open('accounts');
  await budget.addAccount('Stare', 'CURRENT');
  const account = page.getByTestId('account').filter({ hasText: 'Stare' });
  await account.getByTestId('edit-account').click();
  await page.getByTestId('remove').click();
  await expect(account).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button').click();
  await expect(account).toHaveCount(1);

  await budget.open();
  await budget.addIncome('Zwrot', '10', 'Stare');
  await page.getByTestId('open-accounts').click();
  await account.getByTestId('edit-account').click();
  await page.getByTestId('archive').click();
  const archived = page.getByTestId('archived-account').filter({ hasText: 'Stare' });
  await expect(archived).toHaveCount(1);
  await archived.getByTestId('restore').click();
  await expect(account).toHaveCount(1);
});

test('a kind of expense is added and its name cannot repeat', async ({ page, budget }) => {
  await budget.open('kinds');
  await page.getByTestId('add-kind').click();
  await page.getByTestId('name').fill('jedzenie');
  await page.getByTestId('save').click();
  await expect(page.getByRole('dialog')).toContainText('Ta nazwa jest już zajęta');
  await page.getByTestId('name').fill('Zwierzęta');
  await budget.save();

  await page.reload();
  await expect(page.getByTestId('kind').filter({ hasText: 'Zwierzęta' })).toHaveCount(1);
});

test('the start page remembers which kinds it shows', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Obiad', '30', 'Konto');
  await budget.save();
  await expect(page.getByTestId('kind-sum')).toContainText(['Jedzenie']);
  await page.getByTestId('hero-kinds-settings').click();
  await page.getByRole('button', { name: 'Wybrane przeze mnie' }).click();
  await page.getByRole('dialog').getByText('Transport').click();
  await budget.save();

  await page.reload();
  await expect(page.getByTestId('kind-sum')).toHaveCount(1);
  await expect(page.getByTestId('kind-sum')).toContainText('Transport');
});

test('an own icon comes from a pasted picture link and a wrong link says so', async ({
  page,
  budget,
}) => {
  await budget.open('accounts');
  await page.getByTestId('add-account').click();
  await page.getByTestId('name').fill('Revolut');
  const paste = page.getByTestId('icon-paste');
  await paste.fill('kebab');
  await paste.press('Enter');
  await expect(page.getByRole('alert')).toContainText('Nie udało się odczytać');
  await paste.fill(
    'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAgAAAAICAYAAADED76LAAAAGUlEQVR4nGP4TwAwEK3gjogcCh4IBWT7AgCMbeARV1e5xgAAAABJRU5ErkJggg==',
  );
  await paste.press('Enter');
  await expect(page.getByTestId('own-icon')).toHaveAttribute('aria-pressed', 'true');
  await expect(page.getByRole('alert')).toHaveCount(0);
  await expect(paste).toHaveValue('');
  await page.getByTestId('account-type-CURRENT').click();
  await budget.save();
  await expect(
    page.getByTestId('account').filter({ hasText: 'Revolut' }).locator('img'),
  ).toHaveCount(1);
});
