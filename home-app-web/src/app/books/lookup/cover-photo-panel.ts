import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../../shared/app-icon';
import { CoverPaste } from './cover-paste';

@Component({
  selector: 'app-cover-photo-panel',
  imports: [A11yModule, AppIcon, CoverPaste, TranslocoDirective],
  templateUrl: './cover-photo-panel.html',
  host: { '(click)': 'onScrimClick($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CoverPhotoPanel {
  readonly searchWords = input.required<readonly (string | undefined)[]>();
  readonly picked = output<Blob>();
  readonly closed = output();

  protected chooseFile(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      this.picked.emit(file);
    }
  }

  protected close(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();
    this.closed.emit();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('lookup-scrim')) {
      this.close(event);
    }
  }
}
