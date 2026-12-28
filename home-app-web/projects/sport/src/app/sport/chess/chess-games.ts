import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChessGame } from '../data/sport-models';

@Component({
  selector: 'app-chess-games',
  imports: [TranslocoDirective],
  template: `
    <section class="table-card chess-games" *transloco="let t">
      <h3>{{ heading() }}</h3>
      <table data-testid="chess-games">
        <thead>
          <tr>
            <th scope="col">{{ t('sport.field.day') }}</th>
            <th scope="col">{{ t('sport.chess.colour') }}</th>
            <th scope="col">{{ t('sport.chess.opponent') }}</th>
            <th scope="col">{{ t('sport.chess.opening') }}</th>
            <th scope="col">{{ t('sport.chess.result') }}</th>
            <th scope="col" class="num">{{ t('sport.chess.rating') }}</th>
          </tr>
        </thead>
        <tbody>
          @for (game of games(); track game.address) {
            <tr data-testid="chess-game">
              <td>
                <a
                  class="row-open"
                  target="_blank"
                  rel="noopener"
                  [href]="game.address"
                  [attr.aria-label]="t('sport.chess.openGame', { opponent: game.opponent })"
                  >{{ localFormatService.shortDate(game.playedAt.slice(0, 10)) }}</a
                >
              </td>
              <td>{{ t('sport.chess.played.' + game.colour) }}</td>
              <td>
                {{ game.opponent }} <span class="chess-rating">{{ game.opponentRating }}</span>
              </td>
              <td>{{ game.opening || t('sport.chess.unknownOpening') }}</td>
              <td [class]="'chess-' + game.result">
                {{ t('sport.chess.results.' + game.result) }}
              </td>
              <td class="num">{{ game.rating }}</td>
            </tr>
          }
        </tbody>
      </table>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChessGames {
  readonly heading = input.required<string>();
  readonly games = input.required<readonly ChessGame[]>();

  protected readonly localFormatService = inject(LocalFormatService);
}
