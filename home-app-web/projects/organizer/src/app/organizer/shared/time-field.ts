import {
  CdkConnectedOverlay,
  CdkOverlayOrigin,
  ConnectedPosition,
  Overlay,
} from '@angular/cdk/overlay';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  model,
  signal,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';

const HOURS = Array.from({ length: 24 }, (_, hour) => String(hour).padStart(2, '0'));
const MINUTES = Array.from({ length: 12 }, (_, step) => String(step * 5).padStart(2, '0'));
const FIRST_HOUR = '08';
const FULL_HOUR = '00';
const POSITIONS: ConnectedPosition[] = [
  { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top', offsetY: 8 },
  { originX: 'start', originY: 'top', overlayX: 'start', overlayY: 'bottom', offsetY: -8 },
];

@Component({
  selector: 'app-time-field',
  imports: [AppIcon, CdkConnectedOverlay, CdkOverlayOrigin, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <button
        type="button"
        class="date-field"
        cdkOverlayOrigin
        #origin="cdkOverlayOrigin"
        [attr.aria-expanded]="open()"
        [attr.aria-label]="label() + (value() ? ': ' + value() : '')"
        [attr.data-testid]="testId()"
        (click)="open.set(!open())"
      >
        <app-icon name="clock" />
        @if (value()) {
          <span>{{ value() }}</span>
        } @else {
          <span class="ph">{{ t('organizer.time.pick') }}</span>
        }
      </button>
      <ng-template
        cdkConnectedOverlay
        [cdkConnectedOverlayOrigin]="origin"
        [cdkConnectedOverlayOpen]="open()"
        [cdkConnectedOverlayPositions]="positions"
        [cdkConnectedOverlayScrollStrategy]="closeOnScroll"
        (overlayOutsideClick)="close()"
        (overlayKeydown)="onOverlayKeydown($event)"
        (detach)="close()"
      >
        <div class="calendar time-picker" role="dialog" [attr.aria-label]="label()">
          <h5>{{ t('organizer.time.hours') }}</h5>
          <div class="time-grid">
            @for (option of hours; track option) {
              <button
                type="button"
                [attr.data-testid]="'hour-' + option"
                [attr.aria-pressed]="option === hour()"
                (click)="chooseHour(option)"
              >
                {{ option }}
              </button>
            }
          </div>
          <h5>{{ t('organizer.time.minutes') }}</h5>
          <div class="time-grid minutes">
            @for (option of minutes; track option) {
              <button
                type="button"
                [attr.data-testid]="'minute-' + option"
                [attr.aria-pressed]="!!value() && option === minute()"
                (click)="chooseMinute(option)"
              >
                {{ option }}
              </button>
            }
          </div>
          @if (value() || allowEmpty()) {
            <div class="cal-foot">
              @if (value()) {
                <button type="button" class="btn text" data-testid="time-set" (click)="close()">
                  {{ t('organizer.time.set', { time: value() }) }}
                </button>
              }
              @if (allowEmpty()) {
                <button type="button" class="btn text" data-testid="time-none" (click)="clear()">
                  {{ t('organizer.time.none') }}
                </button>
              }
            </div>
          }
        </div>
      </ng-template>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TimeField {
  readonly value = model('');
  readonly label = input.required<string>();
  readonly allowEmpty = input(false);
  readonly testId = input<string | null>(null);

  protected readonly positions = POSITIONS;
  protected readonly closeOnScroll = inject(Overlay).scrollStrategies.close();
  protected readonly hours = HOURS;
  protected readonly minutes = MINUTES;
  protected readonly open = signal(false);
  protected readonly hour = computed(() => this.value().slice(0, 2));
  protected readonly minute = computed(() => this.value().slice(3));

  protected chooseHour(hour: string): void {
    this.value.set(`${hour}:${this.minute() || FULL_HOUR}`);
  }

  protected chooseMinute(minute: string): void {
    this.value.set(`${this.hour() || FIRST_HOUR}:${minute}`);
    this.close();
  }

  protected clear(): void {
    this.value.set('');
    this.close();
  }

  protected close(): void {
    this.open.set(false);
  }

  protected onOverlayKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      this.close();
    }
  }
}
