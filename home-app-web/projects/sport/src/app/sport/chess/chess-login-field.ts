import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChessService } from './chess.service';

@Component({
  selector: 'app-chess-login-field',
  imports: [TranslocoDirective],
  template: `
    <form class="chess-login" *transloco="let t" (submit)="$event.preventDefault(); use()">
      <input
        class="in"
        type="text"
        name="chessLogin"
        autocomplete="off"
        spellcheck="false"
        maxlength="25"
        data-testid="chess-login"
        [attr.aria-label]="t('sport.chess.login')"
        [placeholder]="t('sport.chess.login')"
        [value]="typed()"
        (input)="typed.set($any($event.target).value)"
        (change)="keep()"
      />
      <button
        type="submit"
        class="btn primary"
        data-testid="chess-connect"
        [disabled]="chessService.reading() === 'READING'"
      >
        @if (chessService.reading() === 'READING') {
          {{ t('sport.chess.reading') }}
        } @else if (same()) {
          {{ t('sport.chess.refresh') }}
        } @else {
          {{ t('sport.chess.connect') }}
        }
      </button>
    </form>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChessLoginField {
  protected readonly chessService = inject(ChessService);
  protected readonly typed = linkedSignal(() => this.chessService.login() ?? '');
  protected readonly same = computed(
    () => !!this.chessService.login() && this.typed().trim() === this.chessService.login(),
  );

  protected use(): void {
    if (this.same()) {
      this.chessService.refresh();
      return;
    }
    this.chessService.connect(this.typed());
  }

  protected keep(): void {
    if (!this.same() && this.typed().trim()) {
      this.chessService.connect(this.typed());
    }
  }
}
