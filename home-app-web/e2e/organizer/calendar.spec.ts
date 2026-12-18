import { expect, test } from './test';

test('an overdue task is listed under the calendar until it is done', async ({ page, agenda }) => {
  const past = agenda.dayAfter(-40);
  await agenda.open();
  await agenda.addOn('odebrać kurtkę', past);
  const late = page.getByTestId('late-task').filter({ hasText: 'Odebrać kurtkę' });
  await expect(late).toContainText('40 dni temu');
  await expect(page.getByTestId('stat-late')).toContainText('1');

  await late.getByTestId('late-done').click();
  await expect(page.getByTestId('late-tasks')).toHaveCount(0);
  await expect(await agenda.doneOn('Odebrać kurtkę', past)).toBeVisible();
});

test('a task can be moved by a few days, weeks or to a day', async ({ page, agenda }) => {
  const start = agenda.dayAfter(2);
  await agenda.open();
  await agenda.addOn('dentysta 10:30', start);
  await (await agenda.taskOn('Dentysta', start)).click();
  await page.getByTestId('move').click();
  await page.getByTestId('save').click();
  await expect(page.getByTestId('move-form')).toContainText('Wybierz dzień');
  await page.getByTestId('shift-week').click();
  await page.getByTestId('save').click();
  await agenda.noDialog();
  const moved = await agenda.taskOn('Dentysta', agenda.dayAfter(9));
  await expect(moved).toContainText('10:30');

  await moved.click();
  await page.getByTestId('move').click();
  await page.getByTestId('shift-direction').selectOption('back');
  await page.getByTestId('shift-count').fill('5');
  await page.getByTestId('shift-apply').click();
  await page.getByTestId('save').click();
  await agenda.noDialog();
  await expect(await agenda.taskOn('Dentysta', agenda.dayAfter(4))).toBeVisible();
});

test('a task with a fixed date moves once or with its whole schedule', async ({ page, agenda }) => {
  const day = agenda.dayAfter(1);
  await agenda.open();
  await agenda.addOn('prąd co miesiąc', day);
  await (await agenda.taskOn('Prąd', day)).click();
  await page.getByTestId('move').click();
  await page.getByTestId('shift-day').click();
  await page.getByTestId('save').click();
  await agenda.noDialog();
  const schedule = `co miesiąc, ${Number(day.slice(-2))}. dnia`;
  await (await agenda.taskOn('Prąd', agenda.dayAfter(2))).click();
  await expect(page.getByTestId('details-recurrence')).toContainText(schedule);

  await page.getByTestId('done').click();
  await page.getByTestId('next-ok').click();
  await agenda.noDialog();
  const next = agenda.monthsAfter(day, 1);
  await (await agenda.taskOn('Prąd', next)).click();
  await page.getByTestId('move').click();
  await agenda.pickDay('move-date', agenda.dayAfter(3));
  await page.getByTestId('scope-SCHEDULE').check();
  await page.getByTestId('save').click();
  await agenda.noDialog();

  await (await agenda.taskOn('Prąd', agenda.dayAfter(3))).click();
  await expect(page.getByTestId('details-recurrence')).toContainText(
    `${Number(agenda.dayAfter(3).slice(-2))}. dnia`,
  );
});

test('a task is dragged to another day and can come back', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('naprawić kran');
  const today = agenda.dayAfter(0);
  await agenda.undated('Naprawić kran').dragTo(await agenda.showDay(today));
  await expect(await agenda.taskOn('Naprawić kran', today)).toBeVisible();

  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(agenda.undated('Naprawić kran')).toBeVisible();
});

test('a double click on a day starts a task there', async ({ page, agenda }) => {
  const today = agenda.dayAfter(0);
  await agenda.open();
  await (await agenda.showDay(today)).dblclick({ position: { x: 60, y: 90 } });
  await expect(page.getByTestId('form-summary')).toContainText('dziś');
  await page.keyboard.press('Escape');
  await agenda.noDialog();
});

test('the search finds a task of any month and shows it', async ({ page, agenda }) => {
  const far = agenda.monthsAfter(agenda.dayAfter(0), 5);
  await agenda.open();
  await agenda.addOn('dowód osobisty', far);
  await page.getByTestId('search').fill('dowod');
  await page.getByTestId('found').getByTestId('task-chip').click();
  await expect(page.getByTestId('task-details')).toContainText('Dowód osobisty');
  await page.keyboard.press('Escape');
  await expect(page.getByTestId(`day-${far}`).getByTestId('task-chip')).toBeVisible();

  await page.getByTestId('search').fill('rower');
  await expect(page.getByTestId('found')).toContainText('Nic ze słowem „rower”');
  await page.getByTestId('search-clear').click();
  await expect(page.getByTestId('undated')).toBeVisible();
});

test('the hour of reminders is kept', async ({ page, agenda }) => {
  await agenda.open();
  await page.getByTestId('open-reminders').click();
  await page.getByTestId('reminder-hour').click();
  await page.getByTestId('hour-07').click();
  await page.getByTestId('minute-30').click();
  await page.getByTestId('desktop-notices').uncheck();
  await page.keyboard.press('Escape');
  await page.getByTestId('confirm').getByRole('button', { name: 'Wróć do edycji' }).click();
  await page.getByTestId('save').click();
  await agenda.noDialog();

  await page.reload();
  await page.getByTestId('open-reminders').click();
  await expect(page.getByTestId('reminder-hour')).toContainText('07:30');
  await expect(page.getByTestId('desktop-notices')).not.toBeChecked();
});
