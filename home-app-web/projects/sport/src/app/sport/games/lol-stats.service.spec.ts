import { TestBed } from '@angular/core/testing';
import { LolAccountState, LolGame, LolRank, LolRankPoint } from '../data/games-models';
import { LolStatsService } from './lol-stats.service';

const NOW = '2027-01-02T12:00:00Z';
const HOUR = 3_600_000;

function game(hoursAgo: number, more: Partial<LolGame> = {}): LolGame {
  return {
    id: `EUN1_${hoursAgo}`,
    riotId: 'Sladamos#EUNE',
    server: 'EUNE',
    playedAt: new Date(Date.parse(NOW) - hoursAgo * HOUR).toISOString(),
    queue: 'SOLO',
    seconds: 1800,
    champion: 'Jinx',
    championPicture: 'jinx.png',
    splash: 'jinx.jpg',
    position: 'BOTTOM',
    win: true,
    kills: 6,
    deaths: 2,
    assists: 4,
    minions: 210,
    points: 20,
    badge: null,
    multikill: null,
    mates: [],
    ...more,
  };
}

function rank(more: Partial<LolRank> = {}): LolRank {
  return {
    queue: 'SOLO',
    tier: 'GOLD',
    division: 'III',
    points: 83,
    wins: 41,
    losses: 37,
    crest: 'gold.svg',
    ...more,
  };
}

function point(daysAgo: number, score: number, more: Partial<LolRankPoint> = {}): LolRankPoint {
  return {
    riotId: 'Sladamos#EUNE',
    queue: 'SOLO',
    at: new Date(Date.parse(NOW) - daysAgo * 24 * HOUR).toISOString(),
    score,
    tier: 'GOLD',
    division: 'III',
    points: 0,
    ...more,
  };
}

describe('LolStatsService', () => {
  let lolStatsService: LolStatsService;

  beforeEach(() => {
    lolStatsService = TestBed.inject(LolStatsService);
  });

  it('keeps the games of the chosen account and queue', () => {
    const games = [
      game(1),
      game(2, { queue: 'ARAM' }),
      game(3, { riotId: 'Chomik#2137' }),
      game(4, { riotId: 'Chomik#2137', queue: 'FLEX' }),
    ];

    expect(lolStatsService.gamesOf(games, { account: 'ALL', queue: 'ALL' })).toHaveLength(4);
    expect(
      lolStatsService.gamesOf(games, { account: 'ALL', queue: 'SOLO' }).map((one) => one.id),
    ).toEqual(['EUN1_1', 'EUN1_3']);
    expect(lolStatsService.gamesOf(games, { account: 'Chomik#2137', queue: 'ALL' })).toHaveLength(
      2,
    );
  });

  it('sums up the last twenty games oldest first with the played positions', () => {
    const games = [
      ...Array.from({ length: 20 }, (_, index) => game(index, { win: index % 4 !== 0 })),
      game(30, { win: false }),
    ];
    games[0] = game(0, { position: 'UTILITY', win: true });

    const summary = lolStatsService.summaryOf(games);

    expect(summary.count).toBe(20);
    expect(summary.wins).toBe(16);
    expect(summary.kills).toBe(6);
    expect(summary.kda).toBe(5);
    expect(summary.results).toHaveLength(20);
    expect(summary.results.at(-1)).toBe(true);
    expect(summary.results[0]).toBe(true);
    expect(summary.positions[0]).toEqual({ position: 'BOTTOM', share: 95 });
    expect(summary.positions[1]).toEqual({ position: 'UTILITY', share: 5 });
  });

  it('counts the KDA without dividing by zero deaths', () => {
    expect(lolStatsService.kdaOf([game(1, { deaths: 0, kills: 3, assists: 4 })])).toBe(7);
    expect(lolStatsService.kdaOf([])).toBe(0);
  });

  it('lists the most played champions and the champions won or lost most often', () => {
    const games = [
      game(1, { champion: 'Jinx' }),
      game(2, { champion: 'Jinx', win: false }),
      game(3, { champion: 'Jinx' }),
      game(4, { champion: 'Thresh', win: false }),
      game(5, { champion: 'Thresh', win: false }),
      game(6, { champion: 'Thresh' }),
      game(7, { champion: 'Lux', win: false }),
    ];

    expect(lolStatsService.mostPlayed(games, 2).map((one) => one.champion)).toEqual([
      'Jinx',
      'Thresh',
    ]);
    const worst = lolStatsService.championsOf(games, 'WORST');
    expect(worst.map((one) => one.champion)).toEqual(['Thresh', 'Jinx']);
    expect(worst[0]).toEqual({
      champion: 'Thresh',
      picture: 'jinx.png',
      games: 3,
      wins: 1,
      winShare: 33,
      kda: 5,
      minionsPerMinute: 7,
    });
    expect(lolStatsService.championsOf(games, 'BEST')[0].champion).toBe('Jinx');
  });

  it('finds the players met on the same side in at least two games', () => {
    const kuba = { riotId: 'Kuba#EUNE', icon: 'kuba.png' };
    const games = [
      game(1, { mates: [kuba, { riotId: 'Once#EUW', icon: '' }] }),
      game(5, { mates: [kuba], win: false }),
      game(9, { mates: [kuba] }),
    ];

    expect(lolStatsService.duosOf(games)).toEqual([
      {
        riotId: 'Kuba#EUNE',
        icon: 'kuba.png',
        games: 3,
        winShare: 67,
        kda: 5,
        lastAt: games[0].playedAt,
      },
    ]);
  });

  it('reads the rank line, the best account and the change of a month', () => {
    const history = [
      point(40, 1200),
      point(31, 1250),
      point(10, 1300),
      point(1, 1383),
      point(1, 900, { riotId: 'Chomik#2137' }),
      point(1, 900, { queue: 'FLEX' }),
    ];
    const accounts: LolAccountState[] = [
      {
        riotId: 'Chomik#2137',
        server: 'EUW',
        icon: '',
        level: 30,
        ranks: [rank({ tier: 'SILVER' })],
        live: null,
        problem: null,
      },
      {
        riotId: 'Sladamos#EUNE',
        server: 'EUNE',
        icon: '',
        level: 300,
        ranks: [rank()],
        live: null,
        problem: null,
      },
    ];

    expect(
      lolStatsService.rankLineOf(history, { account: 'Sladamos#EUNE', queue: 'SOLO' }),
    ).toHaveLength(4);
    expect(lolStatsService.bestAccount(accounts, 'SOLO')?.riotId).toBe('Sladamos#EUNE');
    expect(lolStatsService.bestAccount([], 'SOLO')).toBeNull();
    expect(
      lolStatsService.changeOf(history, { account: 'Sladamos#EUNE', queue: 'SOLO' }, NOW),
    ).toBe(133);
    expect(
      lolStatsService.changeOf(history, { account: 'Chomik#2137', queue: 'SOLO' }, NOW),
    ).toBeNull();
  });

  it('names a rank score shortly', () => {
    expect(lolStatsService.scoreOf(rank())).toBe(1383);
    expect(lolStatsService.scoreOf(rank({ tier: 'MASTER', division: '', points: 40 }))).toBe(2840);
    expect(lolStatsService.tierLabel(1383)).toBe('G3');
    expect(lolStatsService.tierLabel(1200)).toBe('G4');
    expect(lolStatsService.tierLabel(2840)).toBe('M');
  });
});
