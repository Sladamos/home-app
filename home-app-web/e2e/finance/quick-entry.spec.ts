import { Page } from '@playwright/test';
import { expect, test } from './test';

async function write(page: Page, text: string): Promise<void> {
  await page.getByTestId('quick-text').fill(text);
}

async function saveQuick(page: Page): Promise<void> {
  await page.getByTestId('quick-save').click();
  await expect(page.getByTestId('quick-text')).toHaveValue('');
}

async function addTemplate(page: Page, title: string, amount: string): Promise<void> {
  await page.getByTestId('add-template').click();
  await page.getByTestId('title').fill(title);
  await page.getByTestId('amount').fill(amount);
  await page.getByTestId('kind-select').selectOption({ label: 'Jedzenie' });
}

test('an expense typed as one sentence is filled in and saved with Enter', async ({
  page,
  budget,
}) => {
  await budget.open();
  await write(page, 'lidl 80 jedzenie gotówką');
  await expect(page.getByTestId('quick-amount')).toHaveValue('80');
  await expect(page.getByTestId('quick-shop')).toHaveValue('Lidl');
  await expect(page.getByTestId('quick-kind')).toContainText('Jedzenie');
  await expect(page.getByTestId('quick-purpose-MUST')).toHaveAttribute('aria-pressed', 'true');

  await page.getByTestId('quick-text').press('Enter');

  await expect(page.getByTestId('quick-text')).toHaveValue('');
  await expect(page.getByTestId('quick-text')).toBeFocused();
  const saved = budget.operation('Lidl');
  await expect(saved).toContainText('80,00');
  await expect(saved).toContainText('Gotówka');
});

test('amounts joined with a plus are added up in the sentence and in the fields', async ({
  page,
  budget,
}) => {
  await budget.open();
  await write(page, 'lidl 7+8+12.50+3,20 jedzenie');
  await expect(page.getByTestId('quick-amount')).toHaveValue('30,70');
  await page.getByTestId('quick-amount').fill('10+5,50');
  await page.getByTestId('quick-amount').blur();
  await expect(page.getByTestId('quick-amount')).toHaveValue('15,50');
  await saveQuick(page);
  await expect(budget.operation('Lidl')).toContainText('15,50');

  await budget.startExpense('Obiad', '20+4,50', 'Konto');
  await budget.save();
  await expect(budget.operation('Obiad')).toContainText('24,50');
});

test('what was not understood is asked for and then remembered', async ({ page, budget }) => {
  await budget.open();
  await write(page, 'drobiazg od babci');
  await page.getByTestId('quick-save').click();
  await expect(page.getByTestId('quick-entry').getByRole('alert')).toHaveCount(3);
  await page.getByTestId('quick-amount').fill('25');
  await page.getByTestId('quick-kind').selectOption({ label: 'Jedzenie' });
  await page.getByTestId('quick-purpose-WANT').click();
  await saveQuick(page);
  await expect(budget.operation('drobiazg od babci')).toContainText('25,00');

  await write(page, 'Drobiazg od babci 30');
  await expect(page.getByTestId('quick-purpose-WANT')).toHaveAttribute('aria-pressed', 'true');
  await saveQuick(page);
  await expect(page.getByTestId('operation')).toHaveCount(2);
});

test('typed text stays on other pages and is dropped only after asking', async ({
  page,
  budget,
}) => {
  await budget.open();
  await write(page, 'kino 40');
  await page.getByTestId('quick-title').fill('Kino z Olą');
  await page.getByTestId('open-debts').click();
  await page.getByTestId('open-operations').click();
  await expect(page.getByTestId('quick-text')).toHaveValue('kino 40');
  await expect(page.getByTestId('quick-title')).toHaveValue('Kino z Olą');

  await page.getByTestId('quick-cancel').click();
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('quick-text')).toHaveValue('kino 40');
  await page.getByTestId('quick-cancel').click();
  await page.getByRole('button', { name: 'Porzuć zmiany' }).click();
  await expect(page.getByTestId('quick-text')).toHaveValue('');
  await expect(page.getByTestId('operation')).toHaveCount(0);
});

