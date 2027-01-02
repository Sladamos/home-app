import { expect, test } from './test';

test('the side menu has one place per sport and its pages are tabs inside', async ({
  page,
  journal,
}) => {
  await journal.open();
  const menu = page.locator('.side-menu');
  await expect(menu.getByRole('button')).toHaveText([
    'Przegląd',
    /Pływanie/,
    /Góry/,
    /Rower/,
    'Siłownia',
    'Zdrowie',
    'Szachy',
    'Gry',
    /Kosz/,
    'Pobierz kopię',
    'Wczytaj kopię',
  ]);
  await expect(page.getByRole('tab')).toHaveCount(0);

  await page.getByTestId('open-gym').click();
  await expect(page).toHaveURL(/\/sport\/workouts$/);
  await expect(page.getByRole('tab')).toHaveText([
    /Treningi/,
    /Plan treningowy/,
    /Ćwiczenia i rekordy/,
  ]);
  await expect(page.getByTestId('open-workouts')).toHaveAttribute('aria-selected', 'true');
  await page.getByTestId('open-exercises').click();
  await expect(page).toHaveURL(/\/sport\/exercises$/);
  await expect(page.getByTestId('open-gym')).toHaveAttribute('aria-pressed', 'true');

  await page.getByTestId('open-health').click();
  await expect(page).toHaveURL(/\/sport\/weight$/);
  await page.getByTestId('open-bloodPressure').click();
  await expect(page).toHaveURL(/\/sport\/blood-pressure$/);

  await page.getByTestId('open-chess').click();
  await expect(page).toHaveURL(/\/sport\/chess$/);
  await page.getByTestId('open-openings').click();
  await expect(page).toHaveURL(/\/sport\/openings$/);

  await page.getByTestId('open-games').click();
  await expect(page).toHaveURL(/\/sport\/cs$/);
  await expect(page.getByRole('tab')).toHaveText([/Counter-Strike/, /League of Legends/]);
  await page.getByTestId('open-lol').click();
  await expect(page).toHaveURL(/\/sport\/lol$/);

  await page.getByTestId('open-swimming').click();
  await expect(page.getByRole('tab')).toHaveCount(0);
});
