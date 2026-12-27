import { Injectable } from '@angular/core';
import {
  CHESS_TIME_CLASSES,
  ChessColour,
  ChessGame,
  ChessRecord,
  ChessResult,
  ChessTimeClass,
} from '../data/sport-models';

const DAY = 86_400_000;
const CHANGE_DAYS = 30;
const FEWEST_OPENING_GAMES = 3;
const MOST_OPENINGS = 20;
const PERCENT = 100;
const SCORE_PLACES = 10;

export type ChessColourChoice = ChessColour | 'ALL';

export interface ChessChange {
  readonly change: number | null;
  readonly games: number;
}

export interface ChessStreak {
  readonly result: ChessResult;
  readonly count: number;
}

export interface ChessWins {
  readonly share: number;
  readonly games: number;
  readonly streak: ChessStreak | null;
}

export interface ChessOpeningScore {
  readonly name: string;
  readonly games: number;
  readonly wins: number;
  readonly draws: number;
  readonly losses: number;
  readonly score: number;
}

@Injectable({ providedIn: 'root' })
export class ChessStatsService {
  timeClassesOf(record: ChessRecord): readonly ChessTimeClass[] {
    const present = new Set([
      ...record.ratings.map((rating) => rating.timeClass),
      ...record.games.map((game) => game.timeClass),
    ]);
    return CHESS_TIME_CLASSES.filter((timeClass) => present.has(timeClass));
  }

  gamesOf(
    record: ChessRecord,
    timeClass: ChessTimeClass,
    colour: ChessColourChoice,
  ): readonly ChessGame[] {
    return record.games.filter(
      (game) => game.timeClass === timeClass && (colour === 'ALL' || game.colour === colour),
    );
  }

  changeOf(games: readonly ChessGame[], now: string): ChessChange {
    const since = Date.parse(now) - CHANGE_DAYS * DAY;
    const before = games.filter((game) => Date.parse(game.playedAt) < since);
    const recent = games.length - before.length;
    const last = games.at(-1);
    const start = before.at(-1);
    return { change: last && start ? last.rating - start.rating : null, games: recent };
  }

  winsOf(games: readonly ChessGame[]): ChessWins {
    const wins = games.filter((game) => game.result === 'WIN').length;
    return {
      share: games.length ? Math.round((wins / games.length) * PERCENT) : 0,
      games: games.length,
      streak: this.streakOf(games),
    };
  }

  openingsOf(games: readonly ChessGame[]): readonly ChessOpeningScore[] {
    const named = games.filter((game) => game.opening);
    const names = [...new Set(named.map((game) => game.opening))];
    return names
      .map((name) =>
        this.scoreOf(
          name,
          named.filter((game) => game.opening === name),
        ),
      )
      .filter((opening) => opening.games >= FEWEST_OPENING_GAMES)
      .sort((first, second) => first.score - second.score || second.games - first.games)
      .slice(0, MOST_OPENINGS);
  }

  newest(games: readonly ChessGame[], count: number): readonly ChessGame[] {
    return [...games].reverse().slice(0, count);
  }

  private streakOf(games: readonly ChessGame[]): ChessStreak | null {
    const newest = games.at(-1);
    if (!newest) {
      return null;
    }
    const fromNewest = [...games].reverse();
    const firstOther = fromNewest.findIndex((game) => game.result !== newest.result);
    return { result: newest.result, count: firstOther === -1 ? games.length : firstOther };
  }

  private scoreOf(name: string, games: readonly ChessGame[]): ChessOpeningScore {
    const wins = games.filter((game) => game.result === 'WIN').length;
    const draws = games.filter((game) => game.result === 'DRAW').length;
    const score = ((wins + draws / 2) / games.length) * PERCENT;
    return {
      name,
      games: games.length,
      wins,
      draws,
      losses: games.length - wins - draws,
      score: Math.round(score * SCORE_PLACES) / SCORE_PLACES,
    };
  }
}
