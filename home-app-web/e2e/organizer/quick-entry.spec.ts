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

  await expect(page.getByTestId('quick-understood')).toContainText('Podaj nazwę');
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

test('a sentence reminds hours before and repeats every hour', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('jutro 18 odebrać paczkę przypomnij 3h wcześniej co godzinę');

  await (await agenda.taskOn('Odebrać paczkę', agenda.dayAfter(1))).click();
  await expect(page.getByTestId('details-reminder')).toContainText(
    'jutro o 15:00, potem co godzinę aż do zrobienia',
  );
});

test('a reminder hours before asks for the hour of the task', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('quick-text').fill('jutro odebrać paczkę przypomnij 3h wcześniej');
  await page.getByTestId('quick-save').click();

  const form = page.getByTestId('task-form');
  await expect(form).toContainText('Podaj godzinę zadania albo wybierz dni.');
  await expect(form.getByTestId('before-count')).toHaveValue('3');
  await form.getByTestId('due-time').click();
  await page.getByTestId('hour-18').click();
  await page.getByTestId('minute-00').click();
  await expect(form).not.toContainText('Podaj godzinę zadania');
  await form.getByTestId('save').click();

  await agenda.noDialog();
  await (await agenda.taskOn('Odebrać paczkę', agenda.dayAfter(1))).click();
  await expect(page.getByTestId('details-reminder')).toContainText('jutro o 15:00');
});

test('medicine every 12 hours is typed in one sentence', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('dziś leki co 12 godzin o 23:55');

  await (await agenda.taskOn('Leki', agenda.dayAfter(0))).click();
  await expect(page.getByTestId('details-due')).toContainText('23:55');
  await expect(page.getByTestId('details-recurrence')).toContainText('co 12 godzin');
});

test('eye drops every 3 hours are typed to wait out the night', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('dziś krople do oczu co 3 godziny o 23:50 nie w nocy');

  await (await agenda.taskOn('Krople do oczu', agenda.dayAfter(0))).click();
  await expect(page.getByTestId('details-recurrence')).toContainText('co 3 godziny, nie w nocy');
  await page.getByTestId('edit').click();
  await expect(page.getByTestId('quiet-at-night')).toBeChecked();
  await page.getByTestId('fixed-unit').selectOption('DAY');
  await expect(page.getByTestId('quiet-at-night')).toHaveCount(0);
});
