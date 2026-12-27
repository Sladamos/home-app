import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { ChessGames } from './chess-games';
import { ChessStatsService } from './chess-stats.service';
import { ChessState } from './chess-state';
import { ChessTop } from './chess-top';
import { ChessService } from './chess.service';

const NEWEST_GAMES = 12;
const STREAK_KEYS = {
  WIN: 'sport.chess.streak.WIN',
  DRAW: 'sport.chess.streak.DRAW',
  LOSS: 'sport.chess.streak.LOSS',
} as const;

@Component({
  selector: 'app-chess-page',
  imports: [ChessGames, ChessState, ChessTop, LineChart, TranslocoDirective],
  templateUrl: './chess-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChessPage implements OnInit {
  private readonly chessStatsService = inject(ChessStatsService);
  private readonly translocoService = inject(TranslocoService);
  protected readonly chessService = inject(ChessService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly rating = computed(() =>
    this.chessService
      .record()
      ?.ratings.find((one) => one.timeClass === this.chessService.timeClass()),
  );
  protected readonly change = computed(() => {
    const record = this.chessService.record();
    return this.chessStatsService.changeOf(this.chessService.games(), record?.readAt ?? '');
  });
  protected readonly wins = computed(() =>
    this.chessStatsService.winsOf(this.chessService.games()),
  );
  protected readonly newest = computed(() =>
    this.chessStatsService.newest(this.chessService.games(), NEWEST_GAMES),
  );
  protected readonly series = computed<readonly ChartSeries[]>(() => {
    const games = this.chessService.games();
    if (games.length < 2) {
      return [];
    }
    const points = games.map((game) => ({
      x: Date.parse(game.playedAt),
      y: game.rating,
      label: `${this.localFormatService.shortDate(game.playedAt.slice(0, 10))}: ${game.rating}`,
    }));
    const name = this.translocoService.translate('sport.chess.rating');
    return [{ name, colour: 'var(--chess)', points, dots: games.length <= 60 }];
  });

  protected readonly streakKeys = STREAK_KEYS;
  protected readonly ratingLabel = (value: number): string => this.localFormatService.number(value);
  protected readonly dayLabel = (time: number): string =>
    this.localFormatService.dayAndMonth(new Date(time).toISOString().slice(0, 10));

  ngOnInit(): void {
    this.chessService.open();
  }

  protected signed(change: number): string {
    return change > 0 ? `+${change}` : change < 0 ? `−${Math.abs(change)}` : '0';
  }
}
