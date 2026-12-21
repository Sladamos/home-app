import {
  CdkConnectedOverlay,
  CdkOverlayOrigin,
  ConnectedPosition,
  Overlay,
} from '@angular/cdk/overlay';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  input,
  model,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from './app-icon';
import { TypedTimeService } from './core/dates/typed-time.service';
import { TypedField } from './typed-field';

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
  imports: [AppIcon, CdkConnectedOverlay, CdkOverlayOrigin, TranslocoDirective, TypedField],
  template: `
    <ng-container *transloco="let t">
      <span class="time-wrap" cdkOverlayOrigin #origin="cdkOverlayOrigin">
        @if (open()) {
          <app-typed-field
            [value]="value()"
            [start]="value()"
            [read]="read"
            [wholeLength]="4"
            [placeholder]="t('app.time.typed')"
            [label]="label()"
            [testId]="testId()"
            (entered)="value.set($event)"
            (confirmed)="closeAndReturn()"
            (cancelled)="leave()"
            (left)="close()"
          >
            <app-icon name="clock" />
          </app-typed-field>
        } @else {
          <button
            #opener
            type="button"
            class="date-field"
            aria-expanded="false"
            [attr.aria-label]="label() + (value() ? ': ' + value() : '')"
            [attr.data-testid]="testId()"
            (click)="open.set(true)"
          >
            <app-icon name="clock" />
            @if (value()) {
              <span>{{ value() }}</span>
            } @else {
              <span class="ph">{{ t('app.time.pick') }}</span>
            }
          </button>
        }
      </span>
      <ng-template
        cdkConnectedOverlay
        [cdkConnectedOverlayOrigin]="origin"
        [cdkConnectedOverlayOpen]="open()"
        [cdkConnectedOverlayPositions]="positions"
        [cdkConnectedOverlayScrollStrategy]="closeOnScroll"
        (overlayOutsideClick)="closeOutside($event, origin)"
        (overlayKeydown)="onOverlayKeydown($event)"
        (detach)="close()"
      >
        <div class="calendar time-picker" role="dialog" [attr.aria-label]="label()">
          <h5>{{ t('app.time.hours') }}</h5>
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
          <h5>{{ t('app.time.minutes') }}</h5>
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
                <button
                  type="button"
                  class="btn text"
                  data-testid="time-set"
                  (click)="closeAndReturn()"
                >
                  {{ t('app.time.set', { time: value() }) }}
                </button>
              }
              @if (allowEmpty()) {
                <button type="button" class="btn text" data-testid="time-none" (click)="clear()">
                  {{ t('app.time.none') }}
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
    .time-wrap {
      display: block;
      min-width: 0;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TimeField {
  private readonly typedTimeService = inject(TypedTimeService);
  private readonly injector = inject(Injector);

  readonly value = model('');
  readonly label = input.required<string>();
  readonly allowEmpty = input(false);
  readonly testId = input<string | null>(null);

  private readonly opener = viewChild<ElementRef<HTMLButtonElement>>('opener');
  private readonly typedField = viewChild(TypedField);
  protected readonly positions = POSITIONS;
  protected readonly closeOnScroll = inject(Overlay).scrollStrategies.close();
  protected readonly hours = HOURS;
  protected readonly minutes = MINUTES;
  protected readonly open = signal(false);
  protected readonly hour = computed(() => this.value().slice(0, 2));
  protected readonly minute = computed(() => this.value().slice(3));

  protected readonly read = (text: string): string | null => {
    if (!text.trim()) {
      return this.allowEmpty() ? '' : null;
    }
    return this.typedTimeService.read(text);
  };

  protected chooseHour(hour: string): void {
    this.typedField()?.forget();
    this.value.set(`${hour}:${this.minute() || FULL_HOUR}`);
  }

  protected chooseMinute(minute: string): void {
    this.value.set(`${this.hour() || FIRST_HOUR}:${minute}`);
    this.leave();
  }

  protected clear(): void {
    this.value.set('');
    this.leave();
  }

  protected close(): void {
    if (this.open()) {
      this.typedField()?.take();
      this.open.set(false);
    }
  }

  protected closeAndReturn(): void {
    this.close();
    this.returnFocus();
  }

  protected leave(): void {
    this.open.set(false);
    this.returnFocus();
  }

  protected closeOutside(event: Event, { elementRef }: CdkOverlayOrigin): void {
    if (!elementRef.nativeElement.contains(event.target)) {
      this.close();
    }
  }

  protected onOverlayKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      this.leave();
    }
  }

  private returnFocus(): void {
    afterNextRender(() => this.opener()?.nativeElement.focus({ preventScroll: true }), {
      injector: this.injector,
    });
  }
}