test('a refresh asks before losing the typed text', async ({ page, budget }) => {
  await budget.open();
  await write(page, 'kino 40');
  await page.getByTestId('open-debts').click();
  const asked = page.waitForEvent('dialog');
  const reloaded = page.reload();
  const dialog = await asked;
  expect(dialog.type()).toBe('beforeunload');
  await dialog.accept();
  await reloaded;
});

test('an expense becomes a template that fills in the next one', async ({ page, budget }) => {
  await budget.open();
  await budget.startExpense('Obiad w pracy', '28', 'Gotówka');
  await budget.save();
  await budget.operation('Obiad w pracy').click();
  await page.getByTestId('save-as-template').click();
  await expect(page.getByTestId('title')).toHaveValue('Obiad w pracy');
  await budget.save();

  await page.getByTestId('template').filter({ hasText: 'Obiad w pracy' }).click();
  await expect(page.getByTestId('quick-amount')).toHaveValue('28,00');
  await page.getByTestId('quick-amount').fill('31');
  await saveQuick(page);

  await expect(budget.operation('Obiad w pracy')).toHaveCount(2);
  await expect(budget.operation('Obiad w pracy').filter({ hasText: '31,00' })).toContainText(
    'Gotówka',
  );
  await expect(page.getByTestId('template')).toContainText('28,00');
});

test('a template does not replace corrected fields without asking', async ({ page, budget }) => {
  await budget.open('templates');
  await addTemplate(page, 'Kebab', '32');
  await budget.save();
  await page.getByTestId('open-operations').click();
  await write(page, 'kebab 40');
  await page.getByTestId('quick-shop').fill('U Alego');
  await page.getByTestId('template').click();
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await expect(page.getByTestId('quick-shop')).toHaveValue('U Alego');
  await page.getByTestId('template').click();
  await page.getByRole('button', { name: 'Porzuć zmiany' }).click();
  await expect(page.getByTestId('quick-amount')).toHaveValue('40');
  await expect(page.getByTestId('quick-shop')).toHaveValue('');
  await page.getByTestId('quick-cancel').click();
  await page.getByRole('button', { name: 'Porzuć zmiany' }).click();
  await expect(page.getByTestId('quick-text')).toHaveValue('');
});

test('must or want can be written in the sentence', async ({ page, budget }) => {
  await budget.open();
  await write(page, 'lidl 80 jedzenie chcę');

  await expect(page.getByTestId('quick-purpose-WANT')).toHaveAttribute('aria-pressed', 'true');
  await expect(page.getByTestId('quick-title')).toHaveValue('');
});

test('a template is suggested while typing and keeps what was written', async ({
  page,
  budget,
}) => {
  await budget.open('templates');
  await addTemplate(page, 'Kebab', '32');
  await budget.save();
  await addTemplate(page, 'Obiad w pracy', '28');
  await budget.save();
  await page.getByTestId('open-operations').click();
  await write(page, 'keb 35 chcę');
  await expect(page.getByTestId('template')).toHaveCount(1);

  await page.getByTestId('quick-text').press('Tab');

  await expect(page.getByTestId('quick-text')).toHaveValue('Kebab');
  await expect(page.getByTestId('quick-amount')).toHaveValue('35');
  await expect(page.getByTestId('quick-purpose-WANT')).toHaveAttribute('aria-pressed', 'true');
  await page.getByTestId('quick-text').press('Enter');
  await expect(budget.operation('Kebab')).toContainText('35,00');
  await expect(page.getByTestId('template')).toHaveCount(2);
});

test('only the most used of many templates are shown until all are asked for', async ({
  page,
  budget,
  request,
}) => {
  for (let index = 10; index < 40; index++) {
    const added = await request.put(`/api/finance/expense-templates/${crypto.randomUUID()}`, {
      data: {
        title: `Szablon ${index}`,
        amount: 1000,
        accountId: '00000000-0000-4000-8000-000000000002',
        kindId: '00000000-0000-4000-8000-000000000101',
        purpose: 'MUST',
      },
    });
    expect(added.ok()).toBe(true);
  }
  await budget.open();
  await expect(page.getByTestId('template')).toHaveCount(6);

  await page.getByTestId('all-templates').click();
  await expect(page.getByTestId('template')).toHaveCount(30);
  await page.getByTestId('all-templates').click();
  await expect(page.getByTestId('template')).toHaveCount(6);

  await write(page, 'szablon 37');
  await expect(page.getByTestId('all-templates')).toHaveCount(0);
});

