import { randomUUID } from 'node:crypto';
import AxeBuilder from '@axe-core/playwright';
import { expect, test } from './test';

const STANDARD = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'];

test('every screen is accessible in both themes', async ({ page, agenda }) => {
  await agenda.open();
  await agenda.add('jutro 18 odebrać paczkę');
  await agenda.addOn('odebrać kurtkę', agenda.dayAfter(-2));
  await agenda.add('kran');
  const writtenAt = `${agenda.dayAfter(0)}T09:30:00`;
  const waiting = [{ id: randomUUID(), text: 'jutro', writtenAt }];
  await page.route('**/api/organizer/phone-tasks', (route) => route.fulfill({ json: waiting }));
  await page.reload();

  for (const theme of ['dark', 'light']) {
    await page.evaluate((chosen) => {
      document.documentElement.dataset['theme'] = chosen;
    }, theme);
    await page.evaluate(() =>
      Promise.all(document.getAnimations().map((animation) => animation.finished)),
    );
    for (const screen of ['calendar', 'task-form', 'reminder-settings', 'to-check']) {
      if (screen === 'task-form') {
        await page.getByTestId('new-task').click();
      }
      if (screen === 'reminder-settings') {
        await page.getByTestId('open-reminders').click();
      }
      if (screen === 'to-check') {
        await page.getByTestId('open-toCheck').click();
        await expect(page.getByTestId('missing')).toBeVisible();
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
      await agenda.noDialog();
    }
    await page.getByTestId('open-tasks').click();
  }
});
