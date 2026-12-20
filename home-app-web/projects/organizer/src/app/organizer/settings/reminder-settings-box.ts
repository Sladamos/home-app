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
      <label class="setting">
        <span>
          {{ t('organizer.settings.quietHours') }}
          <small>{{ t('organizer.settings.quietHoursHint') }}</small>
        </span>
        <input
          #quiet
          type="checkbox"
          role="switch"
          data-testid="quiet-hours"
          [checked]="settings.quietHours.on"
          (change)="reminderSettingsService.changeQuietHours({ on: quiet.checked })"
        />
      </label>
      @if (settings.quietHours.on) {
        <div class="setting">
          <span>{{ t('organizer.settings.quietFromTo') }}</span>
          <span class="from-to">
            <app-time-field
              testId="quiet-from"
              [label]="t('organizer.settings.quietFrom')"
              [value]="settings.quietHours.from"
              (valueChange)="reminderSettingsService.changeQuietHours({ from: $event })"
            />
            <span aria-hidden="true">–</span>
            <app-time-field
              testId="quiet-to"
              [label]="t('organizer.settings.quietTo')"
              [value]="settings.quietHours.to"
              (valueChange)="reminderSettingsService.changeQuietHours({ to: $event })"
            />
          </span>
        </div>
      }
    </app-settings-box>
  `,
  styles: `
    small {
      display: block;
      color: var(--muted);
      font-size: 0.85rem;
    }
    .from-to {
      display: inline-flex;
      align-items: center;
      gap: 8px;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ReminderSettingsBox {
  protected readonly reminderSettingsService = inject(ReminderSettingsService);
}
