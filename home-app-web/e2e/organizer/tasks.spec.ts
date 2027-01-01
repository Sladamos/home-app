import { expect, test } from './test';

test('a task added in the form keeps everything that was set', async ({ page, agenda }) => {
  const day = agenda.dayAfter(3);
  await agenda.open();
  await page.getByTestId('new-task').click();
  await page.getByTestId('title').fill('Rejs');
  await agenda.pickDay('due-date', day);
  await page.getByTestId('due-time').click();
  await page.getByTestId('hour-17').click();
  await page.getByTestId('minute-45').click();
  await page.getByTestId('recurrence-FIXED').click();
  await page.getByTestId('fixed-unit').selectOption('YEAR');
  await page.getByTestId('reminder-EARLIER').click();
  await page.getByTestId('before-count').fill('1');
  await page.getByTestId('before-unit').selectOption('WEEK');
  await page.getByTestId('repeated').check();
  await page.getByTestId('repeat-count').fill('2');
  await page.getByTestId('important').check();
  await page.getByTestId('description').fill('Zabrać kurtkę');
  await page.getByTestId('save').click();
  await agenda.noDialog();

  await page.reload();
  await (await agenda.taskOn('Rejs', day)).click();
  await expect(page.getByTestId('details-due')).toContainText('17:45');
  await expect(page.getByTestId('details-recurrence')).toContainText('co rok');
  await expect(page.getByTestId('details-reminder')).toContainText(
    'co 2 dni aż do zrobienia, ważne: telefon dzwoni',
  );
  await expect(page.getByTestId('details-description')).toHaveText('Zabrać kurtkę');

  await page.getByTestId('edit').click();
  await expect(page.getByTestId('before-count')).toHaveValue('1');
  await expect(page.getByTestId('before-unit')).toHaveValue('WEEK');
  await expect(page.getByTestId('repeat-count')).toHaveValue('2');
  await expect(page.getByTestId('important')).toBeChecked();
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('task-details')).toBeVisible();
});

test('a date and an hour are typed without the pickers', async ({ page, agenda }) => {
  const day = agenda.dayAfter(3);
  const [year, month, date] = day.split('-');
  await agenda.open();
  await page.getByTestId('new-task').click();
  await page.getByTestId('title').fill('Rejs');
  await agenda.typeInto('due-date', `${date}${month}${year}`);
  await page.keyboard.press('Enter');
  await agenda.typeInto('due-time', '1807');
  await page.getByTestId('save').click();
  await agenda.noDialog();

  await (await agenda.taskOn('Rejs', day)).click();
  await expect(page.getByTestId('details-due')).toContainText('18:07');
});

test('the form says what is missing and saves nothing', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('new-task').click();
  await page.getByTestId('recurrence-AFTER_DONE').click();
  await page.getByTestId('after-done-count').fill('0');
  await page.getByTestId('save').click();

  const form = page.getByTestId('task-form');
  await expect(form).toContainText('Podaj nazwę');
  await expect(form).toContainText('Liczba od 1 do 999');
  await page.getByTestId('title').fill('Pościel');
  await page.getByTestId('after-done-count').fill('14');
  await page.getByTestId('title').press('Enter');

  await agenda.noDialog();
  await expect(await agenda.taskOn('Pościel', agenda.dayAfter(0))).toBeVisible();
});

test('a task without a date cannot repeat on a fixed date', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('new-task').click();
  await page.getByTestId('title').fill('Zamrażarka');
  await page.getByTestId('recurrence-FIXED').click();
  await page.getByTestId('due-undated').click();

  await expect(page.getByTestId('recurrence-FIXED')).toBeDisabled();
  await expect(page.getByTestId('recurrence-AFTER_DONE')).toHaveAttribute('aria-pressed', 'true');
  await expect(page.getByTestId('due-date')).toHaveCount(0);
  await expect(page.getByTestId('reminder-ON_THE_DAY')).toBeDisabled();
  await page.getByTestId('save').click();

  await agenda.noDialog();
  await agenda.undated('Zamrażarka').click();
  await expect(page.getByTestId('details-due')).toContainText('czeka na nowy termin');
});

test('an edited form asks once on every way out', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('jutro dentysta');
  await (await agenda.taskOn('Dentysta', agenda.dayAfter(1))).click();
  await page.getByTestId('edit').click();
  await expect(page.getByTestId('title')).toHaveValue('Dentysta');
  await page.keyboard.press('Escape');
  await expect(page.getByTestId('task-details')).toBeVisible();

  await page.getByTestId('edit').click();
  await page.getByTestId('title').fill('Ortodonta');
  for (let pressed = 0; pressed < 3; pressed++) {
    await page.keyboard.press('Escape');
    await expect(page.getByTestId('confirm')).toHaveCount(1);
    await page.keyboard.press('Escape');
    await expect(page.getByTestId('confirm')).toHaveCount(0);
    await expect(page.getByTestId('title')).toHaveValue('Ortodonta');
  }
  for (const wayOut of ['cancel', 'dialog-close']) {
    await page.getByTestId(wayOut).click();
    await page.getByTestId('confirm').getByRole('button', { name: 'Wróć do edycji' }).click();
    await expect(page.getByTestId('title')).toHaveValue('Ortodonta');
  }
  await page.getByTestId('cancel').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Porzuć zmiany' }).click();

  await expect(page.getByTestId('task-details')).toContainText('Dentysta');
});

test('a deleted task can be restored from the trash', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('jutro dentysta');
  await (await agenda.taskOn('Dentysta', agenda.dayAfter(1))).click();
  await page.getByTestId('remove').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Usuń' }).click();
  await expect(agenda.task('Dentysta')).toHaveCount(0);

  await page.getByTestId('open-trash').click();
  await expect(page.getByTestId('trashed-task')).toContainText('zniknie za 30 dni');
  await page.getByTestId('restore').click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.getByTestId('open-tasks').click();
  await expect(await agenda.taskOn('Dentysta', agenda.dayAfter(1))).toBeVisible();
});

test('the trash is emptied only after the question', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('kran');
  await agenda.undated('Kran').click();
  await page.getByTestId('remove').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Usuń' }).click();
  await page.getByTestId('open-trash').click();

  await page.getByTestId('empty-trash').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Anuluj' }).click();
  await expect(page.getByTestId('trashed-task')).toHaveCount(1);
  await page.getByTestId('empty-trash').click();
  await page.getByTestId('confirm').getByRole('button', { name: 'Opróżnij' }).click();

  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.reload();
  await expect(page.getByTestId('trash-empty')).toBeVisible();
});
