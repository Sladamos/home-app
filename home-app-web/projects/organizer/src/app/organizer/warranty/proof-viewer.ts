import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  linkedSignal,
  output,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { WarrantyProof } from './warranty-models';

@Component({
  selector: 'app-proof-viewer',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  template: `
    <div
      class="viewer"
      role="dialog"
      aria-modal="true"
      tabindex="-1"
      data-testid="proof-viewer"
      [attr.aria-label]="shown().name"
      cdkTrapFocus
      [cdkTrapFocusAutoCapture]="true"
      (click)="closeOutside($event)"
      (keydown.escape)="closeByKey($event)"
      (keydown.arrowleft)="move(-1)"
      (keydown.arrowright)="move(1)"
      *transloco="let t"
    >
      @if (photos().length > 1) {
        <button
          type="button"
          class="icon-btn previous"
          data-testid="proof-previous"
          [attr.aria-label]="t('organizer.proof.previous')"
          [attr.title]="t('organizer.proof.previous')"
          (click)="move(-1)"
        >
          <app-icon name="back" />
        </button>
        <button
          type="button"
          class="icon-btn next"
          data-testid="proof-next"
          [attr.aria-label]="t('organizer.proof.next')"
          [attr.title]="t('organizer.proof.next')"
          (click)="move(1)"
        >
          <app-icon name="next" />
        </button>
      }
      <img data-testid="viewed-proof" [src]="shown().url" [alt]="shown().name" />
      <button
        type="button"
        class="icon-btn close"
        data-testid="proof-close"
        [attr.aria-label]="t('app.close')"
        [attr.title]="t('app.close')"
        (click)="closed.emit()"
      >
        <app-icon name="close" />
      </button>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProofViewer {
  readonly photos = input.required<readonly WarrantyProof[]>();
  readonly start = input.required<WarrantyProof>();
  readonly closed = output();

  private readonly shownId = linkedSignal(() => this.start().id);
  private readonly position = computed(() =>
    this.photos().findIndex(({ id }) => id === this.shownId()),
  );
  protected readonly shown = computed(() => this.photos()[this.position()] ?? this.start());

  protected move(step: number): void {
    const { length } = this.photos();
    if (length) {
      this.shownId.set(this.photos()[(this.position() + step + length) % length].id);
    }
  }

  protected closeOutside(event: Event): void {
    if (event.target === event.currentTarget) {
      this.closed.emit();
    }
  }

  protected closeByKey(event: Event): void {
    event.preventDefault();
    this.closed.emit();
  }
}
