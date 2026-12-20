import { expect, test } from './test';

test.beforeEach(async ({ agenda }) => {
  await agenda.open('checklists');
});

test('a list is added, written and stays after a reload', async ({ page, agenda }) => {
  await expect(page.getByTestId('no-checklists')).toContainText('Nie masz jeszcze żadnej listy');
  await page.getByTestId('new-checklist').click();
  await expect(page.getByLabel('Nazwa')).toBeFocused();
  await page.keyboard.type('Zakupy');
  await page.getByTestId('save').click();

  const shopping = agenda.checklist('Zakupy');
  await expect(shopping.getByTestId('add-item')).toBeFocused();
  for (const item of ['Mleko', 'Chleb', 'Jajka']) {
    await page.keyboard.type(item);
    await page.keyboard.press('Enter');
  }
  await expect(shopping.getByTestId('waiting-item')).toHaveText(['Mleko', 'Chleb', 'Jajka']);

  await shopping.getByRole('checkbox', { name: 'Chleb' }).click();
  await expect(shopping.getByTestId('waiting-item')).toHaveText(['Mleko', 'Jajka']);
  await expect(shopping.getByTestId('checked-item')).toHaveText(['Chleb']);
  await expect(shopping.getByTestId('progress')).toHaveText('1 z 3');

  await page.reload();
  await expect(shopping.getByTestId('waiting-item')).toHaveText(['Mleko', 'Jajka']);
  await shopping.getByRole('checkbox', { name: 'Chleb' }).click();
  await expect(shopping.getByTestId('waiting-item')).toHaveText(['Mleko', 'Chleb', 'Jajka']);
  await expect(page.getByTestId('open-checklists')).toContainText('1');
});

test('several pasted lines become several items', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy');
  const field = agenda.checklist('Zakupy').getByTestId('add-item');
  await field.evaluate((input) => {
    const clipboardData = new DataTransfer();
    clipboardData.setData('text', '- Mleko\n- Chleb\n\n- Jajka');
    input.dispatchEvent(
      new ClipboardEvent('paste', { clipboardData, bubbles: true, cancelable: true }),
    );
  });

  const items = agenda.checklist('Zakupy').getByTestId('waiting-item');
  await expect(items).toHaveText(['Mleko', 'Chleb', 'Jajka']);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(items).toHaveCount(0);
});

test('an item is changed, given up, removed and brought back to its place', async ({
  page,
  agenda,
}) => {
  await agenda.addChecklist('Zakupy', 'Mleko', 'Chleb', 'Jajka');
  const items = agenda.checklist('Zakupy').getByTestId('waiting-item');

  await items.filter({ hasText: 'Mleko' }).getByTestId('item-text').click();
  await expect(page.getByTestId('item-field')).toBeFocused();
  await page.keyboard.type(' 2%');
  await page.keyboard.press('Enter');
  await expect(items).toHaveText(['Mleko 2%', 'Chleb', 'Jajka']);

  await items.filter({ hasText: 'Chleb' }).getByTestId('item-text').click();
  await expect(page.getByTestId('item-field')).toBeFocused();
  await page.keyboard.type(' żytni');
  await page.keyboard.press('Escape');
  await expect(items).toHaveText(['Mleko 2%', 'Chleb', 'Jajka']);

  await items.filter({ hasText: 'Chleb' }).hover();
  await items.filter({ hasText: 'Chleb' }).getByTestId('remove-item').click();
  await expect(items).toHaveText(['Mleko 2%', 'Jajka']);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(items).toHaveText(['Mleko 2%', 'Chleb', 'Jajka']);
});

test('text left in the field is kept when the page is left', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy');
  await agenda.checklist('Zakupy').getByTestId('add-item').fill('Masło');
  await page.getByTestId('open-history').click();
  await page.getByTestId('open-checklists').click();

  await expect(agenda.checklist('Zakupy').getByTestId('waiting-item')).toHaveText(['Masło']);
});