test('a template is changed, removed and brought back', async ({ page, budget }) => {
  await budget.open('templates');
  await expect(page.getByTestId('no-templates')).toBeVisible();
  await page.getByTestId('add-template').click();
  await page.getByTestId('save').click();
  await expect(page.getByRole('alert')).toHaveCount(4);
  await page.getByTestId('cancel').click();
  await addTemplate(page, 'Kebab', '32');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await budget.save();

  const kebab = page.getByTestId('template-row').filter({ hasText: 'Kebab' });
  await kebab.getByTestId('edit-template').click();
  await page.getByTestId('amount').fill('35');
  await budget.save();
  await expect(kebab).toContainText('35,00');

  await kebab.getByTestId('edit-template').click();
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('no-templates')).toBeVisible();
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(kebab).toBeVisible();
});

test('a template of an archived account asks for another one', async ({ page, budget }) => {
  await budget.open('accounts');
  await budget.addAccount('Skarbonka', 'CURRENT');
  await page.getByTestId('open-templates').click();
  await addTemplate(page, 'Kebab', '32');
  await page.getByTestId('from').selectOption({ label: 'Skarbonka' });
  await budget.save();
  await page.getByTestId('open-accounts').click();
  await page
    .getByTestId('account')
    .filter({ hasText: 'Skarbonka' })
    .getByTestId('edit-account')
    .click();
  await page.getByTestId('archive').click();
  await expect(page.getByRole('dialog')).toHaveCount(0);

  await page.getByTestId('open-operations').click();
  await page.getByTestId('template').click();
  await page.getByTestId('quick-save').click();
  await expect(page.getByTestId('quick-entry').getByRole('alert')).toHaveCount(1);
  await page.getByTestId('quick-from').selectOption({ label: 'Konto' });
  await saveQuick(page);
  await expect(budget.operation('Kebab')).toContainText('Konto');
});

test('templates can be reached on a phone', async ({ page, budget }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await budget.open();
  await page.getByRole('toolbar', { name: 'Finanse' }).getByText('Szablony').click();
  await expect(page.getByTestId('no-templates')).toBeVisible();
});

test('several expenses split by semicolons share the written day and join by account', async ({
  page,
  budget,
}) => {
  const firstOfMonth = new Date();
  firstOfMonth.setDate(1);
  const typedDay = `1.${firstOfMonth.getMonth() + 1}`;
  const shownDay = new Intl.DateTimeFormat('pl-PL', { day: 'numeric', month: 'short' }).format(
    firstOfMonth,
  );
  const sentence = `lidl 80 jedzenie gotówka ${typedDay}; lidl 20 konto wycieczki; lidl 30 konto zakupy kondomy`;
  await budget.open();
  await write(page, sentence);
  const items = page.getByTestId('quick-item');
  await expect(items).toHaveCount(2);
  await expect(items.nth(0)).toContainText(`Gotówka · ${shownDay}`);
  await expect(items.nth(1)).toContainText(`Konto · ${shownDay}`);
  await expect(items.nth(1).getByTestId('quick-item-parts')).toContainText('Kondomy 30,00 zł');
  await expect(page.getByTestId('quick-save')).toHaveText('Zapisz 2 wydatki');

  await write(page, 'lidl 80 jedzenie gotówka; mleko konto; kino 20 karta');
  await expect(page.getByTestId('quick-many-to-fix')).toBeVisible();
  await expect(items.nth(1)).toContainText('Brak kwoty');
  await expect(page.getByTestId('quick-save')).toBeDisabled();
  await items.nth(1).getByTestId('quick-item-remove').click();
  await expect(page.getByTestId('quick-save')).toBeEnabled();

  await write(page, sentence);
  await saveQuick(page);
  await expect(page.getByTestId('operation')).toHaveCount(2);
  const joined = page.getByTestId('operation').filter({ hasText: 'Konto' });
  await expect(joined).toContainText('50,00');
  await page.getByRole('button', { name: 'Cofnij' }).click();
  await expect(page.getByTestId('operation')).toHaveCount(0);
});
