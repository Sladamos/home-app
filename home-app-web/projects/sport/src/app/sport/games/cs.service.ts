import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { CsMatch, CsRecord } from '../data/games-models';
import { CsSourceChoice, CsStatsService } from './cs-stats.service';
import { GameReading } from './game-reading';
import { GamesApiService } from './games-api.service';
import { GamesSettingsService } from './games-settings.service';

@Injectable({ providedIn: 'root' })
export class CsService {
  private readonly gamesApiService = inject(GamesApiService);
  private readonly gamesSettingsService = inject(GamesSettingsService);
  private readonly csStatsService = inject(CsStatsService);
  private readonly toastService = inject(ToastService);
  private readonly readFor = signal<string | null>(null);

  readonly reading = new GameReading<CsRecord>(this.toastService);
  readonly source = signal<CsSourceChoice>('ALL');
  readonly opened = signal<CsMatch | null>(null);

  readonly steamId = computed(() => this.gamesSettingsService.settings()?.steamId ?? null);
  readonly sources = computed(() => {
    const matches = this.reading.record()?.matches ?? [];
    return [...new Set(matches.map((match) => match.source))];
  });
  readonly matches = computed(() => {
    const matches = this.reading.record()?.matches ?? [];
    return this.csStatsService.matchesOf(matches, this.source());
  });

  open(): void {
    const steamId = this.steamId();
    if (!steamId) {
      return;
    }
    const stale = this.readFor() !== steamId;
    if (stale || (!this.reading.record() && this.reading.state() === 'IDLE')) {
      this.refresh();
    }
  }

  refresh(): void {
    if (this.reading.state() === 'READING') {
      return;
    }
    this.readFor.set(this.steamId());
    this.reading.read(this.gamesApiService.cs());
  }
}
