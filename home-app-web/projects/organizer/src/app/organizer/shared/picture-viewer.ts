import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-picture-viewer',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  template: `
    <div
      class="viewer"
      role="dialog"
      aria-modal="true"
      tabindex="-1"
      data-testid="picture-viewer"
      cdkTrapFocus
      [cdkTrapFocusAutoCapture]="true"
      (click)="closeOutside($event)"
      (keydown.escape)="closeByKey($event)"
      *transloco="let t"
      [attr.aria-label]="t('organizer.page.block.picture')"
    >
      <img [src]="url()" [alt]="t('organizer.page.block.picture')" />
      <button
        type="button"
        class="icon-btn close"
        data-testid="picture-close"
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
export class PictureViewer {
  readonly url = input.required<string>();
  readonly closed = output();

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
