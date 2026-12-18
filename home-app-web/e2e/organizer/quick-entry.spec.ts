import { expect, test } from './test';

test('a sentence becomes a task on its day', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('quick-text').fill('jutro 18 odebrać paczkę');
  await expect(page.getByTestId('quick-understood')).toContainText('Odebrać paczkę');
  await expect(page.getByTestId('quick-understood')).toContainText('jutro, 18:00');
  await page.getByTestId('quick-text').press('Enter');

  await expect(page.getByTestId('toast')).toContainText('Dodano: Odebrać paczkę (jutro, 18:00)');
  const chip = await agenda.taskOn('Odebrać paczkę', agenda.dayAfter(1));
  await expect(chip).toContainText('18:00');
  await page.reload();
  await expect(await agenda.taskOn('Odebrać paczkę', agenda.dayAfter(1))).toBeVisible();
});

test('a task without a date waits next to the calendar, and adding can be undone', async ({
  page,
  agenda,
}) => {
  await agenda.open();
  await agenda.add('oddać książkę');
  await expect(agenda.undated('Oddać książkę')).toBeVisible();
  await expect(page.getByTestId('stat-undated')).toContainText('1');

  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();

  await expect(agenda.undated('Oddać książkę')).toHaveCount(0);
});

test('a sentence with only a date says what is missing', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('quick-text').fill('jutro');
  await page.getByTestId('quick-save').click();

  await expect(page.getByTestId('quick-understood')).toContainText('Podaj, co trzeba zrobić');
  await expect(page.getByTestId('quick-text')).toHaveValue('jutro');
});

test('escape asks once before a written sentence is lost', async ({ page, agenda }) => {
  await agenda.open();
  const line = page.getByTestId('quick-text');
  await line.fill('jutro dentysta');
  await line.press('Escape');
  await expect(page.getByTestId('confirm')).toHaveCount(1);

  await page.keyboard.press('Escape');
  await expect(page.getByTestId('confirm')).toHaveCount(0);
  await expect(line).toHaveValue('jutro dentysta');

  await page.getByTestId('quick-cancel').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Porzuć zmiany' }).click();
  await expect(line).toHaveValue('');
});

test('the form takes over what was already written', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('quick-text').fill('jutro 10:30 dentysta');
  await page.getByTestId('new-task').click();

  await expect(page.getByTestId('title')).toHaveValue('Dentysta');
  await expect(page.getByTestId('due-time')).toContainText('10:30');
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('confirm')).toBeVisible();
  await page.keyboard.press('Escape');
  await page.getByTestId('save').click();

  await agenda.noDialog();
  await expect(await agenda.taskOn('Dentysta', agenda.dayAfter(1))).toBeVisible();
});
