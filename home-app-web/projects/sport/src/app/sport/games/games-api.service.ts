import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  SportCsHabitView,
  SportCsMatchView,
  SportCsView,
  SportGamesSettingsView,
  SportLolAccountStateView,
  SportLolBuildAdviceView,
  SportLolGameView,
  SportLolLiveGameView,
  SportLolMatchView,
  SportLolOptionalItemView,
  SportLolRankView,
  SportLolView,
} from '../../api/sport';
import {
  CsHabit,
  CsHabitName,
  CsHabitTrend,
  CsMatch,
  CsRecord,
  GamesSettings,
  LolAccount,
  LolAccountState,
  LolGame,
  LolBuildAdvice,
  LolLiveGame,
  LolMatch,
  LolOptionalItem,
  LolRank,
  LolRecord,
  LolServer,
} from '../data/games-models';

const API = '/api/sport';

function known<T>(value: T | null | undefined): T | null {
  return value ?? null;
}

@Injectable({ providedIn: 'root' })
export class GamesApiService {
  private readonly httpClient = inject(HttpClient);

  settings(): Observable<GamesSettings> {
    const view = this.httpClient.get<SportGamesSettingsView>(`${API}/games-settings`);
    return view.pipe(map((settings) => this.settingsOf(settings)));
  }

  connectSteam(profile: string): Observable<GamesSettings> {
    const view = this.httpClient.put<SportGamesSettingsView>(`${API}/cs-account`, { profile });
    return view.pipe(map((settings) => this.settingsOf(settings)));
  }

  forgetSteam(): Observable<unknown> {
    return this.httpClient.delete(`${API}/cs-account`);
  }

  keepLolAccounts(accounts: readonly LolAccount[]): Observable<GamesSettings> {
    const view = this.httpClient.put<SportGamesSettingsView>(`${API}/lol-accounts`, { accounts });
    return view.pipe(map((settings) => this.settingsOf(settings)));
  }

  cs(): Observable<CsRecord> {
    const view = this.httpClient.get<SportCsView>(`${API}/cs`);
    return view.pipe(map((record) => this.csOf(record)));
  }

  lol(): Observable<LolRecord> {
    const view = this.httpClient.get<SportLolView>(`${API}/lol`);
    return view.pipe(map((record) => this.lolOf(record)));
  }

  lolMatch(gameId: string, server: LolServer): Observable<LolMatch> {
    const params = new HttpParams().set('server', server);
    const view = this.httpClient.get<SportLolMatchView>(
      `${API}/lol-games/${encodeURIComponent(gameId)}`,
      { params },
    );
    return view.pipe(
      map((match) => ({
        ...match,
        players: match.players.map((player) => ({ ...player, rank: this.rankOf(player.rank) })),
        build: this.buildOf(match.build),
      })),
    );
  }

  lolLive(riotId: string): Observable<LolLiveGame> {
    const params = new HttpParams().set('riotId', riotId);
    const view = this.httpClient.get<SportLolLiveGameView>(`${API}/lol-live`, { params });
    return view.pipe(
      map((live) => ({
        ...live,
        players: live.players.map((player) => ({
          ...player,
          rank: this.rankOf(player.rank),
          winShare: known(player.winShare),
        })),
        build: this.buildOf(live.build),
      })),
    );
  }

  private buildOf(view: SportLolBuildAdviceView | null | undefined): LolBuildAdvice | null {
    if (!view) {
      return null;
    }
    const optional = (item: SportLolOptionalItemView): LolOptionalItem => ({
      ...item,
      against: known(item.against),
    });
    return {
      ...view,
      rival: known(view.rival),
      builds: view.builds.map((build) => ({ ...build, boots: known(build.boots) })),
      defensive: view.defensive.map(optional),
      offensive: view.offensive.map(optional),
      yours: view.yours ? { ...view.yours, missed: view.yours.missed.map(optional) } : null,
    };
  }

  private settingsOf(view: SportGamesSettingsView): GamesSettings {
    return { ...view, steamId: known(view.steamId) };
  }

  private csOf(view: SportCsView): CsRecord {
    const ranks = view.ranks
      ? {
          premier: known(view.ranks.premier),
          premierBest: known(view.ranks.premierBest),
          faceitLevel: known(view.ranks.faceitLevel),
          faceitElo: known(view.ranks.faceitElo),
          skills: known(view.ranks.skills),
        }
      : null;
    return {
      ...view,
      lifetime: known(view.lifetime),
      killsPerDeathChange: known(view.killsPerDeathChange),
      ranks,
      matches: view.matches.map((match) => this.csMatchOf(match)),
      habits: {
        proPlayers: view.habits.proPlayers,
        weaknesses: view.habits.weaknesses.map((habit) => this.csHabitOf(habit)),
        strengths: view.habits.strengths.map((habit) => this.csHabitOf(habit)),
      },
    };
  }

  private csHabitOf(view: SportCsHabitView): CsHabit {
    return {
      ...view,
      habit: view.habit as CsHabitName,
      trend: view.trend as CsHabitTrend,
      pro: known(view.pro),
    };
  }

  private csMatchOf(view: SportCsMatchView): CsMatch {
    return { ...view, rank: known(view.rank), rankChange: known(view.rankChange) };
  }

  private lolOf(view: SportLolView): LolRecord {
    return {
      ...view,
      accounts: view.accounts.map((account) => this.accountOf(account)),
      games: view.games.map((game) => this.gameOf(game)),
    };
  }

  private accountOf(view: SportLolAccountStateView): LolAccountState {
    return {
      ...view,
      level: known(view.level),
      live: known(view.live),
      problem: known(view.problem),
      ranks: view.ranks.map((rank) => this.rankOf(rank)!),
    };
  }

  private gameOf(view: SportLolGameView): LolGame {
    return {
      ...view,
      points: known(view.points),
      badge: known(view.badge),
      multikill: known(view.multikill),
    };
  }

  private rankOf(view: SportLolRankView | null | undefined): LolRank | null {
    return view ? { ...view } : null;
  }
}
