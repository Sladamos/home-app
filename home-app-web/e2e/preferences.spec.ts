import { expect } from '@playwright/test';
import { LibraryPage, seedBook, uniqueTitle } from './library';
import { test } from './test';

test.describe('language and theme', () => {
  test('switches the whole library to English and remembers it', async ({ page, request }) => {
    const library = new LibraryPage(page);
    const title = uniqueTitle('The Cyberiad');
    await seedBook(request, { title });
    await library.open();

    await page.getByTestId('settings-open').click();
    await page.getByTestId('language-en').click();
    await expect(page.getByRole('heading', { name: 'Settings' })).toBeVisible();
    await page.getByTestId('shelf-ALL').click();
    await expect(page.getByTestId('shelf-ALL')).toContainText('Books');
    await expect(page.getByTestId('add-book-open')).toContainText('Add book');
    await expect(page).toHaveTitle('HomeApp');

    await page.reload();
    const dialog = await library.openBook(title);
    await expect(dialog.getByTestId('edit')).toContainText('Edit');
    await expect(dialog.getByTestId('copy-ON_SHELF')).toContainText('On my shelf');
  });

  test('opens the settings at the address of the old phones page', async ({ page }) => {
    await page.goto('/books/phones');

    await expect(page).toHaveURL(/\/books\/settings$/);
    await expect(page.getByRole('heading', { name: 'Ustawienia' })).toBeVisible();
  });

  test('chooses light or dark mode and remembers it', async ({ page }) => {
    const library = new LibraryPage(page);
    await library.open();
    const html = page.locator('html');
    const startTheme = await html.getAttribute('data-theme');
    const otherTheme = startTheme === 'dark' ? 'light' : 'dark';

    await page.getByTestId('settings-open').click();
    await page.getByTestId(`theme-${otherTheme}`).click();
    await expect(html).toHaveAttribute('data-theme', otherTheme);

    await page.reload();
    await expect(html).toHaveAttribute('data-theme', otherTheme);
  });
});
