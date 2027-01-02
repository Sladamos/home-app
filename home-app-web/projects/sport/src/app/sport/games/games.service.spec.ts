import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { CsService } from './cs.service';
import { GamesSettingsService } from './games-settings.service';
import { LolService } from './lol.service';

const SETTINGS = { keys: ['STEAM', 'RIOT'], steamId: '76561198000000001', lolAccounts: [] };

function lolView(more: object = {}) {
  return {
    readAt: '2027-01-02T12:00:00Z',
    accounts: [
      {
        riotId: 'Sladamos#EUNE',
        server: 'EUNE',
        icon: 'icon.png',
        level: 300,
        ranks: [],
        live: null,
        problem: null,
      },
    ],
    games: [],
    masteries: [],
    rankHistory: [],
    ...more,
  };
}

describe('Games services', () => {
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function shownToast(): string | undefined {
    return TestBed.inject(ToastService).current()?.messageKey;
  }

  it('reads which keys are kept and keeps a new one without showing it again', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    gamesSettingsService.refresh().subscribe();
    backend.expectOne('/api/sport/games-settings').flush(SETTINGS);

    expect(gamesSettingsService.knows('STEAM')).toBe(true);
    expect(gamesSettingsService.knows('LEETIFY')).toBe(false);

    gamesSettingsService.keepKey('LEETIFY', '  leetify-key-123  ');
    const kept = backend.expectOne('/api/sport/game-keys/LEETIFY');
    expect(kept.request.method).toBe('PUT');
    expect(kept.request.body).toEqual({ value: 'leetify-key-123' });
    kept.flush({ ...SETTINGS, keys: ['STEAM', 'LEETIFY', 'RIOT'] });

    expect(gamesSettingsService.knows('LEETIFY')).toBe(true);
    expect(shownToast()).toBe('sport.games.keyKept');
  });

  it('does not send an empty key and tells when a key is refused', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    gamesSettingsService.keepKey('RIOT', '   ');
    backend.expectNone('/api/sport/game-keys/RIOT');

    gamesSettingsService.keepKey('RIOT', 'bad key');
    backend
      .expectOne('/api/sport/game-keys/RIOT')
      .flush(
        { messageKey: 'sport.validation.gameKey' },
        { status: 400, statusText: 'Bad Request' },
      );

    expect(shownToast()).toBe('sport.validation.gameKey');
  });

  it('sends the same Steam profile once while it is on its way', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    gamesSettingsService.connectSteam('https://steamcommunity.com/id/sladamos/');
    gamesSettingsService.connectSteam('https://steamcommunity.com/id/sladamos/');

    backend.expectOne('/api/sport/cs-account').flush(SETTINGS);
    gamesSettingsService.connectSteam('https://steamcommunity.com/id/sladamos/');
    backend.expectOne('/api/sport/cs-account').flush(SETTINGS);
  });

  it('adds a LoL account once and removes it again', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    gamesSettingsService.refresh().subscribe();
    backend.expectOne('/api/sport/games-settings').flush(SETTINGS);

    gamesSettingsService.addLolAccount({ riotId: ' Sladamos#EUNE ', server: 'EUNE' });
    const added = backend.expectOne('/api/sport/lol-accounts');
    expect(added.request.body).toEqual({ accounts: [{ riotId: 'Sladamos#EUNE', server: 'EUNE' }] });
    added.flush({ ...SETTINGS, lolAccounts: [{ riotId: 'Sladamos#EUNE', server: 'EUNE' }] });

    gamesSettingsService.addLolAccount({ riotId: 'sladamos#eune', server: 'EUNE' });
    backend.expectNone('/api/sport/lol-accounts');
    expect(shownToast()).toBe('sport.games.accountTwice');

    gamesSettingsService.removeLolAccount('Sladamos#EUNE');
    const removed = backend.expectOne('/api/sport/lol-accounts');
    expect(removed.request.body).toEqual({ accounts: [] });
    removed.flush(SETTINGS);
    expect(gamesSettingsService.settings()?.lolAccounts).toEqual([]);
  });

  it('reads LoL once on opening and keeps the problem when it fails', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    const lolService = TestBed.inject(LolService);
    gamesSettingsService.refresh().subscribe();
    backend
      .expectOne('/api/sport/games-settings')
      .flush({ ...SETTINGS, lolAccounts: [{ riotId: 'Sladamos#EUNE', server: 'EUNE' }] });

    lolService.open();
    lolService.open();
    backend
      .expectOne('/api/sport/lol')
      .flush({ messageKey: 'sport.games.riotBusy' }, { status: 503, statusText: 'Busy' });

    expect(lolService.reading.problem()).toBe('sport.games.riotBusy');
    expect(lolService.reading.state()).toBe('FAILED');

    lolService.refresh();
    backend.expectOne('/api/sport/lol').flush(lolView());
    expect(lolService.reading.record()?.accounts[0].level).toBe(300);
    expect(lolService.reading.state()).toBe('IDLE');
  });

  it('does not read LoL without an account and forgets a chosen account that is gone', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    const lolService = TestBed.inject(LolService);
    gamesSettingsService.refresh().subscribe();
    backend.expectOne('/api/sport/games-settings').flush(SETTINGS);

    lolService.open();
    backend.expectNone('/api/sport/lol');

    lolService.account.set('Chomik#2137');
    expect(lolService.choice()).toEqual({ account: 'ALL', queue: 'SOLO' });
  });

  it('opens a LoL match with the server of the game', () => {
    const lolService = TestBed.inject(LolService);
    lolService.openMatch({ id: 'EUN1_123', server: 'EUNE' });

    const asked = backend.expectOne((request) => request.url === '/api/sport/lol-games/EUN1_123');
    expect(asked.request.params.get('server')).toBe('EUNE');
    asked.flush({
      id: 'EUN1_123',
      queue: 'SOLO',
      playedAt: '2027-01-02T10:00:00Z',
      seconds: 1800,
      splash: '',
      players: [],
    });

    expect(lolService.match.record()?.id).toBe('EUN1_123');
    lolService.closeMatch();
    expect(lolService.match.record()).toBeNull();
  });

  it('reads CS only with a Steam profile and keeps the chosen source', () => {
    const gamesSettingsService = TestBed.inject(GamesSettingsService);
    const csService = TestBed.inject(CsService);
    gamesSettingsService.refresh().subscribe();
    backend.expectOne('/api/sport/games-settings').flush({ ...SETTINGS, steamId: null });

    csService.open();
    backend.expectNone('/api/sport/cs');

    gamesSettingsService.connectSteam('https://steamcommunity.com/id/sladamos/');
    backend.expectOne('/api/sport/cs-account').flush({ ...SETTINGS, steamId: '76561198000000001' });
    csService.open();
    backend.expectOne('/api/sport/cs').flush({
      readAt: '2027-01-02T12:00:00Z',
      profile: {
        steamId: '76561198000000001',
        name: 'Sladamos',
        avatar: '',
        hours: 900,
        hoursTwoWeeks: 12,
      },
      lifetime: null,
      weapons: [],
      killsPerDeathChange: null,
      leetifyKnows: false,
      ranks: null,
      matches: [],
      mates: [],
      multikills: { three: 0, four: 0, five: 0 },
    });

    expect(csService.reading.record()?.profile.name).toBe('Sladamos');
    csService.source.set('FACEIT');
    expect(csService.matches()).toEqual([]);
  });
});
