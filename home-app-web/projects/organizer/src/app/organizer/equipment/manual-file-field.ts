import { ChangeDetectionStrategy, Component, inject, model } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ManualFileService } from '../manual/manual-file.service';
import { DraftManualFile } from './equipment-models';

@Component({
  selector: 'app-manual-file-field',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (value(); as file) {
        <div class="pinned" data-testid="draft-manual">
          <app-icon name="file" />
          <span>
            {{ file.name }}<small>{{ t('organizer.manual.onlyHere') }}</small>
          </span>
          <button
            type="button"
            data-testid="remove-manual"
            [attr.aria-label]="t('organizer.manual.removeFile')"
            [attr.title]="t('organizer.manual.removeFile')"
            (click)="value.set(null)"
          >
            <app-icon name="close" />
          </button>
        </div>
      } @else {
        <button type="button" class="btn" data-testid="add-manual" (click)="chosen.click()">
          <app-icon name="plus" />{{ t('organizer.manual.addFile') }}
        </button>
      }
      <input
        #chosen
        type="file"
        accept="application/pdf"
        hidden
        data-testid="manual-file"
        [attr.aria-label]="t('organizer.manual.addFile')"
        (change)="choose(chosen)"
      />
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ManualFileField {
  private readonly manualFileService = inject(ManualFileService);

  readonly value = model.required<DraftManualFile | null>();

  protected choose(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.add(file);
    }
  }

  add(file: File): void {
    const manual = this.manualFileService.manualOf(file);
    if (manual) {
      this.value.set(manual);
    }
  }
}
