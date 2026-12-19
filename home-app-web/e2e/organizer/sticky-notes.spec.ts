import { expect, test } from './test';

test.beforeEach(async ({ agenda }) => {
  await agenda.open('sticky-notes');
});

test('a note is written, changed and stays after a reload', async ({ page, agenda }) => {
  await expect(page.getByTestId('no-notes')).toContainText('Nie masz jeszcze żadnej karteczki');
  await page.getByTestId('new-note').click();
  await expect(page.getByTestId('note-text')).toBeFocused();
  await page.keyboard.type('Filmy:\n– Diuna 2');
  await page.getByTestId('colour-BLUE').click();
  await page.getByTestId('note-text').press('Control+Enter');

  await expect(page.getByTestId('toast')).toContainText('Dodano karteczkę');
  await expect(agenda.note('Diuna 2')).toContainText('dziś');
  await expect(page.getByTestId('open-stickyNotes')).toContainText('1');

  await agenda.note('Diuna 2').getByTestId('note-read').click();
  await expect(page.getByTestId('colour-BLUE')).toHaveAttribute('aria-pressed', 'true');
  await page.keyboard.type('\n– Bogowie');
  await page.getByTestId('colour-GREEN').click();
  await page.getByTestId('save').click();
  await expect(agenda.note('Bogowie')).toBeVisible();

  await page.reload();
  await expect(agenda.note('Diuna 2')).toContainText('– Bogowie');
  await page.getByTestId('new-note').click();
  await expect(page.getByTestId('colour-GREEN')).toHaveAttribute('aria-pressed', 'true');
});

test('an empty note is not added', async ({ page, agenda }) => {
  await page.getByTestId('new-note').click();
  await page.getByTestId('note-text').fill('  ');
  await page.getByTestId('save').click();
  await expect(page.getByTestId('note-text')).toBeFocused();

  await page.keyboard.press('Escape');
  await expect(page.getByTestId('note-form')).toHaveCount(0);
  await expect(page.getByTestId('confirm')).toHaveCount(0);
  await expect(agenda.note('')).toHaveCount(0);
});

test('a settled note comes back to its place at once and from the trash', async ({
  page,
  agenda,
}) => {
  for (const text of ['Trzecia', 'Druga', 'Pierwsza']) {
    await agenda.addNote(text);
  }
  const order = [/Pierwsza/, /Druga/, /Trzecia/];
  await agenda.note('Druga').getByTestId('settle').click();
  await expect(agenda.note('Druga')).toHaveCount(0);
  await page.getByTestId('toast').getByRole('button', { name: 'Cofnij' }).click();
  await expect(page.getByTestId('note')).toHaveText(order);

  await agenda.note('Druga').getByTestId('settle').click();
  await expect(agenda.note('Druga')).toHaveCount(0);
  await page.getByTestId('open-trash').click();
  await page
    .getByTestId('trashed-note')
    .filter({ hasText: 'Druga' })
    .getByTestId('restore')
    .click();
  await expect(page.getByTestId('trash-empty')).toBeVisible();
  await page.getByTestId('open-stickyNotes').click();
  await expect(page.getByTestId('note')).toHaveText(order);
});

test('notes are put in order by dragging and the order is kept', async ({ page, agenda }) => {
  for (const text of ['Trzecia', 'Druga', 'Pierwsza']) {
    await agenda.addNote(text);
  }
  const saved = page.waitForResponse('**/api/organizer/sticky-note-order');
  await agenda.note('Pierwsza').dragTo(agenda.note('Trzecia'));
  const order = [/Druga/, /Trzecia/, /Pierwsza/];
  await expect(page.getByTestId('note')).toHaveText(order);
  await saved;

  await page.reload();
  await expect(page.getByTestId('note')).toHaveText(order);
});

test('unsaved words are not lost on any way out', async ({ page, agenda }) => {
  await agenda.addNote('Wiertarka');
  await agenda.addNote('Książka');
  await agenda.note('Wiertarka').getByTestId('note-read').click();
  await page.getByTestId('note-text').fill('Wiertarka Tomka');
  const question = page.getByTestId('confirm');
  const ways = [
    () => page.keyboard.press('Escape'),
    () => page.getByTestId('cancel').click(),
    () => page.getByTestId('new-note').click(),
    () => agenda.note('Książka').getByTestId('note-read').click(),
    () => agenda.note('Książka').getByTestId('settle').click(),
    () => page.getByTestId('open-tasks').click(),
    () => page.getByTestId('settings-open').click(),
  ];
  for (const leave of ways) {
    await leave();
    await question.getByRole('button', { name: 'Wróć do edycji' }).click();
    await expect(page.getByTestId('note-text')).toHaveValue('Wiertarka Tomka');
  }

  await page.getByTestId('open-tasks').click();
  await question.getByRole('button', { name: 'Porzuć zmiany' }).click();
  await expect(page.getByTestId('new-task')).toBeVisible();
  await page.getByTestId('open-stickyNotes').click();
  await expect(agenda.note('Wiertarka')).toBeVisible();
  await expect(agenda.note('Tomka')).toHaveCount(0);
});

test('the search finds notes and keeps the one being written', async ({ page, agenda }) => {
  await agenda.addNote('Książka u babci');
  await agenda.addNote('Wiertarka');
  await page.getByTestId('search').fill('ksiazka');
  await expect(page.getByTestId('note')).toHaveText([/Książka u babci/]);
  await page.getByTestId('search').fill('rower');
  await expect(page.getByTestId('no-notes')).toContainText('Nic ze słowem „rower”');

  await page.getByTestId('new-note').click();
  await page.getByTestId('note-text').fill('Opona 28');
  await page.getByTestId('search').fill('wiert');
  await expect(page.getByTestId('note')).toHaveText([/Wiertarka/]);
  await expect(page.getByTestId('note-text')).toHaveValue('Opona 28');
});

test('a backup brings back sticky notes', async ({ page, agenda }, testInfo) => {
  await agenda.addNote('Wiertarka');
  const downloading = page.waitForEvent('download');
  await page.getByTestId('backup-download').click();
  const download = await downloading;
  const backup = testInfo.outputPath('backup.zip');
  await download.saveAs(backup);
  await agenda.note('Wiertarka').getByTestId('settle').click();
  await expect(agenda.note('Wiertarka')).toHaveCount(0);

  await page.getByTestId('backup-file').setInputFiles(backup);
  const question = page.getByRole('alertdialog');
  await expect(question).toContainText('1 karteczka');
  await question.getByRole('button', { name: 'Wczytaj kopię' }).click();

  await expect(agenda.note('Wiertarka')).toBeVisible();
});
