import { TestBed } from '@angular/core/testing';
import { CsMatch } from '../data/games-models';
import { CsStatsService } from './cs-stats.service';

const NOW = '2027-01-02T12:00:00Z';
const DAY = 86_400_000;

function match(daysAgo: number, more: Partial<CsMatch> = {}): CsMatch {
  return {
    id: `m${daysAgo}`,
    finishedAt: new Date(Date.parse(NOW) - daysAgo * DAY).toISOString(),
    source: 'PREMIER',
    map: 'Mirage',
    outcome: 'WIN',
    ownScore: 13,
    otherScore: 9,
    kills: 20,
    deaths: 10,
    assists: 4,
    damagePerRound: 80,
    headshotShare: 40,
    rank: 15000,
    rankChange: null,
    players: [],
    ...more,
  };
}

describe('CsStatsService', () => {
  let csStatsService: CsStatsService;

  beforeEach(() => {
    csStatsService = TestBed.inject(CsStatsService);
  });

  it('keeps the matches of the chosen source', () => {
    const matches = [match(1), match(2, { source: 'FACEIT' }), match(3)];

    expect(csStatsService.matchesOf(matches, 'ALL')).toHaveLength(3);
    expect(csStatsService.matchesOf(matches, 'FACEIT').map((one) => one.id)).toEqual(['m2']);
  });

  it('sums up wins, kills per death, damage and headshots', () => {
    const summary = csStatsService.summaryOf([
      match(1),
      match(2, { outcome: 'LOSS', kills: 10, deaths: 20, damagePerRound: 60, headshotShare: 30 }),
      match(3, { outcome: 'TIE' }),
      match(4),
    ]);

    expect(summary).toEqual({
      matches: 4,
      winShare: 50,
      killsPerDeath: 1.4,
      damagePerRound: 75,
      headshotShare: 38,
    });
    expect(csStatsService.summaryOf([])).toEqual({
      matches: 0,
      winShare: 0,
      killsPerDeath: 0,
      damagePerRound: 0,
      headshotShare: 0,
    });
  });

  it('lists maps from the weakest', () => {
    const maps = csStatsService.mapsOf([
      match(1, { map: 'Nuke', outcome: 'LOSS' }),
      match(2, { map: 'Nuke' }),
      match(3, { map: 'Mirage' }),
      match(4, { map: 'Inferno', outcome: 'LOSS', kills: 5 }),
    ]);

    expect(maps.map((one) => one.map)).toEqual(['Inferno', 'Nuke', 'Mirage']);
    expect(maps[1]).toEqual({ map: 'Nuke', matches: 2, winShare: 50, killsPerDeath: 2 });
  });

  it('draws the rank of one source oldest first and finds its change of a month', () => {
    const matches = [
      match(1, { rank: 15400 }),
      match(2, { source: 'FACEIT', rank: 1321 }),
      match(10, { rank: null }),
      match(31, { rank: 14900 }),
      match(45, { rank: 14000 }),
    ];

    expect(csStatsService.rankLineOf(matches, 'PREMIER').map((one) => one.rank)).toEqual([
      14000, 14900, 15400,
    ]);
    expect(csStatsService.changeOf(matches, { source: 'PREMIER', now: NOW })).toBe(500);
    expect(csStatsService.changeOf(matches, { source: 'FACEIT', now: NOW })).toBeNull();
  });

  it('tells how much ELO the next FACEIT level needs', () => {
    expect(csStatsService.toNextLevel(6, 1321)).toBe(30);
    expect(csStatsService.toNextLevel(1, 420)).toBe(81);
    expect(csStatsService.toNextLevel(10, 2400)).toBeNull();
  });

  it('puts a Premier rating in its colour band', () => {
    expect(csStatsService.premierBand(3000)).toBe(0);
    expect(csStatsService.premierBand(14862)).toBe(2);
    expect(csStatsService.premierBand(15000)).toBe(3);
    expect(csStatsService.premierBand(31000)).toBe(6);
  });
});
