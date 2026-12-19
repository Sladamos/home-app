import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { SettingsBox } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TimeField } from '../shared/time-field';
import { ReminderSettingsService } from './reminder-settings.service';

@Component({
  selector: 'app-reminder-settings-box',
  imports: [SettingsBox, TimeField, TranslocoDirective],
  template: `
    <app-settings-box
      *transloco="let t"
      data-testid="reminder-settings"
      [heading]="t('organizer.settings.reminders')"
    >
      @let settings = reminderSettingsService.shown();
      <label class="setting">
        <span>{{ t('organizer.settings.notices') }}</span>
        <input
          #notices
          type="checkbox"
          role="switch"
          data-testid="desktop-notices"
          [checked]="settings.desktopNotices"
          (change)="reminderSettingsService.change({ desktopNotices: notices.checked })"
        />
      </label>
      <div class="setting">
        <span>{{ t('organizer.settings.hour') }}</span>
        <app-time-field
          testId="reminder-hour"
          [label]="t('organizer.settings.hour')"
          [value]="settings.reminderHour"
          (valueChange)="reminderSettingsService.change({ reminderHour: $event })"
        />
      </div>
    </app-settings-box>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ReminderSettingsBox {
  protected readonly reminderSettingsService = inject(ReminderSettingsService);
}
