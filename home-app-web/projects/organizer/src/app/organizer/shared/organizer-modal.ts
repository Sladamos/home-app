import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';

export type ModalSize = 'small' | 'narrow' | 'wide';

@Component({
  selector: 'app-organizer-modal',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  template: `
    <div class="scrim" *transloco="let t">
      <div
        class="dialog"
        role="dialog"
        aria-modal="true"
        [class]="size()"
        [attr.aria-label]="heading()"
        [attr.data-testid]="testId()"
        cdkTrapFocus
        [cdkTrapFocusAutoCapture]="true"
      >
        <div class="d-head">
          @if (headingShown()) {
            <h2 [class.struck]="struck()">{{ heading() }}</h2>
          }
          <ng-content select="[dialogHead]" />
          <button
            type="button"
            class="icon-btn"
            data-testid="dialog-close"
            [attr.aria-label]="t('app.close')"
            [attr.title]="t('app.close')"
            (click)="closed.emit()"
          >
            <app-icon name="close" />
          </button>
        </div>
        <ng-content />
      </div>
    </div>
  `,
  host: {
    '(click)': 'onScrimClick($event)',
    '(document:keydown.escape)': 'onEscape($event)',
    '(window:beforeunload)': 'warnBeforeUnload($event)',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OrganizerModal {
  readonly heading = input.required<string>();
  readonly testId = input.required<string>();
  readonly headingShown = input(true);
  readonly struck = input(false);
  readonly size = input<ModalSize>('small');
  readonly changed = input(false);
  readonly closed = output();

  protected onEscape(event: Event): void {
    if (event.defaultPrevented) {
      return;
    }
    event.preventDefault();
    this.closed.emit();
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.changed()) {
      event.preventDefault();
    }
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('scrim')) {
      this.closed.emit();
    }
  }
}
