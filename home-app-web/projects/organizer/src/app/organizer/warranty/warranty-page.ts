import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { ShownWarrantyService } from './shown-warranty.service';
import { WarrantyRow } from './warranty-row';

const OPENED_PARAM = 'open';

@Component({
  selector: 'app-warranty-page',
  imports: [AppIcon, TaskSearch, TranslocoDirective, WarrantyRow],
  template: `
    <app-task-search labelKey="organizer.warranty.search" />
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.warranties') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="new-warranty"
          (click)="organizerDialogService.addWarranty(null)"
        >
          <app-icon name="plus" />{{ t('organizer.warranty.add') }}
        </button>
      </div>
      @let active = shownWarrantyService.active();
      @let over = shownWarrantyService.over();
      <div class="rows">
        @for (warranty of active; track warranty.id) {
          <app-warranty-row
            [warranty]="warranty"
            (opened)="organizerDialogService.openWarranty(warranty.id)"
          />
        }
      </div>
      @if (over.length) {
        <button
          type="button"
          class="fold"
          data-testid="fold-over"
          [attr.aria-expanded]="overShown()"
          (click)="unfolded.set(!overShown())"
        >
          <app-icon name="down" />{{ t('organizer.warranty.over') }} <b>{{ over.length }}</b>
        </button>
        @if (overShown()) {
          <div class="rows">
            @for (warranty of over; track warranty.id) {
              <app-warranty-row
                [warranty]="warranty"
                (opened)="organizerDialogService.openWarranty(warranty.id)"
              />
            }
          </div>
        }
      }
      @if (!active.length && !over.length) {
        <div class="empty" data-testid="no-warranties">
          {{
            taskSearchService.searched()
              ? t('organizer.calendar.nothingFound', { query: taskSearchService.searched() })
              : t('organizer.warranty.none')
          }}
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WarrantyPage {
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly shownWarrantyService = inject(ShownWarrantyService);
  protected readonly taskSearchService = inject(TaskSearchService);
  private readonly router = inject(Router);
  private readonly activatedRoute = inject(ActivatedRoute);

  protected readonly unfolded = signal(false);
  protected readonly overShown = computed(
    () => this.unfolded() || !!this.taskSearchService.searched(),
  );

  constructor() {
    this.activatedRoute.queryParamMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      const id = params.get(OPENED_PARAM);
      if (id) {
        this.organizerDialogService.openWarranty(id);
        void this.router.navigate([], {
          relativeTo: this.activatedRoute,
          queryParams: {},
          replaceUrl: true,
        });
      }
    });
  }
}
