import { Injectable } from '@angular/core';
import {
  LolAccountState,
  LolGame,
  LolQueue,
  LolRank,
  LolRankPoint,
  LolTier,
} from '../data/games-models';

const SUMMARY_GAMES = 20;
const FEWEST_CHAMPION_GAMES = 3;
const FEWEST_DUO_GAMES = 2;
const PERCENT = 100;
const HUNDREDTHS = 100;
const TENTHS = 10;
const SECONDS = 60;
const DAY = 86_400_000;
const CHANGE_DAYS = 30;
const TIERS: readonly LolTier[] = [
  'IRON',
  'BRONZE',
  'SILVER',
  'GOLD',
  'PLATINUM',
  'EMERALD',
  'DIAMOND',
  'MASTER',
  'GRANDMASTER',
  'CHALLENGER',
];
const DIVISIONS = ['IV', 'III', 'II', 'I'];
const TIER_POINTS = 400;
const DIVISION_POINTS = 100;
const MASTER = TIERS.indexOf('MASTER');

export type LolQueueChoice = LolQueue | 'ALL';
export type LolChampionOrder = 'WORST' | 'BEST';

export interface LolChoice {
  readonly account: string;
  readonly queue: LolQueueChoice;
}

export interface LolPositionShare {
  readonly position: string;
  readonly share: number;
}

export interface LolSummary {
  readonly count: number;
  readonly wins: number;
  readonly kills: number;
  readonly deaths: number;
  readonly assists: number;
  readonly kda: number;
  readonly results: readonly boolean[];
  readonly positions: readonly LolPositionShare[];
}

export interface LolPlayedChampion {
  readonly champion: string;
  readonly picture: string;
  readonly splash: string;
  readonly games: number;
  readonly winShare: number;
  readonly kda: number;
}

export interface LolChampionRow {
  readonly champion: string;
  readonly picture: string;
  readonly games: number;
  readonly wins: number;
  readonly winShare: number;
  readonly kda: number;
  readonly minionsPerMinute: number;
}

export interface LolDuo {
  readonly riotId: string;
  readonly icon: string;
  readonly games: number;
  readonly winShare: number;
  readonly kda: number;
  readonly lastAt: string;
}

@Injectable({ providedIn: 'root' })
export class LolStatsService {
  gamesOf(games: readonly LolGame[], choice: LolChoice): readonly LolGame[] {
    return games.filter(
      (game) =>
        (choice.account === 'ALL' || game.riotId === choice.account) &&
        (choice.queue === 'ALL' || game.queue === choice.queue),
    );
  }

  summaryOf(games: readonly LolGame[]): LolSummary {
    const last = games.slice(0, SUMMARY_GAMES);
    const count = last.length;
    const positions = new Map<string, number>();
    last.forEach((game) => positions.set(game.position, (positions.get(game.position) ?? 0) + 1));
    return {
      count,
      wins: last.filter((game) => game.win).length,
      kills: this.averageOf(last, (game) => game.kills),
      deaths: this.averageOf(last, (game) => game.deaths),
      assists: this.averageOf(last, (game) => game.assists),
      kda: this.kdaOf(last),
      results: [...last].reverse().map((game) => game.win),
      positions: [...positions.entries()]
        .sort((one, other) => other[1] - one[1])
        .map(([position, played]) => ({ position, share: this.shareOf(played, count) })),
    };
  }

  kdaOf(games: readonly LolGame[]): number {
    if (!games.length) {
      return 0;
    }
    const takedowns = games.reduce((sum, game) => sum + game.kills + game.assists, 0);
    const deaths = games.reduce((sum, game) => sum + game.deaths, 0);
    return Math.round((takedowns / Math.max(1, deaths)) * HUNDREDTHS) / HUNDREDTHS;
  }

  mostPlayed(games: readonly LolGame[], limit: number): readonly LolPlayedChampion[] {
    return [...this.byChampion(games).values()]
      .sort((one, other) => other.length - one.length)
      .slice(0, limit)
      .map((played) => ({
        champion: played[0].champion,
        picture: played[0].championPicture,
        splash: played[0].splash,
        games: played.length,
        winShare: this.shareOf(played.filter((game) => game.win).length, played.length),
        kda: this.kdaOf(played),
      }));
  }

