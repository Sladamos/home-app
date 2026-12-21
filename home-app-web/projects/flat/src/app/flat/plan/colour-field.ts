import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FURNITURE_COLOURS } from './furniture-catalogue';

@Component({
  selector: 'app-colour-field',
  imports: [TranslocoDirective],
  template: `
    <div *transloco="let t" class="colours" role="group" [attr.aria-label]="t('flat.plan.colour')">
      @for (colour of colours; track colour; let position = $index) {
        <button
          type="button"
          data-testid="colour"
          [style.background]="colour"
          [attr.aria-label]="t('flat.plan.colourNumber', { number: position + 1 })"
          [attr.aria-pressed]="colour === value()"
          (click)="picked.emit(colour)"
        ></button>
      }
    </div>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ColourField {
  readonly value = input.required<string>();
  readonly picked = output<string>();

  protected readonly colours = FURNITURE_COLOURS;
}
