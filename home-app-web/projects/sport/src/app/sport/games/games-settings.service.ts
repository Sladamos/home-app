import { Injectable, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { Observable, tap } from 'rxjs';
import { GameKey, GamesSettings, LolAccount } from '../data/games-models';
import { messageKeyOf } from '../shared/problem-message';
import { GamesApiService } from './games-api.service';

@Injectable({ providedIn: 'root' })
export class GamesSettingsService {
  private readonly gamesApiService = inject(GamesApiService);
  private readonly toastService = inject(ToastService);
  private readonly kept = signal<GamesSettings | null>(null);

  readonly settings = this.kept.asReadonly();

  refresh(): Observable<GamesSettings> {
    return this.gamesApiService.settings().pipe(tap((settings) => this.kept.set(settings)));
  }

  knows(key: GameKey): boolean {
    return this.kept()?.keys.includes(key) ?? false;
  }

  keepKey(key: GameKey, value: string): void {
    const trimmed = value.trim();
    if (!trimmed) {
      return;
    }
    this.keep(this.gamesApiService.keepKey(key, trimmed), 'sport.games.keyKept');
  }

  forgetKey(key: GameKey): void {
    this.keep(this.gamesApiService.forgetKey(key), 'sport.games.keyForgotten');
  }

  connectSteam(profile: string): void {
    const trimmed = profile.trim();
    if (!trimmed) {
      return;
    }
    this.keep(this.gamesApiService.connectSteam(trimmed), 'sport.games.steamKept');
  }

  forgetSteam(): void {
    this.gamesApiService.forgetSteam().subscribe({
      next: () => this.kept.update((settings) => settings && { ...settings, steamId: null }),
      error: (problem: unknown) => this.toastService.show({ messageKey: messageKeyOf(problem) }),
    });
  }

  addLolAccount(account: LolAccount): void {
    const riotId = account.riotId.trim();
    const accounts = this.kept()?.lolAccounts ?? [];
    if (!riotId) {
      return;
    }
    if (accounts.some((known) => known.riotId.toLowerCase() === riotId.toLowerCase())) {
      this.toastService.show({ messageKey: 'sport.games.accountTwice' });
      return;
    }
    const kept = [...accounts, { riotId, server: account.server }];
    this.keep(this.gamesApiService.keepLolAccounts(kept), 'sport.games.accountKept');
  }

  removeLolAccount(riotId: string): void {
    const accounts = this.kept()?.lolAccounts ?? [];
    const kept = accounts.filter((known) => known.riotId !== riotId);
    this.keep(this.gamesApiService.keepLolAccounts(kept), 'sport.games.accountRemoved');
  }

  private keep(answer: Observable<GamesSettings>, doneKey: string): void {
    answer.subscribe({
      next: (settings) => {
        this.kept.set(settings);
        this.toastService.show({ messageKey: doneKey });
      },
      error: (problem: unknown) => this.toastService.show({ messageKey: messageKeyOf(problem) }),
    });
  }
}