test('items are put in order by dragging and the order is kept', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy', 'Mleko', 'Chleb', 'Jajka');
  const items = agenda.checklist('Zakupy').getByTestId('waiting-item');

  await items.filter({ hasText: 'Jajka' }).dragTo(items.filter({ hasText: 'Mleko' }));

  await expect(items).toHaveText(['Jajka', 'Mleko', 'Chleb']);
  await page.reload();
  await expect(items).toHaveText(['Jajka', 'Mleko', 'Chleb']);
});

test('a reusable list starts over and its ticks can come back', async ({ page, agenda }) => {
  await page.getByTestId('new-checklist').click();
  await page.getByLabel('Nazwa').fill('Na basen');
  await page.getByTestId('kind-REUSABLE').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('checklist-form')).toHaveCount(0);
  await agenda.addItems('Na basen', 'Klapki', 'Ręcznik');
  const pool = agenda.checklist('Na basen');
  await expect(pool.getByTestId('restart')).toHaveCount(0);
  await pool.getByRole('checkbox', { name: 'Klapki' }).click();
  await pool.getByRole('checkbox', { name: 'Ręcznik' }).click();

  await pool.getByTestId('restart').click();
  await expect(pool.getByTestId('waiting-item')).toHaveText(['Klapki', 'Ręcznik']);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(pool.getByTestId('checked-item')).toHaveText(['Klapki', 'Ręcznik']);

  await pool.getByTestId('checklist-menu').click();
  await page.getByTestId('make-one-time').click();
  const copy = agenda.checklist('Na basen').first();
  await expect(copy.getByTestId('waiting-item')).toHaveText(['Klapki', 'Ręcznik']);
  await expect(agenda.checklist('Na basen')).toHaveCount(2);
});

test('a finished list goes to the archive and comes back', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy', 'Mleko');
  const shopping = agenda.checklist('Zakupy');
  await expect(shopping.getByTestId('archive')).toHaveCount(0);
  await shopping.getByRole('checkbox', { name: 'Mleko' }).click();
  await shopping.getByTestId('archive').click();
  await expect(shopping).toHaveCount(0);

  await page.getByTestId('open-checklistArchive').click();
  const archived = page.getByTestId('archived-checklist');
  await archived
    .getByRole('button', { name: /Zakupy/ })
    .first()
    .click();
  await expect(archived).toContainText('Mleko');
  await archived.getByTestId('unarchive').click();
  await expect(page.getByTestId('archive-empty')).toBeVisible();

  await page.getByTestId('open-checklists').click();
  await expect(shopping.getByTestId('checked-item')).toHaveText(['Mleko']);
});

test('a list removed by mistake comes back from the trash', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy', 'Mleko');
  await agenda.checklist('Zakupy').getByTestId('checklist-menu').click();
  await page.getByTestId('remove-checklist').click();
  await expect(page.getByTestId('no-checklists')).toBeVisible();

  await page.getByTestId('open-trash').click();
  await page.getByTestId('trashed-checklist').getByTestId('restore').click();
  await page.getByTestId('open-checklists').click();
  await expect(agenda.checklist('Zakupy').getByTestId('waiting-item')).toHaveText(['Mleko']);
});

test('a changed form asks before it is closed', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy');
  await agenda.checklist('Zakupy').getByTestId('checklist-menu').click();
  await page.getByTestId('edit-checklist').click();
  await page.getByLabel('Nazwa').fill('Zakupy na święta');
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('confirm')).toBeVisible();
  await page.getByRole('button', { name: 'Wróć do edycji' }).click();
  await page.getByTestId('save').click();

  await expect(agenda.checklist('Zakupy na święta')).toBeVisible();
});

test('a list is found by its item', async ({ page, agenda }) => {
  await agenda.addChecklist('Zakupy', 'Żarówki');
  await agenda.addChecklist('Dokumenty', 'Umowa');
  await page.getByTestId('search').fill('zarowk');

  await expect(agenda.checklist('Zakupy')).toBeVisible();
  await expect(agenda.checklist('Dokumenty')).toHaveCount(0);
  await page.getByTestId('search').fill('nic takiego');
  await expect(page.getByTestId('no-checklists')).toContainText('nic takiego');
});
