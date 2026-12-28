import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChessGames } from './chess-games';
import { ChessOpeningScore, ChessStatsService } from './chess-stats.service';
import { ChessState } from './chess-state';
import { ChessTop } from './chess-top';
import { ChessService } from './chess.service';

const LISTED_GAMES = 12;
const LOW_SCORE = 45;
const HIGH_SCORE = 55;
const PERCENT = 100;

@Component({
  selector: 'app-openings-page',
  imports: [ChessGames, ChessState, ChessTop, TranslocoDirective],
  templateUrl: './openings-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OpeningsPage implements OnInit {
  private readonly chessStatsService = inject(ChessStatsService);
  protected readonly chessService = inject(ChessService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly openings = computed(() =>
    this.chessStatsService.openingsOf(this.chessService.games()),
  );
  protected readonly newest = computed(() =>
    this.chessStatsService.newest(this.chessService.games(), LISTED_GAMES),
  );

  ngOnInit(): void {
    this.chessService.open();
  }

  protected shareOf(count: number, opening: ChessOpeningScore): number {
    return (count / opening.games) * PERCENT;
  }

  protected scoreClassOf(opening: ChessOpeningScore): string {
    return opening.score < LOW_SCORE ? 'chess-LOSS' : opening.score > HIGH_SCORE ? 'chess-WIN' : '';
  }
}
