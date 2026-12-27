import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChessLoginField } from './chess-login-field';
import { ChessService } from './chess.service';

@Component({
  selector: 'app-chess-top',
  imports: [ChessLoginField, TranslocoDirective],
  templateUrl: './chess-top.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChessTop {
  readonly heading = input.required<string>();

  protected readonly chessService = inject(ChessService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly colours = ['ALL', 'WHITE', 'BLACK'] as const;
}
