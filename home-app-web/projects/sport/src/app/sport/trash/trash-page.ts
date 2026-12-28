import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import {
  AppIcon,
  ClockService,
  ConfirmService,
  LocalFormatService,
  ToastService,
} from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { concat } from 'rxjs';
import { SportKind } from '../data/sport-api.service';
import { GymService } from '../gym/gym.service';
import { BloodPressureService } from '../health/blood-pressure.service';
import { WeightService } from '../health/weight.service';
import { SailingService } from '../sailing/sailing.service';
import { SportDayService } from '../shared/sport-day.service';
import { SportSavingService } from '../shared/sport-saving.service';
import { SportTextService } from '../shared/sport-text.service';
import { SwimService } from '../swim/swim.service';
import { TrailService } from '../trail/trail.service';

interface TrashedEntry {
  readonly kind: SportKind;
  readonly id: string;
  readonly title: string;
  readonly when: string;
  readonly trashedOn: string;
  readonly purgedOn: string;
}

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('sport.side.trash') }}</h2>
        @if (trashed().length) {
          <button
            type="button"
            class="btn danger"
            data-testid="empty-trash"
            [disabled]="sportSavingService.saving()"
            (click)="askToEmpty()"
          >
            <app-icon name="trash" />{{ t('sport.trash.emptyIt') }}
          </button>
        }
      </div>
      <div class="rows">
        @for (entry of trashed(); track entry.id) {
          <div class="row-card" [attr.data-testid]="'trashed-' + entry.kind">
            <span class="open">
              <b>{{ t('sport.trash.kinds.' + entry.kind) }}: {{ entry.title }}</b>
              <span class="meta">
                @if (entry.when) {
                  {{ entry.when }} ·
                }
                {{
                  t(localFormatService.pluralKey('sport.trash.left', daysLeft(entry)), {
                    count: daysLeft(entry),
                  })
                }}
              </span>
            </span>
            <span class="actions">
              <button
                type="button"
                class="btn small"
                data-testid="restore"
                [disabled]="sportSavingService.saving()"
                (click)="restore(entry)"
              >
                {{ t('sport.trash.restore') }}
              </button>
            </span>
          </div>
        } @empty {
          <div class="empty" data-testid="trash-empty">{{ t('sport.trash.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrashPage {
  private readonly swimService = inject(SwimService);
  private readonly weightService = inject(WeightService);
  private readonly bloodPressureService = inject(BloodPressureService);
  private readonly gymService = inject(GymService);
  private readonly trailService = inject(TrailService);
  private readonly sailingService = inject(SailingService);
  private readonly sportTextService = inject(SportTextService);
  private readonly sportDayService = inject(SportDayService);
  private readonly clockService = inject(ClockService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly sportSavingService = inject(SportSavingService);

  protected readonly trashed = computed<readonly TrashedEntry[]>(() => {
    const swims = this.swimService.trash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'swim' as const,
      id: entry.id,
      title: this.translocoService.translate('sport.swim.metres', { count: entry.distance }),
      when: this.localFormatService.shortDate(entry.day),
      trashedOn,
      purgedOn,
    }));
    const weights = this.weightService.trash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'weight' as const,
      id: entry.id,
      title: this.translocoService.translate('sport.weight.inKilograms', {
        weight: this.sportTextService.kilograms(entry.grams),
      }),
      when: this.localFormatService.shortDate(entry.day),
      trashedOn,
      purgedOn,
    }));
    const readings = this.bloodPressureService.trash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'bloodPressure' as const,
      id: entry.id,
      title: this.translocoService.translate('sport.bloodPressure.reading', entry),
      when: this.localFormatService.dateAndTime(entry.measuredAt),
      trashedOn,
      purgedOn,
    }));
    const workouts = this.gymService.trash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'workout' as const,
      id: entry.id,
      title: entry.name,
      when: this.localFormatService.shortDate(entry.day),
      trashedOn,
      purgedOn,
    }));
    const trips = this.trailService.tripTrash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'trip' as const,
      id: entry.id,
      title: `${entry.name}, ${this.kilometres(entry.distance)}`,
      when: this.localFormatService.shortDate(entry.when),
      trashedOn,
      purgedOn,
    }));
    const routes = this.trailService.routeTrash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'route' as const,
      id: entry.id,
      title: `${entry.name}, ${this.kilometres(entry.distance)}`,
      when: entry.when,
      trashedOn,
      purgedOn,
    }));
    const cruises = this.sailingService.trash().map(({ entry, trashedOn, purgedOn }) => ({
      kind: 'cruise' as const,
      id: entry.id,
      title: entry.name,
      when: this.localFormatService.shortDate(entry.from),
      trashedOn,
      purgedOn,
    }));
    const entries = [
      ...swims,
      ...cruises,
      ...trips,
      ...routes,
      ...workouts,
      ...weights,
      ...readings,
    ];
    return entries.sort((first, second) => second.trashedOn.localeCompare(first.trashedOn));
  });

  private kilometres(metres: number): string {
    return this.translocoService.translate('sport.trail.kilometres', {
      distance: this.sportTextService.kilometres(metres),
    });
  }

  protected daysLeft(entry: TrashedEntry): number {
    const left = this.sportDayService.daysBetween(this.clockService.today(), entry.purgedOn);
    return Math.max(left, 1);
  }

  protected restore(entry: TrashedEntry): void {
    const restoring = this.restoring(entry);
    this.sportSavingService.save(restoring, () =>
      this.toastService.show({
        messageKey: 'sport.trash.restored',
        params: { title: entry.title },
      }),
    );
  }

  protected askToEmpty(): void {
    this.confirmService.ask({
      titleKey: 'sport.trash.confirm.title',
      textKey: 'sport.trash.confirm.text',
      cancelKey: 'app.cancel',
      confirmKey: 'sport.trash.confirm.ok',
      danger: true,
      onConfirm: () => this.empty(),
    });
  }

  private empty(): void {
    const emptying = concat(
      this.swimService.emptyTrash(),
      this.weightService.emptyTrash(),
      this.bloodPressureService.emptyTrash(),
      this.gymService.emptyTrash(),
      this.trailService.emptyTrash(),
      this.sailingService.emptyTrash(),
    );
    this.sportSavingService.save(emptying, () =>
      this.toastService.show({ messageKey: 'sport.trash.emptied' }),
    );
  }

  private restoring(entry: TrashedEntry) {
    switch (entry.kind) {
      case 'swim':
        return this.swimService.restore(entry.id);
      case 'weight':
        return this.weightService.restore(entry.id);
      case 'workout':
        return this.gymService.restore(entry.id);
      case 'cruise':
        return this.sailingService.restore(entry.id);
      case 'route':
      case 'trip':
        return this.trailService.restore(entry.kind, entry.id);
      default:
        return this.bloodPressureService.restore(entry.id);
    }
  }
}
