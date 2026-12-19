import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-settings-box',
  template: `
    <h3>{{ heading() }}</h3>
    <ng-content />
  `,
  styles: `
    :host {
      display: grid;
      gap: 14px;
      padding: 16px;
      border: 1px solid var(--soft-line);
      border-radius: var(--r);
      background: var(--surface);
    }

    h3 {
      margin: 0;
      font-size: 1.05rem;
    }
  `,
  host: { role: 'region', '[attr.aria-label]': 'heading()' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettingsBox {
  readonly heading = input.required<string>();
}
