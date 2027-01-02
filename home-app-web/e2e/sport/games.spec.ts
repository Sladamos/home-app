import { expect, test } from './test';

test('Counter-Strike shows the Steam profile, ranks, matches and players met twice', async ({
  page,
  journal,
}) => {
  await journal.open('cs');
  await expect(page.getByTestId('cs-no-account')).toBeVisible();

  await page.getByTestId('games-settings-link').click();
  const settings = page.getByTestId('games-settings');
  await expect(settings).not.toContainText('steam-key-12345');
  await settings.getByTestId('steam-profile').fill('https://steamcommunity.com/id/sladamos/');
  await settings.getByTestId('steam-profile').press('Enter');
  await expect(page.getByTestId('toast')).toContainText('Profil Steam zapisany');

  await journal.open('cs');
  await expect(page.getByTestId('cs-profile')).toContainText('Sladamos');
  await expect(page.getByTestId('cs-profile')).toContainText('900 h w CS2');
  await expect(page.getByTestId('cs-premier')).toContainText('15');
  await expect(page.getByTestId('cs-premier')).toContainText('+500 przez 30 dni');
  await expect(page.getByTestId('cs-faceit')).toContainText('FACEIT, poziom 6');
  await expect(page.getByTestId('cs-faceit')).toContainText('do poziomu 7: 30');
  await expect(page.getByTestId('cs-lifetime')).toContainText('1,2');
  await expect(page.getByTestId('cs-match')).toHaveCount(5);
  await expect(page.getByTestId('cs-match').first()).toContainText('Mirage');
  await expect(page.getByTestId('cs-match').first()).toContainText('13:9');

  await page.getByTestId('cs-source-FACEIT').click();
  await expect(page.getByTestId('cs-match')).toHaveCount(1);
  await expect(page.getByTestId('cs-match')).toContainText('Nuke');
  await page.getByTestId('cs-source-ALL').click();

  await page.getByTestId('cs-match').first().getByRole('button').click();
  const dialog = page.getByTestId('cs-match-dialog');
  await expect(dialog.getByTestId('cs-team')).toHaveCount(2);
  await expect(dialog.getByTestId('cs-team').first()).toContainText('kubus_ak');
  await expect(dialog.getByTestId('cs-team').first()).toContainText('z Tobą');
  await dialog.getByTestId('dialog-close').click();
  await expect(dialog).toBeHidden();

  await expect(page.getByTestId('cs-mate')).toHaveCount(4);
  await expect(page.getByTestId('cs-mates')).toContainText('kubus_ak');
  await expect(page.getByTestId('cs-weapons')).toContainText('AK-47');
  await expect(page.getByTestId('cs-skills')).toContainText('Celowanie');

  const habits = page.getByTestId('cs-habits');
  await expect(habits.getByTestId('cs-habit')).toHaveCount(5);
  await expect(habits.getByTestId('cs-habit').first()).toContainText('Niewykorzystane granaty');
  await expect(habits.getByTestId('cs-habit').first()).toContainText('Ty320 $');
  await expect(habits.getByTestId('cs-habit-strength')).toContainText('Oślepianie wrogów');
  await habits.getByTestId('cs-habit-practise').first().click();
  const practise = page.getByTestId('cs-habit-dialog');
  await expect(practise).toContainText('Giniesz z granatami wartymi średnio 320 $');
  await expect(practise.getByTestId('cs-habit-steps').locator('li')).toHaveCount(3);
  await practise.getByTestId('dialog-close').click();
  await expect(practise).toBeHidden();
});

