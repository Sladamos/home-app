import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { SettingsBox } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChessLoginField } from './chess-login-field';
import { ChessService } from './chess.service';

@Component({
  selector: 'app-chess-settings',
  imports: [ChessLoginField, SettingsBox, TranslocoDirective],
  template: `
    <app-settings-box
      *transloco="let t"
      data-testid="chess-settings"
      [heading]="t('sport.side.chess')"
    >
      <div class="chess-setting-row">
        <span>{{ t('sport.chess.login') }}</span>
        <span class="chess-setting">
          <app-chess-login-field />
          @if (chessService.login()) {
            <button
              type="button"
              class="btn"
              data-testid="chess-forget"
              (click)="chessService.forget()"
            >
              {{ t('sport.chess.forget') }}
            </button>
          }
        </span>
      </div>
    </app-settings-box>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChessSettings {
  protected readonly chessService = inject(ChessService);
}
