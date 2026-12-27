import { expect, test } from './test';

test('a chess.com login brings ratings, the latest games and their results', async ({
  page,
  journal,
}) => {
  await journal.open('chess');
  await expect(page.getByTestId('chess-no-login')).toBeVisible();

  await page.getByTestId('chess-login').fill('Ola_K');
  await page.getByTestId('chess-connect').click();

  await expect(page.getByTestId('toast')).toContainText('Pobrano 10 partii z ostatnich 6 miesięcy');
  await expect(page.getByTestId('chess-account')).toContainText('chess.com: Ola_K');
  await expect(page.getByTestId('chess-rating')).toContainText('1210');
  await expect(page.getByTestId('chess-rating')).toContainText('najwyżej 1260');
  await expect(page.getByTestId('chess-change')).toContainText('+50');
  await expect(page.getByTestId('chess-change')).toContainText('5 partii w tym czasie');
  await expect(page.getByTestId('chess-wins')).toContainText('56%');
  await expect(page.getByTestId('chess-wins')).toContainText('9 partii · 1 wygrana z rzędu');
  await expect(page.getByTestId('chess-tactics')).toContainText('1740');
  await expect(page.getByTestId('chess-game')).toHaveCount(9);
  await expect(page.getByTestId('chess-game').first()).toContainText('rival8');
  await expect(page.getByTestId('chess-game').first()).toContainText('Caro Kann Defense');
  await expect(page.getByTestId('chess-game').first()).toContainText('wygrana');
  await expect(page.getByTestId('chess-game').first().getByRole('link')).toHaveAttribute(
    'href',
    'https://www.chess.com/game/live/1008',
  );

  await page.getByTestId('chess-colour-BLACK').click();
  await expect(page.getByTestId('chess-game')).toHaveCount(4);

  await page.getByTestId('chess-BLITZ').click();
  await expect(page.getByTestId('chess-rating')).toContainText('980');
  await expect(page.getByTestId('chess-game')).toHaveCount(1);
  await expect(page.getByTestId('chess-game')).toContainText('remis');
});

test('openings are listed from the worst score once they have three games', async ({
  page,
  journal,
  request,
}) => {
  await request.put('/api/sport/chess-account', { data: { login: 'Ola_K' } });
  await journal.open('openings');

  const openings = page.getByTestId('chess-opening');
  await expect(openings).toHaveCount(2);
  await expect(openings.nth(0)).toContainText('Sicilian Defense Najdorf');
  await expect(openings.nth(0)).toContainText('25%');
  await expect(openings.nth(1)).toContainText('Italian Game Two');
  await expect(openings.nth(1)).toContainText('88%');

  await page.getByTestId('chess-BLITZ').click();
  await expect(page.getByTestId('chess-few-games')).toBeVisible();
});

test('an unknown player and a silent chess.com are told apart', async ({ page, journal }) => {
  await journal.open('chess');

  await page.getByTestId('chess-login').fill('nobody');
  await page.getByTestId('chess-connect').click();
  await expect(page.getByTestId('chess-failed')).toContainText(
    'Nie ma takiego gracza na chess.com',
  );

  await page.getByTestId('chess-login').fill('silent');
  await page.getByTestId('chess-connect').click();
  await expect(page.getByTestId('chess-failed')).toContainText('chess.com nie odpowiada');

  await page.getByTestId('chess-login').fill('Ola_K');
  await page.getByTestId('chess-connect').click();
  await expect(page.getByTestId('chess-game')).toHaveCount(9);
});

test('the login is kept in the settings and can be disconnected', async ({ page, journal }) => {
  await journal.open('settings');
  const settings = page.getByTestId('chess-settings');

  await settings.getByTestId('chess-login').fill('Ola_K');
  await settings.getByTestId('chess-login').press('Enter');
  await expect(page.getByTestId('toast')).toContainText('Pobrano 10 partii');

  await journal.open('chess');
  await expect(page.getByTestId('chess-game')).toHaveCount(9);
  await expect(page.getByTestId('chess-login')).toHaveValue('Ola_K');

  await journal.open('settings');
  await page.getByTestId('chess-forget').click();
  await expect(page.getByTestId('chess-forget')).toBeHidden();

  await journal.open('chess');
  await expect(page.getByTestId('chess-no-login')).toBeVisible();
});

test('a typed login is not lost when leaving the field', async ({ page, journal }) => {
  await journal.open('chess');

  await page.getByTestId('chess-login').fill('Ola_K');
  await page.getByTestId('chess-login').blur();

  await expect(page.getByTestId('chess-account')).toContainText('chess.com: Ola_K');
  await expect(page.getByTestId('chess-game')).toHaveCount(9);
});
