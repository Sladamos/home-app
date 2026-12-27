import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChessService } from './chess.service';

@Component({
  selector: 'app-chess-state',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (!chessService.login()) {
        <div class="empty" data-testid="chess-no-login">{{ t('sport.chess.noAccount') }}</div>
      } @else if (chessService.reading() === 'FAILED') {
        <div class="empty" data-testid="chess-failed">
          <strong>{{ t(chessService.problem() ?? 'sport.chess.unavailable') }}</strong>
          <button
            type="button"
            class="btn"
            data-testid="chess-retry"
            (click)="chessService.refresh()"
          >
            {{ t('sport.retry') }}
          </button>
        </div>
      } @else if (!chessService.record()) {
        <p class="count" role="status">{{ t('sport.chess.reading') }}</p>
      } @else if (!chessService.timeClasses().length) {
        <div class="empty" data-testid="chess-no-games">{{ t('sport.chess.noGames') }}</div>
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChessState {
  protected readonly chessService = inject(ChessService);
}
