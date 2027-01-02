import { Injectable, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { Observable, finalize, tap } from 'rxjs';
import { GameKey, GamesSettings, LolAccount } from '../data/games-models';
import { messageKeyOf } from '../shared/problem-message';
import { GamesApiService } from './games-api.service';

interface SettingsChange {
  readonly what: string;
  readonly answer: Observable<GamesSettings>;
  readonly doneKey: string;
}

@Injectable({ providedIn: 'root' })
export class GamesSettingsService {
  private readonly gamesApiService = inject(GamesApiService);
  private readonly toastService = inject(ToastService);
  private readonly kept = signal<GamesSettings | null>(null);
  private readonly sending = new Set<string>();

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
    this.keep({
      what: `key:${key}:${trimmed}`,
      answer: this.gamesApiService.keepKey(key, trimmed),
      doneKey: 'sport.games.keyKept',
    });
  }

  forgetKey(key: GameKey): void {
    this.keep({
      what: `forget:${key}`,
      answer: this.gamesApiService.forgetKey(key),
      doneKey: 'sport.games.keyForgotten',
    });
  }

  connectSteam(profile: string): void {
    const trimmed = profile.trim();
    if (!trimmed) {
      return;
    }
    this.keep({
      what: `steam:${trimmed}`,
      answer: this.gamesApiService.connectSteam(trimmed),
      doneKey: 'sport.games.steamKept',
    });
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
    this.keep({
      what: `lol:${JSON.stringify(kept)}`,
      answer: this.gamesApiService.keepLolAccounts(kept),
      doneKey: 'sport.games.accountKept',
    });
  }

  removeLolAccount(riotId: string): void {
    const accounts = this.kept()?.lolAccounts ?? [];
    const kept = accounts.filter((known) => known.riotId !== riotId);
    this.keep({
      what: `lol:${JSON.stringify(kept)}`,
      answer: this.gamesApiService.keepLolAccounts(kept),
      doneKey: 'sport.games.accountRemoved',
    });
  }

  private keep({ what, answer, doneKey }: SettingsChange): void {
    if (this.sending.has(what)) {
      return;
    }
    this.sending.add(what);
    answer.pipe(finalize(() => this.sending.delete(what))).subscribe({
      next: (settings) => {
        this.kept.set(settings);
        this.toastService.show({ messageKey: doneKey });
      },
      error: (problem: unknown) => this.toastService.show({ messageKey: messageKeyOf(problem) }),
    });
  }
}
