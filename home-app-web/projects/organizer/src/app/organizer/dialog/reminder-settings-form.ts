import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TimeField } from '../shared/time-field';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { OrganizerDialogService } from './organizer-dialog.service';

@Component({
  selector: 'app-reminder-settings-form',
  imports: [OrganizerModal, TimeField, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-organizer-modal
        testId="reminder-settings"
        [heading]="t('organizer.side.reminders')"
        [changed]="changed()"
        (closed)="leave()"
      >
        <form class="task-form" novalidate (submit)="save($event)">
          <label class="setting">
            <span>{{ t('organizer.settings.notices') }}</span>
            <input
              type="checkbox"
              role="switch"
              data-testid="desktop-notices"
              [checked]="desktopNotices()"
              (change)="changeNotices($event)"
            />
          </label>
          <div class="setting">
            <span>{{ t('organizer.settings.hour') }}</span>
            <app-time-field
              testId="reminder-hour"
              [label]="t('organizer.settings.hour')"
              [(value)]="hour"
            />
          </div>
          <div class="d-footer">
            <button type="button" class="btn" data-testid="cancel" (click)="leave()">
              {{ t('app.cancel') }}
            </button>
            <button
              type="submit"
              class="btn primary"
              data-testid="save"
              [disabled]="organizerSavingService.saving()"
            >
              {{ t('organizer.save') }}
            </button>
          </div>
        </form>
      </app-organizer-modal>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ReminderSettingsForm {
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);

  private readonly start = this.organizerService.settings();
  protected readonly hour = signal(this.start.reminderHour);
  protected readonly desktopNotices = signal(this.start.desktopNotices);
  protected readonly changed = computed(
    () =>
      this.hour() !== this.start.reminderHour ||
      this.desktopNotices() !== this.start.desktopNotices,
  );

  protected changeNotices(event: Event): void {
    this.desktopNotices.set((event.target as HTMLInputElement).checked);
  }

  protected save(event: Event): void {
    event.preventDefault();
    const settings = { reminderHour: this.hour(), desktopNotices: this.desktopNotices() };
    const saving = this.organizerService.saveSettings(settings);
    this.organizerSavingService.save(saving, () => {
      this.organizerDialogService.close();
      this.toastService.show({ messageKey: 'organizer.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.organizerDialogService.close());
  }
}
