import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { STARS } from '../data/flat-models';

@Component({
  selector: 'app-dots-field',
  imports: [TranslocoDirective],
  template: `
    <div *transloco="let t" class="dots" role="group" [attr.aria-label]="label()">
      @for (dot of dots; track dot) {
        <button
          type="button"
          [class.on]="dot <= value()"
          [attr.data-testid]="'dot-' + dot"
          [attr.aria-label]="t('flat.outOfFive', { value: dot })"
          [attr.aria-pressed]="dot === value()"
          (click)="picked.emit(dot)"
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
export class DotsField {
  readonly label = input.required<string>();
  readonly value = input.required<number>();
  readonly picked = output<number>();

  protected readonly dots = STARS;
}
