import AxeBuilder from '@axe-core/playwright';
import { Page, expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

async function expectAccessible(page: Page): Promise<void> {
  const results = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa'])
    .disableRules(['color-contrast'])
    .analyze();
  const problems = results.violations.map(
    (violation) =>
      `${violation.id}: ${violation.nodes.map((node) => `${node.target} ${node.failureSummary}`).join(' | ')}`,
  );
  expect(problems).toEqual([]);
}

test.describe('keyboard and accessibility', () => {
  test('returns from the edit form with Enter and closes with Escape', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Sklepy');
    await seedBook(request, { title });
    await library.open();

    const dialog = await library.openBook(title);
    await dialog.getByTestId('edit').click();
    await dialog.getByTestId('field-title').press('End');
    await page.keyboard.type(' cynamonowe');
    await page.keyboard.press('Enter');
    await expect(dialog.getByTestId('footer')).toContainText('Niezapisane: tytuł');

    await dialog.getByTestId('reset').click();
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
  });

  test('shelf, book window and trash have no accessibility violations', async ({
    page,
    request,
  }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('Dostępność');
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await seedBook(request, { title, rating: 4 });
    await library.open();
    await expectAccessible(page);

    await library.openBook(title);
    await expectAccessible(page);

    await page.keyboard.press('Escape');
    await page.getByTestId('shelf-trash').click();
    await expect(page.getByRole('heading', { name: 'Kosz' })).toBeVisible();
    await expectAccessible(page);

    await page.getByTestId('settings-open').click();
    await expect(page.getByRole('heading', { name: 'Ustawienia' })).toBeVisible();
    await expectAccessible(page);
    await page.getByTestId('theme-light').click();
    await expectAccessible(page);
    await page.getByTestId('theme-dark').click();
    await page.getByTestId('shelf-ALL').click();
    await library.openBook(title);
    await expectAccessible(page);
  });
});
