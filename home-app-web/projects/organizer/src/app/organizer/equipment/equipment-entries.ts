import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { EntryForm } from './entry-form';
import { EntryWritingService } from './entry-writing.service';
import { EquipmentEntry } from './equipment-models';

@Component({
  selector: 'app-equipment-entries',
  imports: [AppIcon, EntryForm, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (!entryWritingService.edited()) {
        <app-entry-form />
      }
      <ul class="entries">
        @for (entry of entries(); track entry.id) {
          <li data-testid="entry">
            @if (entryWritingService.edited() && entryWritingService.written().id === entry.id) {
              <app-entry-form />
            } @else {
              <time [attr.datetime]="entry.day">{{ localFormatService.longDate(entry.day) }}</time>
              <p>{{ entry.text }}</p>
              <span class="entry-tools">
                <button
                  type="button"
                  data-testid="entry-edit"
                  [attr.aria-label]="t('organizer.entry.edit')"
                  [attr.title]="t('organizer.entry.edit')"
                  (click)="entryWritingService.edit(entry)"
                >
                  <app-icon name="edit" />
                </button>
                <button
                  type="button"
                  data-testid="entry-remove"
                  [attr.aria-label]="t('organizer.entry.remove')"
                  [attr.title]="t('organizer.entry.remove')"
                  [disabled]="organizerSavingService.saving()"
                  (click)="entryWritingService.remove(entry)"
                >
                  <app-icon name="close" />
                </button>
              </span>
            }
          </li>
        }
      </ul>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipmentEntries {
  protected readonly entryWritingService = inject(EntryWritingService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly entries = input.required<readonly EquipmentEntry[]>();
}
