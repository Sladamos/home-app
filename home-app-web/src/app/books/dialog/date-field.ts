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
import { TranslocoDirective } from '@jsverse/transloco';
import { ClockService } from '../../core/clock.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';

interface CalendarDay {
  readonly iso: string;
  readonly day: number;
  readonly future: boolean;
  readonly today: boolean;
}

const POSITIONS: ConnectedPosition[] = [
  { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top', offsetY: 8 },
  { originX: 'start', originY: 'top', overlayX: 'start', overlayY: 'bottom', offsetY: -8 },
];

@Component({
  selector: 'app-date-field',
  imports: [AppIcon, CdkConnectedOverlay, CdkOverlayOrigin, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <span
        class="date-wrap"
        [class.as-link]="asLink()"
        cdkOverlayOrigin
        #origin="cdkOverlayOrigin"
      >
        @if (asLink()) {
          <button
            type="button"
            class="link-btn"
            [attr.aria-expanded]="open()"
            [attr.data-testid]="testId()"
            (click)="toggle()"
          >
            <app-icon name="calendar" />
            {{ value() ? t('books.date.change') : t('books.date.add') }}
          </button>
        } @else {
          <button
            type="button"
            class="date-field"
            [attr.aria-expanded]="open()"
            [attr.aria-labelledby]="labelledBy()"
            [attr.data-testid]="testId()"
            (click)="toggle()"
          >
            <app-icon name="calendar" />
            @if (value()) {
              <span>{{ localFormatService.shortDate(value()) }}</span>
            } @else {
              <span class="ph">{{ t('books.date.pick') }}</span>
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
        (overlayOutsideClick)="close()"
        (overlayKeydown)="onOverlayKeydown($event)"
        (detach)="close()"
      >
        <div class="calendar" role="dialog" [attr.aria-label]="t('books.date.pick')">
          <div class="cal-head">
            <button
              type="button"
              class="cal-nav"
              [attr.aria-label]="t('books.date.previousMonth')"
              (click)="shiftMonth(-1)"
            >
              <app-icon name="back" />
            </button>
            <strong>{{ localFormatService.monthTitle(month()) }}</strong>
            <button
              type="button"
              class="cal-nav"
              [attr.aria-label]="t('books.date.nextMonth')"
              [disabled]="month() >= clockService.today().slice(0, 7)"
              (click)="shiftMonth(1)"
            >
              <app-icon name="next" />
            </button>
          </div>
          <div class="cal-grid">
            @for (weekday of localFormatService.weekdayNames(); track $index) {
              <span class="wd">{{ weekday }}</span>
            }
            @for (gap of leadingGaps(); track $index) {
              <span></span>
            }
            @for (day of days(); track day.iso) {
              <button
                type="button"
                class="cal-day"
                [class.today]="day.today"
                [attr.aria-pressed]="day.iso === value()"
                [attr.aria-label]="localFormatService.longDate(day.iso)"
                [disabled]="day.future"
                (click)="pick(day.iso)"
              >
                {{ day.day }}
              </button>
            }
          </div>
          <div class="cal-foot">
            <button type="button" class="btn text" (click)="pick(clockService.today())">
              {{ t('books.date.today') }}
            </button>
            @if (allowEmpty()) {
              <button type="button" class="btn text" (click)="pick('')">
                {{ t('books.date.none') }}
              </button>
            }
          </div>
        </div>
      </ng-template>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
    .date-wrap {
      display: block;
      min-width: 0;
    }
    .date-wrap.as-link {
      display: inline-block;
      justify-self: start;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DateField {
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly clockService = inject(ClockService);

  readonly value = model('');
  readonly allowEmpty = input(false);
  readonly asLink = input(false);
  readonly labelledBy = input<string | null>(null);
  readonly testId = input<string | null>(null);
  readonly startMonth = input<string | null>(null);

  protected readonly positions = POSITIONS;
  protected readonly closeOnScroll = inject(Overlay).scrollStrategies.close();
  protected readonly open = signal(false);
  protected readonly month = signal('');

  protected readonly leadingGaps = computed(() => {
    const firstDay = new Date(`${this.month()}-01T12:00:00`).getDay();
    return Array.from({ length: (firstDay + 6) % 7 });
  });

  protected readonly days = computed<CalendarDay[]>(() => {
    const [year, month] = this.month().split('-').map(Number);
    const length = new Date(year, month, 0).getDate();
    const today = this.clockService.today();
    return Array.from({ length }, (_, index) => {
      const iso = `${this.month()}-${String(index + 1).padStart(2, '0')}`;
      return { iso, day: index + 1, future: iso > today, today: iso === today };
    });
  });

  protected toggle(): void {
    if (this.open()) {
      this.close();
      return;
    }
    this.month.set((this.value() || this.startMonth() || this.clockService.today()).slice(0, 7));
    this.open.set(true);
  }

  protected close(): void {
    this.open.set(false);
  }

  protected pick(iso: string): void {
    this.value.set(iso);
    this.close();
  }

  protected shiftMonth(delta: number): void {
    const [year, month] = this.month().split('-').map(Number);
    const shifted = new Date(year, month - 1 + delta, 1);
    const shiftedMonth = String(shifted.getMonth() + 1).padStart(2, '0');
    this.month.set(`${shifted.getFullYear()}-${shiftedMonth}`);
  }

  protected onOverlayKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      this.close();
    }
  }
}
