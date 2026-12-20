import { ChangeDetectionStrategy, Component } from '@angular/core';
import { ReminderSettingsBox } from './reminder-settings-box';

@Component({
  selector: 'app-organizer-settings',
  imports: [ReminderSettingsBox],
  template: `
    @defer (on immediate) {
      <app-reminder-settings-box />
    }
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OrganizerSettings {}
