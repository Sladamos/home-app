import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { EquipmentTile } from './equipment-tile';
import { ShownEquipmentService } from './shown-equipment.service';

@Component({
  selector: 'app-equipment-page',
  imports: [AppIcon, EquipmentTile, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search labelKey="organizer.equipment.search" />
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.equipment') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="new-equipment"
          (click)="organizerDialogService.addEquipment()"
        >
          <app-icon name="plus" />{{ t('organizer.equipment.add') }}
        </button>
      </div>
      <div class="equipment-grid">
        @for (equipment of shownEquipmentService.found(); track equipment.id) {
          <app-equipment-tile [equipment]="equipment" />
        } @empty {
          <div class="empty" data-testid="no-equipment">
            {{
              taskSearchService.searched()
                ? t('organizer.calendar.nothingFound', { query: taskSearchService.searched() })
                : t('organizer.equipment.none')
            }}
          </div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipmentPage {
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly shownEquipmentService = inject(ShownEquipmentService);
  protected readonly taskSearchService = inject(TaskSearchService);
}
