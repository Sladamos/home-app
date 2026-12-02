import AxeBuilder from '@axe-core/playwright';
import { Page, expect, test } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';

const SCREENS = [
  { width: 1920, height: 1080 },
  { width: 1366, height: 768 },
];

async function expectNoScrolling(page: Page): Promise<void> {
  const dialog = page.locator('.dialog');
  const overflow = await dialog.evaluate((element) => element.scrollHeight - element.clientHeight);
  expect(overflow).toBeLessThanOrEqual(1);
}

async function expectAccessible(page: Page): Promise<void> {
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze();
  const problems = results.violations.map(
    (violation) =>
      `${violation.id}: ${violation.nodes.map((node) => `${node.target} ${node.failureSummary}`).join(' | ')}`,
  );
  expect(problems).toEqual([]);
}

test.describe('layout and accessibility', () => {
  for (const screen of SCREENS) {
    test(`book window and edit form fit ${screen.width}×${screen.height} without scrolling`, async ({
      page,
      request,
    }) => {
      const library = new LibraryPage(page);
      const title = uniqueTitle('Mistrz i Małgorzata');
      await seedBook(request, { title, authors: ['Michaił Bułhakow'] });
      await page.setViewportSize(screen);
      await library.open();

      const dialog = await library.openBook(title);
      await dialog.getByTestId('copy-LENT_TO').click();
      await expectNoScrolling(page);

      await dialog.getByTestId('edit').click();
      await expectNoScrolling(page);
    });
  }

  test('new book window stays in place when lending is chosen and errors appear', async ({
    page,
  }) => {
    const library = new LibraryPage(page);
    await library.open();

    await page.getByTestId('add-book-open').click();
    const dialog = page.locator('.dialog');
    const before = await dialog.boundingBox();
    await page.getByTestId('field-copy').selectOption('LENT_TO');
    await page.getByTestId('add-book').click();
    await expect(page.getByTestId('new-book-dialog')).toContainText('Podaj tytuł.');
    const after = await dialog.boundingBox();

    expect(after?.y).toBe(before?.y);
    expect(after?.height).toBeGreaterThan(before?.height ?? 0);
  });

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

    await page.getByTestId('theme-toggle').click();
    await page.getByTestId('shelf-ALL').click();
    await library.openBook(title);
    await expectAccessible(page);
  });
});
