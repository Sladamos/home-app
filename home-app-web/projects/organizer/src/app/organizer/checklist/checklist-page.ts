import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { ChecklistCard } from './checklist-card';
import { CHECKLIST_KINDS } from './checklist-models';
import { ChecklistSearchService } from './checklist-search.service';
import { ChecklistService } from './checklist.service';

@Component({
  selector: 'app-checklist-page',
  imports: [AppIcon, ChecklistCard, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search labelKey="organizer.checklist.search" />
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.checklists') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="new-checklist"
          (click)="organizerDialogService.addChecklist()"
        >
          <app-icon name="plus" />{{ t('organizer.checklist.new') }}
        </button>
      </div>
      <div class="checklist-groups">
        @for (group of groups(); track group.kind) {
          <section [style.--lists]="group.lists.length">
            <h3>{{ t('organizer.checklist.groups.' + group.kind) }}</h3>
            <div class="checklist-cards">
              @for (list of group.lists; track list.id) {
                <app-checklist-card [list]="list" />
              }
            </div>
          </section>
        } @empty {
          <div class="empty" data-testid="no-checklists">
            {{
              taskSearchService.searched()
                ? t('organizer.calendar.nothingFound', { query: taskSearchService.searched() })
                : t('organizer.checklist.none')
            }}
          </div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistPage {
  private readonly checklistService = inject(ChecklistService);
  private readonly checklistSearchService = inject(ChecklistSearchService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly taskSearchService = inject(TaskSearchService);

  protected readonly groups = computed(() => {
    const found = this.checklistSearchService.found(this.checklistService.open());
    return CHECKLIST_KINDS.map((kind) => ({
      kind,
      lists: found.filter((list) => list.kind === kind),
    })).filter(({ lists }) => lists.length);
  });
}
