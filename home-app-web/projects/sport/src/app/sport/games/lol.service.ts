import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { LolLiveGame, LolMatch, LolRecord, LolServer } from '../data/games-models';
import { GameReading } from './game-reading';
import { GamesApiService } from './games-api.service';
import { GamesSettingsService } from './games-settings.service';
import { LolChampionOrder, LolChoice, LolQueueChoice, LolStatsService } from './lol-stats.service';

export const LOL_QUEUE_CHOICES: readonly LolQueueChoice[] = [
  'SOLO',
  'FLEX',
  'ARAM',
  'NORMAL',
  'ARENA',
  'ALL',
];

export interface LolGameRef {
  readonly id: string;
  readonly server: LolServer;
}

@Injectable({ providedIn: 'root' })
export class LolService {
  private readonly gamesApiService = inject(GamesApiService);
  private readonly gamesSettingsService = inject(GamesSettingsService);
  private readonly lolStatsService = inject(LolStatsService);
  private readonly toastService = inject(ToastService);
  private readonly readFor = signal('');

  readonly reading = new GameReading<LolRecord>(this.toastService);
  readonly match = new GameReading<LolMatch>(this.toastService);
  readonly live = new GameReading<LolLiveGame>(this.toastService);
  readonly account = signal('ALL');
  readonly queue = signal<LolQueueChoice>('SOLO');
  readonly championOrder = signal<LolChampionOrder>('WORST');

  readonly accounts = computed(() => this.gamesSettingsService.settings()?.lolAccounts ?? []);
  readonly choice = computed<LolChoice>(() => {
    const chosen = this.account();
    const known = this.accounts().some((account) => account.riotId === chosen);
    return { account: known ? chosen : 'ALL', queue: this.queue() };
  });
  readonly games = computed(() => {
    const record = this.reading.record();
    return record ? this.lolStatsService.gamesOf(record.games, this.choice()) : [];
  });
  readonly shownAccounts = computed(() => {
    const record = this.reading.record();
    const account = this.choice().account;
    return (record?.accounts ?? []).filter(
      (state) => account === 'ALL' || state.riotId === account,
    );
  });

  open(): void {
    const wanted = this.wantedAccounts();
    if (!wanted) {
      return;
    }
    const stale = this.readFor() !== wanted;
    if (stale || (!this.reading.record() && this.reading.state() === 'IDLE')) {
      this.refresh();
    }
  }

  refresh(): void {
    if (this.reading.state() === 'READING') {
      return;
    }
    this.readFor.set(this.wantedAccounts());
    this.reading.read(this.gamesApiService.lol());
  }

  openMatch(game: LolGameRef): void {
    this.match.read(this.gamesApiService.lolMatch(game.id, game.server));
  }

  closeMatch(): void {
    this.match.clear();
  }

  openLive(riotId: string): void {
    this.live.read(this.gamesApiService.lolLive(riotId));
  }

  closeLive(): void {
    this.live.clear();
  }

  private wantedAccounts(): string {
    return this.accounts()
      .map((account) => `${account.server}|${account.riotId}`)
      .join(',');
  }
}
