import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppIcon, ClockService, ConfirmService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TripsApiService } from '../data/trips-api.service';
import { Trashed } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsTextService } from '../shared/trips-text.service';

const KEPT_DAYS = 30;

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('trips.side.trash') }}</h2>
        @if (tripsService.trash().length && !tripsService.isGuest()) {
          <button
            type="button"
            class="btn danger"
            data-testid="empty-trash"
            [disabled]="tripsService.saving() || tripsService.readOnly()"
            (click)="askToEmpty()"
          >
            <app-icon name="trash" />{{ t('trips.trash.emptyIt') }}
          </button>
        }
      </div>
      <div class="rows">
        @for (entry of tripsService.trash(); track entry.kind + entry.id) {
          <div class="row-card" [attr.data-testid]="'trashed-' + entry.kind">
            <span class="open">
              <b>{{ t('trips.trash.kinds.' + entry.kind) }}: {{ entry.name }}</b>
              <span class="meta">
                @if (entry.kind !== 'TRIP') {
                  {{ entry.tripPlace }} ·
                }
                {{ tripsTextService.plural('trips.trash.left', daysLeft(entry)) }}
              </span>
            </span>
            <span class="actions">
              <button
                type="button"
                class="btn small"
                data-testid="restore"
                [disabled]="tripsService.saving() || tripsService.readOnly()"
                (click)="restore(entry)"
              >
                {{ t('trips.trash.restore') }}
              </button>
            </span>
          </div>
        } @empty {
          <div class="empty" data-testid="trash-empty">{{ t('trips.trash.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrashPage {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly confirmService = inject(ConfirmService);
  private readonly clockService = inject(ClockService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected daysLeft(entry: Trashed): number {
    const passed = this.tripsTextService.daysBetween(entry.trashedOn, this.clockService.today());
    return Math.max(KEPT_DAYS - passed, 0);
  }

  protected restore(entry: Trashed): void {
    this.tripsService.save(this.tripsApiService.restore(entry.kind, entry.id), () => undefined);
  }

  protected askToEmpty(): void {
    this.confirmService.ask({
      titleKey: 'trips.trash.confirm.title',
      textKey: 'trips.trash.confirm.text',
      params: { count: this.tripsService.trash().length },
      cancelKey: 'app.cancel',
      confirmKey: 'trips.trash.confirm.ok',
      danger: true,
      onConfirm: () => this.tripsService.save(this.tripsApiService.emptyTrash(), () => undefined),
    });
  }
}
