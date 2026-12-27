import { TestBed } from '@angular/core/testing';
import { ChessGame, ChessRecord, ChessResult } from '../data/sport-models';
import { ChessStatsService } from './chess-stats.service';

const NOW = '2026-12-27T12:00:00Z';

function game(daysAgo: number, result: ChessResult, more: Partial<ChessGame> = {}): ChessGame {
  return {
    playedAt: new Date(Date.parse(NOW) - daysAgo * 86_400_000).toISOString(),
    timeClass: 'RAPID',
    colour: 'WHITE',
    opponent: 'rival',
    opponentRating: 1200,
    rating: 1200,
    result,
    opening: 'Italian Game',
    address: `https://www.chess.com/game/live/${daysAgo}`,
    ...more,
  };
}

function record(games: readonly ChessGame[]): ChessRecord {
  return {
    login: 'Ola',
    readAt: NOW,
    ratings: [
      { timeClass: 'BLITZ', current: 950, best: null },
      { timeClass: 'RAPID', current: 1180, best: 1250 },
    ],
    tacticsHighest: 1740,
    games,
  };
}

describe('ChessStatsService', () => {
  let chessStatsService: ChessStatsService;

  beforeEach(() => {
    chessStatsService = TestBed.inject(ChessStatsService);
  });

  it('offers only the time classes the player has, in the chess.com order', () => {
    const games = [game(3, 'WIN', { timeClass: 'BULLET' })];

    expect(chessStatsService.timeClassesOf(record(games))).toEqual(['RAPID', 'BLITZ', 'BULLET']);
    expect(chessStatsService.timeClassesOf({ ...record([]), ratings: [] })).toEqual([]);
  });

  it('keeps the games of one time class and colour', () => {
    const games = [
      game(5, 'WIN'),
      game(4, 'LOSS', { colour: 'BLACK' }),
      game(3, 'WIN', { timeClass: 'BLITZ' }),
    ];

    expect(chessStatsService.gamesOf(record(games), 'RAPID', 'ALL').length).toBe(2);
    expect(
      chessStatsService.gamesOf(record(games), 'RAPID', 'BLACK').map((one) => one.result),
    ).toEqual(['LOSS']);
  });

  it('measures the change over 30 days from the last game before them', () => {
    const games = [
      game(40, 'WIN', { rating: 1100 }),
      game(31, 'WIN', { rating: 1120 }),
      game(20, 'LOSS', { rating: 1150 }),
      game(1, 'WIN', { rating: 1180 }),
    ];

    expect(chessStatsService.changeOf(games, NOW)).toEqual({ change: 60, games: 2 });
    expect(chessStatsService.changeOf(games.slice(2), NOW)).toEqual({ change: null, games: 2 });
    expect(chessStatsService.changeOf([], NOW)).toEqual({ change: null, games: 0 });
  });

  it('counts the share of wins and the same results in a row up to the newest game', () => {
    const games = [
      game(5, 'WIN'),
      game(4, 'LOSS'),
      game(3, 'DRAW'),
      game(2, 'WIN'),
      game(1, 'WIN'),
    ];
    const lost = [game(3, 'WIN'), game(2, 'LOSS'), game(1, 'LOSS'), game(0, 'LOSS')];

    expect(chessStatsService.winsOf(games)).toEqual({
      share: 60,
      games: 5,
      streak: { result: 'WIN', count: 2 },
    });
    expect(chessStatsService.winsOf(lost).streak).toEqual({ result: 'LOSS', count: 3 });
    expect(chessStatsService.winsOf([game(1, 'DRAW')]).streak).toEqual({
      result: 'DRAW',
      count: 1,
    });
    expect(chessStatsService.winsOf([])).toEqual({ share: 0, games: 0, streak: null });
  });

  it('lists openings with at least three games from the worst score', () => {
    const games = [
      ...['WIN', 'WIN', 'DRAW'].map((result, index) =>
        game(index + 1, result as ChessResult, { opening: 'Italian Game' }),
      ),
      ...['LOSS', 'LOSS', 'DRAW', 'WIN'].map((result, index) =>
        game(index + 10, result as ChessResult, { opening: 'Sicilian Defense' }),
      ),
      game(20, 'LOSS', { opening: 'Caro Kann' }),
      game(21, 'LOSS', { opening: 'Caro Kann' }),
      game(22, 'LOSS', { opening: '' }),
      game(23, 'LOSS', { opening: '' }),
      game(24, 'LOSS', { opening: '' }),
    ];

    expect(chessStatsService.openingsOf(games)).toEqual([
      { name: 'Sicilian Defense', games: 4, wins: 1, draws: 1, losses: 2, score: 37.5 },
      { name: 'Italian Game', games: 3, wins: 2, draws: 1, losses: 0, score: 83.3 },
    ]);
  });

  it('gives the newest games first, at most the asked number', () => {
    const games = [game(3, 'WIN'), game(2, 'LOSS'), game(1, 'DRAW')];

    expect(chessStatsService.newest(games, 2).map((one) => one.result)).toEqual(['DRAW', 'LOSS']);
  });
});
