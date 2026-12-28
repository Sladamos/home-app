import { expect, test } from './test';

test('a one-off task is done at once, stays on its day and can be brought back', async ({
  page,
  agenda,
}) => {
  const tomorrow = agenda.dayAfter(1);
  await agenda.open();
  await agenda.add('jutro oddać książkę');
  await (await agenda.taskOn('Oddać książkę', tomorrow)).click();
  await page.getByTestId('done').click();
  await agenda.noDialog();
  await expect(await agenda.doneOn('Oddać książkę', tomorrow)).toBeVisible();
  await expect(agenda.task('Oddać książkę')).toHaveCount(0);

  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(await agenda.taskOn('Oddać książkę', tomorrow)).toBeVisible();
  await expect(page.getByTestId('done-chip')).toHaveCount(0);
});

test('a repeated task proposes its next date and moves there', async ({ page, agenda }) => {
  const today = agenda.dayAfter(0);
  await agenda.open();
  await agenda.add('zmienić pościel co 14 dni');
  await (await agenda.taskOn('Zmienić pościel', today)).click();
  await page.getByTestId('done').click();
  await expect(page.getByTestId('completion-form')).toContainText('Zrobione dziś (termin: dziś)');
  await page.getByTestId('next-ok').click();

  await agenda.noDialog();
  await expect(await agenda.doneOn('Zmienić pościel', today)).toBeVisible();
  await (await agenda.taskOn('Zmienić pościel', agenda.dayAfter(14))).click();
  await expect(page.getByTestId('details-recurrence')).toContainText('ostatnio zrobione dziś');
});

test('giving up the question leaves the task as it was', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('zmienić pościel co 14 dni');
  await (await agenda.taskOn('Zmienić pościel', agenda.dayAfter(0))).click();
  await page.getByTestId('done').click();
  await page.getByTestId('cancel').click();

  await agenda.noDialog();
  await expect(await agenda.taskOn('Zmienić pościel', agenda.dayAfter(0))).toBeVisible();
  await expect(page.getByTestId('done-chip')).toHaveCount(0);
});

test('the next date can be another one or none', async ({ page, agenda }) => {
  const chosen = agenda.dayAfter(5);
  await agenda.open();
  await agenda.add('odmrozić zamrażarkę co 3 miesiące');
  await (await agenda.taskOn('Odmrozić zamrażarkę', agenda.dayAfter(0))).click();
  await page.getByTestId('done').click();
  await page.getByTestId('next-other').click();
  await page.getByTestId('next-ok').click();
  await expect(page.getByTestId('completion-form')).toContainText('Wybierz dzień');
  await agenda.pickDay('next-date', chosen);
  await page.getByTestId('next-ok').click();
  await agenda.noDialog();

  await (await agenda.taskOn('Odmrozić zamrażarkę', chosen)).click();
  await page.getByTestId('done').click();
  await page.getByTestId('next-undated').click();
  await agenda.noDialog();
  await expect(agenda.undated('Odmrozić zamrażarkę')).toBeVisible();
});

test('the history lists what was done and only the last one can be undone', async ({
  page,
  agenda,
}) => {
  await agenda.open();
  await agenda.add('sprzątnąć klatkę codziennie');
  for (const day of [agenda.dayAfter(0), agenda.dayAfter(1)]) {
    await (await agenda.taskOn('Sprzątnąć klatkę', day)).click();
    await page.getByTestId('done').click();
    await page.getByTestId('next-ok').click();
    await agenda.noDialog();
  }
  await page.getByTestId('open-history').click();
  const items = page.getByTestId('history-item');
  await expect(items).toHaveCount(2);

  await items.last().locator('.open').click();
  await expect(page.getByTestId('completion-details')).toBeVisible();
  await expect(page.getByTestId('undo-completion')).toHaveCount(0);
  await page.getByTestId('close').click();
  await items.first().locator('.open').click();
  await page.getByTestId('undo-completion').click();
  await expect(items).toHaveCount(1);
});

test('an entry disappears from the history and the calendar and can be brought back', async ({
  page,
  agenda,
}) => {
  const today = agenda.dayAfter(0);
  await agenda.open();
  await agenda.add('zmienić pościel co 14 dni');
  await (await agenda.taskOn('Zmienić pościel', today)).click();
  await page.getByTestId('done').click();
  await page.getByTestId('next-ok').click();
  await agenda.noDialog();
  await page.getByTestId('open-history').click();
  const entry = page.getByTestId('history-item').filter({ hasText: 'Zmienić pościel' });

  await entry.getByTestId('forget').click();
  await expect(entry).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(entry).toBeVisible();

  await entry.locator('.open').click();
  await page.getByTestId('forget-completion').click();
  await agenda.noDialog();
  await expect(entry).toHaveCount(0);

  await page.getByTestId('open-tasks').click();
  await expect(await agenda.doneOn('Zmienić pościel', today)).toHaveCount(0);
  await (await agenda.taskOn('Zmienić pościel', agenda.dayAfter(14))).click();
  await expect(page.getByTestId('details-recurrence')).toContainText('ostatnio zrobione dziś');
});

test('the whole history can be cleared, an old one only when there is any', async ({
  page,
  agenda,
}) => {
  await agenda.open();
  await agenda.add('jutro oddać książkę');
  await (await agenda.taskOn('Oddać książkę', agenda.dayAfter(1))).click();
  await page.getByTestId('done').click();
  await agenda.noDialog();
  await page.getByTestId('open-history').click();

  await page.getByTestId('clear-history').click();
  await expect(page.getByTestId('period-YEAR')).toHaveAttribute('aria-pressed', 'true');
  await expect(page.getByTestId('to-clear')).toHaveText('Nie ma takich wpisów.');
  await expect(page.getByTestId('clear')).toBeDisabled();

  await page.getByTestId('period-ALL').click();
  await expect(page.getByTestId('to-clear')).toContainText('Zniknie 1 wpis.');
  await page.getByTestId('clear').click();
  await agenda.noDialog();
  await expect(page.getByTestId('history-empty')).toBeVisible();
  await expect(page.getByTestId('clear-history')).toHaveCount(0);
});

test('medicine every 12 hours comes back the same evening', async ({ page, agenda }) => {
  const today = agenda.dayAfter(0);
  await agenda.open();
  await page.getByTestId('new-task').click();
  await page.getByTestId('title').fill('Leki');
  await page.getByTestId('recurrence-FIXED').click();
  await page.getByTestId('fixed-count').fill('12');
  await page.getByTestId('fixed-unit').selectOption('HOUR');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('task-form')).toContainText('Podaj godzinę zadania');
  await page.getByTestId('due-time').click();
  await page.getByTestId('hour-08').click();
  await page.getByTestId('minute-00').click();
  await page.getByTestId('save').click();
  await agenda.noDialog();

  await (await agenda.taskOn('Leki', today)).click();
  await expect(page.getByTestId('details-recurrence')).toContainText('co 12 godzin');
  await page.getByTestId('done').click();
  await page.getByTestId('next-ok').click();

  await agenda.noDialog();
  await (await agenda.taskOn('Leki', today)).click();
  await expect(page.getByTestId('details-due')).toContainText('20:00');
});
