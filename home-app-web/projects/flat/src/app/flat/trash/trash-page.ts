import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppIcon, ClockService, ConfirmService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TrashedFlat } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatActionService } from '../form/flat-action.service';
import { FlatSavingService } from '../shared/flat-saving.service';

const MILLIS_IN_DAY = 86_400_000;

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('flat.side.trash') }}</h2>
        @if (flatService.trash().length) {
          <button
            type="button"
            class="btn danger"
            data-testid="empty-trash"
            [disabled]="flatSavingService.saving()"
            (click)="askToEmpty()"
          >
            <app-icon name="trash" />{{ t('flat.trash.emptyIt') }}
          </button>
        }
      </div>
      <div class="rows">
        @for (flat of flatService.trash(); track flat.id) {
          <div class="row-card" data-testid="trashed-flat">
            <span class="open">
              <b>{{ flat.name }}</b>
              <span class="meta">{{ t(leftKey(flat), { count: daysLeft(flat) }) }}</span>
            </span>
            <button
              type="button"
              class="btn small"
              data-testid="restore"
              [disabled]="flatSavingService.saving()"
              (click)="flatActionService.restore(flat)"
            >
              {{ t('flat.trash.restore') }}
            </button>
          </div>
        } @empty {
          <div class="empty" data-testid="trash-empty">{{ t('flat.trash.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrashPage {
  protected readonly flatService = inject(FlatService);
  protected readonly flatActionService = inject(FlatActionService);
  protected readonly flatSavingService = inject(FlatSavingService);
  private readonly clockService = inject(ClockService);
  private readonly confirmService = inject(ConfirmService);
  private readonly localFormatService = inject(LocalFormatService);

  protected daysLeft({ purgedOn }: TrashedFlat): number {
    const left = Date.parse(purgedOn) - Date.parse(this.clockService.today());
    return Math.max(0, Math.round(left / MILLIS_IN_DAY));
  }

  protected leftKey(flat: TrashedFlat): string {
    return this.localFormatService.pluralKey('flat.trash.left', this.daysLeft(flat));
  }

  protected askToEmpty(): void {
    this.confirmService.ask({
      titleKey: 'flat.trash.confirm.title',
      textKey: 'flat.trash.confirm.text',
      cancelKey: 'app.cancel',
      confirmKey: 'flat.trash.confirm.ok',
      danger: true,
      onConfirm: () => this.flatActionService.emptyTrash(),
    });
  }
}
