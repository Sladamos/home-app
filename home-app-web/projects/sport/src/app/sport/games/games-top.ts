import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { GameReadingState } from './game-reading';

@Component({
  selector: 'app-games-top',
  imports: [RouterLink, TranslocoDirective],
  template: `
    <div class="page-top" *transloco="let t">
      <h2>{{ heading() }}</h2>
      @if (readAt(); as at) {
        <span class="chess-read" data-testid="games-read-at">{{
          t('sport.chess.readAt', { at: localFormatService.dateAndTime(at) })
        }}</span>
      }
      <a class="btn" routerLink="/settings" data-testid="games-settings-link">{{
        t('sport.games.accountsAndKeys')
      }}</a>
      @if (connected()) {
        <button
          type="button"
          class="btn primary"
          data-testid="games-refresh"
          [disabled]="state() === 'READING'"
          (click)="refreshed.emit()"
        >
          {{ state() === 'READING' ? t('sport.chess.reading') : t('sport.chess.refresh') }}
        </button>
      }
    </div>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GamesTop {
  protected readonly localFormatService = inject(LocalFormatService);

  readonly heading = input.required<string>();
  readonly readAt = input.required<string | null>();
  readonly state = input.required<GameReadingState>();
  readonly connected = input.required<boolean>();
  readonly refreshed = output();
}