test('League of Legends shows ranks, recent games, the scoreboard and a live game', async ({
  page,
  journal,
}) => {
  await journal.open('lol');
  await expect(page.getByTestId('lol-no-account')).toBeVisible();

  await journal.open('settings');
  const settings = page.getByTestId('games-settings');
  await settings.getByTestId('lol-riot-id').fill('Sladamos#EUNE');
  await settings.getByTestId('lol-add-account').click();
  await expect(settings.getByTestId('lol-account-row')).toHaveCount(1);
  await settings.getByTestId('lol-server').selectOption('EUW');
  await settings.getByTestId('lol-riot-id').fill('Chomik#2137');
  await settings.getByTestId('lol-add-account').click();
  await expect(settings.getByTestId('lol-account-row')).toHaveText([
    /Sladamos#EUNE · EUNE/,
    /Chomik#2137 · EUW/,
  ]);
  await settings.getByTestId('lol-riot-id').fill('sladamos#eune');
  await settings.getByTestId('lol-add-account').click();
  await expect(page.getByTestId('toast')).toContainText('To konto już jest na liście');
  await expect(settings.getByTestId('lol-account-row')).toHaveCount(2);

  await journal.open('lol');
  await expect(page.getByTestId('lol-rank')).toHaveCount(2);
  await expect(page.getByTestId('lol-rank').first()).toContainText('Złoto III');
  await expect(page.getByTestId('lol-rank').first()).toContainText('83 LP');
  await expect(page.getByTestId('lol-rank').first()).toContainText('41W 37L');
  await expect(page.getByTestId('lol-game')).toHaveCount(2);
  await expect(page.getByTestId('lol-game').first()).toContainText('Jinx');
  await expect(page.getByTestId('lol-game').first()).toContainText('Quadrakill');
  await expect(page.getByTestId('lol-duo')).toContainText('Kuba#EUNE');
  await expect(page.getByTestId('lol-masteries')).toContainText('Jinx');

  await page.getByTestId('lol-queue-ARAM').click();
  await expect(page.getByTestId('lol-game')).toHaveCount(1);
  await expect(page.getByTestId('lol-game')).toContainText('Lux');
  await page.getByTestId('lol-queue-ALL').click();
  await expect(page.getByTestId('lol-game')).toHaveCount(3);

  await page.getByTestId('lol-game').first().getByRole('button').click();
  const match = page.getByTestId('lol-match-dialog');
  await expect(match.getByTestId('lol-team')).toHaveCount(2);
  await expect(match.getByTestId('lol-team').first()).toContainText('Sladamos');
  await expect(match.getByTestId('lol-team').first()).toContainText('duo');
  await match.getByTestId('lol-match-tab-build').click();
  await expect(match.getByTestId('lol-team')).toHaveCount(0);
  await expect(async () => {
    if (await match.isVisible()) {
      await match.getByTestId('dialog-close').click();
    }
    await page.getByTestId('lol-game').first().getByRole('button').click();
    await match.getByTestId('lol-match-tab-build').click();
    await expect(match.getByTestId('lol-build-row')).toHaveCount(1, { timeout: 1000 });
  }).toPass({ timeout: 30_000 });
  const build = match.getByTestId('lol-build');
  await expect(build.getByTestId('lol-build-source')).toContainText(
    '4 podobne gry Challenger–Master z EUW i KR, patch 15.1',
  );
  await expect(build.getByTestId('lol-build-rival')).toHaveText('Garen');
  await expect(build.getByTestId('lol-build-row')).toContainText('Build 1');
  await expect(build.getByTestId('lol-build-row')).toContainText('75% wygranych');
  await expect(build.getByTestId('lol-build-row')).toContainText('Pogromca Krakenów');
  await expect(build.getByTestId('lol-build-row')).toContainText('Nagolenniki Berserkera');
  await expect(build.getByTestId('lol-build-runes')).toContainText('Atak Błyskawiczny');
  await expect(build.getByTestId('lol-build-runes')).toContainText('Siła adaptacyjna');
  await expect(build.getByTestId('lol-build-skills')).toHaveText('Q > E > W');
  await expect(build.getByTestId('lol-build-yours')).toContainText('✓');
  await expect(build.getByTestId('lol-build-yours')).toContainText('Ostrze Nieskończoności');
  await match.getByTestId('lol-match-tab-board').click();
  await expect(match.getByTestId('lol-team')).toHaveCount(2);
  await match.getByTestId('dialog-close').click();
  await expect(match).toBeHidden();

  await expect(page.getByTestId('lol-live')).toContainText('Chomik#2137 jest teraz w grze');
  await expect(page.getByTestId('lol-live-open')).toHaveText('Składy i build');
  await page.getByTestId('lol-live-open').click();
  const live = page.getByTestId('lol-live-dialog');
  await expect(live.getByTestId('lol-build-empty')).toBeVisible();
  await expect(live.getByTestId('lol-live-team')).toHaveCount(0);
  await live.getByTestId('lol-live-tab-teams').click();
  await expect(live.getByTestId('lol-live-team')).toHaveCount(2);
  await expect(live.getByTestId('lol-live-team').first()).toContainText('Sladamos#EUNE');
  await expect(live.getByTestId('lol-live-team').first()).toContainText('Złoto III');
  await live.getByTestId('dialog-close').click();

  await page.getByTestId('lol-account').filter({ hasText: 'Chomik#2137' }).click();
  await expect(page.getByTestId('lol-rank')).toHaveCount(1);
  await expect(page.getByTestId('lol-no-games')).toBeVisible();
});

test('the overview shows chess, LoL and CS tiles in one row that open their pages', async ({
  page,
  journal,
  request,
}) => {
  await request.put('/api/sport/lol-accounts', {
    data: { accounts: [{ riotId: 'Sladamos#EUNE', server: 'EUNE' }] },
  });
  await journal.open('overview');

  const games = page.getByTestId('overview-games');
  await expect(games.getByTestId('overview-lol')).toContainText('Złoto III');
  await expect(games.getByTestId('overview-lol')).toContainText('83 LP');
  await expect(games.getByTestId('overview-cs')).toHaveCount(0);

  await games.getByTestId('overview-lol').click();
  await expect(page).toHaveURL(/\/sport\/lol$/);
});

test('an unknown account is told on the page', async ({ page, journal, request }) => {
  await request.put('/api/sport/lol-accounts', {
    data: { accounts: [{ riotId: 'Nikt#EUNE', server: 'EUNE' }] },
  });
  await journal.open('lol');
  await expect(page.getByTestId('lol-account-problem')).toContainText('Nie ma takiego konta Riot');
});
