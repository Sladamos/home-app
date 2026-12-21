import AxeBuilder from '@axe-core/playwright';
import { photo } from '../photo';
import { expect, test } from './test';

const STANDARD = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'];

test('every screen is accessible in both themes', async ({ page, flats }) => {
  test.slow();
  const id = await flats.keep('Kwiatowa 12', {
    status: 'VISIT',
    visitAt: '2099-05-04T17:30:00',
    amenities: ['BALCONY'],
  });
  await flats.keep('Polna 4', { status: 'REJECTED' });
  await flats.keep('Ogrodowa 31', { status: 'SEEN' });
  await flats.open('requirements');
  await page.getByTestId('need-PETS').getByTestId('required').click();
  await flats.open(`flats/${id}`);
  await page.getByTestId('flat-photo-files').setInputFiles(photo('salon.png'));
  await expect(page.getByTestId('photo')).toHaveCount(1);
  await flats.open(`visits/${id}`);
  await page.getByTestId('check-DAMP').getByTestId('BAD').click();
  await page.getByTestId('check-WATER').getByTestId('WARNING').click();
  await page.getByTestId('check-NOISE').getByTestId('GOOD').click();

  const screens = [
    '',
    `flats/${id}`,
    'compare',
    'requirements',
    `visits/${id}`,
    `plan/${id}`,
    'purchase',
    'trash',
    'settings',
  ];
  for (const theme of ['dark', 'light']) {
    for (const screen of screens) {
      await flats.open(screen);
      await page.evaluate((chosen) => {
        document.documentElement.dataset['theme'] = chosen;
      }, theme);
      await expect(page.getByTestId('flat-main').locator('h2').first()).toBeVisible();
      await problemsOn(`${theme} ${screen}`);
    }
    await flats.open(`plan/${id}`);
    await page.evaluate((chosen) => {
      document.documentElement.dataset['theme'] = chosen;
    }, theme);
    if (theme === 'dark') {
      await page.getByTestId('layout-studio').click();
    }
    await expect(page.getByTestId('plan-board')).toBeVisible();
    await problemsOn(`${theme} furniture`);
    await page.getByTestId('mode-rooms').click();
    await page.getByTestId('room-row').first().click();
    await problemsOn(`${theme} rooms`);
    await flats.planSaved();
    await page.getByTestId('open-flats').click();
    await page.getByTestId('add-flat').click();
    await page.getByTestId('save').click();
    await problemsOn(`${theme} form`);
  }

  async function problemsOn(screen: string) {
    await page.evaluate(() =>
      Promise.all(document.getAnimations().map((animation) => animation.finished)),
    );
    const results = await new AxeBuilder({ page }).withTags(STANDARD).analyze();
    const problems = results.violations.map(({ id: rule, nodes }) => ({
      screen,
      rule,
      nodes: nodes.map((node) => node.target.join(' ')),
    }));
    expect(problems).toEqual([]);
  }
});
