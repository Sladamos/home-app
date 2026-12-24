import { randomUUID } from 'node:crypto';
import AxeBuilder from '@axe-core/playwright';
import { pdf, photo } from './proof-files';
import { expect, test } from './test';

const STANDARD = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'];

test('every screen is accessible in both themes', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('jutro 18 odebrać paczkę');
  await agenda.addOn('odebrać kurtkę', agenda.dayAfter(-2));
  await agenda.add('kran');
  const writtenAt = `${agenda.dayAfter(0)}T09:30:00`;
  const waiting = [{ id: randomUUID(), text: 'jutro', description: 'Kod 1234', writtenAt }];
  await page.route('**/api/organizer/phone-tasks', (route) => route.fulfill({ json: waiting }));
  await page.reload();

  await page.getByTestId('open-stickyNotes').click();
  await agenda.addNote('Wiertarka');
  await page.getByTestId('open-warranties').click();
  await page.getByTestId('new-warranty').click();
  await page.getByTestId('name').fill('Pralka');
  await page.getByTestId('proof-files').setInputFiles([photo('paragon.png'), pdf('faktura.pdf')]);
  await expect(page.getByTestId('draft-proof')).toHaveCount(2);
  await page.getByTestId('save').click();
  await agenda.noDialog();
  await agenda.addWarranty('Fotel', agenda.dayAfter(10));
  await page.getByTestId('open-tasks').click();

  for (const theme of ['dark', 'light']) {
    await page.evaluate((chosen) => {
      document.documentElement.dataset['theme'] = chosen;
    }, theme);
    await page.evaluate(() =>
      Promise.all(document.getAnimations().map((animation) => animation.finished)),
    );
    for (const screen of [
      'calendar',
      'task-form',
      'to-check',
      'sticky-notes',
      'note-form',
      'settings',
      'warranties',
      'warranty-details',
      'proof-viewer',
      'warranty-form',
    ]) {
      if (screen === 'task-form') {
        await page.getByTestId('new-task').click();
      }
      if (screen === 'to-check') {
        await page.getByTestId('open-toCheck').click();
        await expect(page.getByTestId('missing')).toBeVisible();
      }
      if (screen === 'sticky-notes') {
        await page.getByTestId('open-stickyNotes').click();
        await expect(agenda.note('Wiertarka')).toBeVisible();
      }
      if (screen === 'note-form') {
        await agenda.note('Wiertarka').getByTestId('note-read').click();
        await expect(page.getByTestId('note-form')).toBeVisible();
      }
      if (screen === 'settings') {
        await page.getByTestId('settings-open').click();
        await expect(page.getByTestId('reminder-settings')).toBeVisible();
      }
      if (screen === 'warranties') {
        await page.getByTestId('open-warranties').click();
        await expect(agenda.warranty('Pralka')).toBeVisible();
      }
      if (screen === 'warranty-details' || screen === 'proof-viewer') {
        await agenda.openWarranty('Pralka');
      }
      if (screen === 'proof-viewer') {
        await page.getByTestId('proof').first().click();
        await expect(page.getByTestId('viewed-proof')).toBeVisible();
      }
      if (screen === 'warranty-form') {
        await page.getByTestId('new-warranty').click();
      }
      const results = await new AxeBuilder({ page }).withTags(STANDARD).analyze();
      const problems = results.violations.map(({ id, nodes }) => ({
        theme,
        screen,
        id,
        nodes: nodes.map((node) => node.target.join(' ')),
      }));
      expect(problems).toEqual([]);
      await page.keyboard.press('Escape');
      if (screen === 'proof-viewer') {
        await expect(page.getByTestId('viewed-proof')).toHaveCount(0);
        await page.keyboard.press('Escape');
      }
      await agenda.noDialog();
    }
    await page.getByTestId('open-tasks').click();
  }
});
