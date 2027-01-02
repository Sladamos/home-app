import { Injectable } from '@angular/core';
import { CsMatch, CsSource } from '../data/games-models';

const PERCENT = 100;
const HUNDREDTHS = 100;
const DAY = 86_400_000;
const CHANGE_DAYS = 30;
const FACEIT_STARTS = [100, 501, 751, 901, 1051, 1201, 1351, 1531, 1751, 2001];
const PREMIER_BAND = 5000;
const PREMIER_BANDS = 6;

export type CsSourceChoice = CsSource | 'ALL';

export interface CsSummary {
  readonly matches: number;
  readonly winShare: number;
  readonly killsPerDeath: number;
  readonly damagePerRound: number;
  readonly headshotShare: number;
}

export interface CsMapRow {
  readonly map: string;
  readonly matches: number;
  readonly winShare: number;
  readonly killsPerDeath: number;
}

export interface CsRankQuestion {
  readonly source: CsSource;
  readonly now: string;
}

@Injectable({ providedIn: 'root' })
export class CsStatsService {
  matchesOf(matches: readonly CsMatch[], source: CsSourceChoice): readonly CsMatch[] {
    return source === 'ALL' ? matches : matches.filter((match) => match.source === source);
  }

  summaryOf(matches: readonly CsMatch[]): CsSummary {
    const count = matches.length;
    if (!count) {
      return { matches: 0, winShare: 0, killsPerDeath: 0, damagePerRound: 0, headshotShare: 0 };
    }
    return {
      matches: count,
      winShare: Math.round(
        (matches.filter((match) => match.outcome === 'WIN').length * PERCENT) / count,
      ),
      killsPerDeath: this.killsPerDeathOf(matches),
      damagePerRound: Math.round(
        matches.reduce((sum, match) => sum + match.damagePerRound, 0) / count,
      ),
      headshotShare: Math.round(
        matches.reduce((sum, match) => sum + match.headshotShare, 0) / count,
      ),
    };
  }

  mapsOf(matches: readonly CsMatch[]): readonly CsMapRow[] {
    const maps = new Map<string, CsMatch[]>();
    matches.forEach((match) => maps.set(match.map, [...(maps.get(match.map) ?? []), match]));
    return [...maps.entries()]
      .map(([map, played]) => ({
        map,
        matches: played.length,
        winShare: Math.round(
          (played.filter((match) => match.outcome === 'WIN').length * PERCENT) / played.length,
        ),
        killsPerDeath: this.killsPerDeathOf(played),
      }))
      .sort((one, other) => one.winShare - other.winShare || other.matches - one.matches);
  }

  rankLineOf(matches: readonly CsMatch[], source: CsSource): readonly CsMatch[] {
    return matches
      .filter((match) => match.source === source && match.rank !== null)
      .sort((one, other) => one.finishedAt.localeCompare(other.finishedAt));
  }

  changeOf(matches: readonly CsMatch[], question: CsRankQuestion): number | null {
    const line = this.rankLineOf(matches, question.source);
    const monthAgo = new Date(Date.parse(question.now) - CHANGE_DAYS * DAY).toISOString();
    const before = line.filter((match) => match.finishedAt <= monthAgo).at(-1);
    const current = line.at(-1);
    return before && current ? current.rank! - before.rank! : null;
  }

  toNextLevel(level: number, elo: number): number | null {
    const next = FACEIT_STARTS[level];
    return next === undefined ? null : Math.max(0, next - elo);
  }

  premierBand(rating: number): number {
    return Math.min(PREMIER_BANDS, Math.floor(rating / PREMIER_BAND));
  }

  private killsPerDeathOf(matches: readonly CsMatch[]): number {
    const kills = matches.reduce((sum, match) => sum + match.kills, 0);
    const deaths = matches.reduce((sum, match) => sum + match.deaths, 0);
    return Math.round((kills / Math.max(1, deaths)) * HUNDREDTHS) / HUNDREDTHS;
  }
}