  championsOf(games: readonly LolGame[], order: LolChampionOrder): readonly LolChampionRow[] {
    const direction = order === 'WORST' ? 1 : -1;
    return [...this.byChampion(games).values()]
      .filter((played) => played.length >= FEWEST_CHAMPION_GAMES)
      .map((played) => {
        const wins = played.filter((game) => game.win).length;
        const minutes = played.reduce((sum, game) => sum + game.seconds, 0) / SECONDS;
        const minions = played.reduce((sum, game) => sum + game.minions, 0);
        return {
          champion: played[0].champion,
          picture: played[0].championPicture,
          games: played.length,
          wins,
          winShare: this.shareOf(wins, played.length),
          kda: this.kdaOf(played),
          minionsPerMinute: minutes ? Math.round((minions / minutes) * TENTHS) / TENTHS : 0,
        };
      })
      .sort((one, other) => direction * (one.winShare - other.winShare) || other.games - one.games);
  }

  duosOf(games: readonly LolGame[]): readonly LolDuo[] {
    const together = new Map<string, { icon: string; games: LolGame[] }>();
    games.forEach((game) =>
      game.mates.forEach((mate) => {
        const known = together.get(mate.riotId) ?? { icon: mate.icon, games: [] };
        known.games.push(game);
        together.set(mate.riotId, known);
      }),
    );
    return [...together.entries()]
      .filter(([, duo]) => duo.games.length >= FEWEST_DUO_GAMES)
      .sort((one, other) => other[1].games.length - one[1].games.length)
      .map(([riotId, duo]) => ({
        riotId,
        icon: duo.icon,
        games: duo.games.length,
        winShare: this.shareOf(duo.games.filter((game) => game.win).length, duo.games.length),
        kda: this.kdaOf(duo.games),
        lastAt: duo.games.reduce((last, game) => (game.playedAt > last ? game.playedAt : last), ''),
      }));
  }

  rankLineOf(history: readonly LolRankPoint[], choice: LolChoice): readonly LolRankPoint[] {
    return history
      .filter((point) => point.riotId === choice.account && point.queue === choice.queue)
      .sort((one, other) => one.at.localeCompare(other.at));
  }

  bestAccount(accounts: readonly LolAccountState[], queue: LolQueue): LolAccountState | null {
    const ranked = accounts
      .map((account) => ({ account, rank: account.ranks.find((one) => one.queue === queue) }))
      .filter((found) => found.rank)
      .sort((one, other) => this.scoreOf(other.rank!) - this.scoreOf(one.rank!));
    return ranked[0]?.account ?? null;
  }

  changeOf(history: readonly LolRankPoint[], choice: LolChoice, now: string): number | null {
    const line = this.rankLineOf(history, choice);
    const monthAgo = new Date(Date.parse(now) - CHANGE_DAYS * DAY).toISOString();
    const before = line.filter((point) => point.at <= monthAgo).at(-1);
    const current = line.at(-1);
    return before && current ? current.score - before.score : null;
  }

  scoreOf(rank: LolRank): number {
    const tier = TIERS.indexOf(rank.tier);
    if (tier >= MASTER) {
      return MASTER * TIER_POINTS + rank.points;
    }
    return tier * TIER_POINTS + Math.max(0, DIVISIONS.indexOf(rank.division)) * DIVISION_POINTS + rank.points;
  }

  tierLabel(score: number): string {
    const tier = Math.min(MASTER, Math.floor(score / TIER_POINTS));
    const letter = TIERS[tier].charAt(0);
    if (tier >= MASTER) {
      return letter;
    }
    const division = Math.min(DIVISIONS.length - 1, Math.floor((score % TIER_POINTS) / DIVISION_POINTS));
    return `${letter}${DIVISIONS.length - division}`;
  }

  private byChampion(games: readonly LolGame[]): Map<string, LolGame[]> {
    const champions = new Map<string, LolGame[]>();
    games.forEach((game) => champions.set(game.champion, [...(champions.get(game.champion) ?? []), game]));
    return champions;
  }

  private averageOf(games: readonly LolGame[], value: (game: LolGame) => number): number {
    if (!games.length) {
      return 0;
    }
    return Math.round((games.reduce((sum, game) => sum + value(game), 0) / games.length) * TENTHS) / TENTHS;
  }

  private shareOf(part: number, whole: number): number {
    return whole ? Math.round((part * PERCENT) / whole) : 0;
  }
}
