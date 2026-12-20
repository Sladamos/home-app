import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { MarkedText } from '../page/marked-text';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { TaskTextService } from '../shared/task-text.service';
import { ChecklistActionService } from './checklist-action.service';
import { Checklist } from './checklist-models';
import { ChecklistSearchService } from './checklist-search.service';
import { ChecklistService } from './checklist.service';

@Component({
  selector: 'app-checklist-archive-page',
  imports: [AppIcon, MarkedText, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search labelKey="organizer.checklist.search" />
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.checklistArchive') }}</h2>
      </div>
      <div class="rows">
        @for (list of found(); track list.id) {
          <div class="row-card archived-checklist" data-testid="archived-checklist">
            <button
              type="button"
              class="open"
              [attr.aria-expanded]="isOpen(list)"
              (click)="openId.set(openId() === list.id ? '' : list.id)"
            >
              <b><app-marked-text [text]="list.name" /></b>
              <span class="meta">
                <span>{{ taskTextService.day(list.archivedOn ?? '') }}</span>
                @if (list.items.length; as count) {
                  <span>{{
                    t('organizer.checklist.progress', { checked: checkedIn(list), count })
                  }}</span>
                }
              </span>
            </button>
            <span class="actions">
              <button
                type="button"
                class="btn small"
                data-testid="unarchive"
                [disabled]="organizerSavingService.saving()"
                (click)="checklistActionService.unarchive(list)"
              >
                {{ t('organizer.trash.restore') }}
              </button>
              <button
                type="button"
                class="icon-btn"
                data-testid="remove-checklist"
                [attr.title]="t('organizer.remove')"
                [attr.aria-label]="t('organizer.checklist.removeList', { name: list.name })"
                [disabled]="organizerSavingService.saving()"
                (click)="checklistActionService.moveToTrash(list)"
              >
                <app-icon name="trash" />
              </button>
            </span>
            @if (isOpen(list)) {
              <ul>
                @for (item of list.items; track item.id) {
                  <li [class.checked]="item.checked">
                    <app-icon [name]="item.checked ? 'check' : 'minus'" />
                    <span><app-marked-text [text]="item.text" /></span>
                  </li>
                } @empty {
                  <li>{{ t('organizer.checklist.noItems') }}</li>
                }
              </ul>
            }
          </div>
        } @empty {
          <div class="empty" data-testid="archive-empty">
            {{
              taskSearchService.searched()
                ? t('organizer.calendar.nothingFound', { query: taskSearchService.searched() })
                : t('organizer.checklist.archiveEmpty')
            }}
          </div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistArchivePage {
  private readonly checklistService = inject(ChecklistService);
  private readonly checklistSearchService = inject(ChecklistSearchService);
  protected readonly checklistActionService = inject(ChecklistActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly taskSearchService = inject(TaskSearchService);
  protected readonly taskTextService = inject(TaskTextService);

  protected readonly openId = signal('');
  protected readonly found = computed(() =>
    this.checklistSearchService.found(this.checklistService.archive()),
  );

  protected isOpen({ id }: Checklist): boolean {
    return this.openId() === id || !!this.taskSearchService.searched();
  }

  protected checkedIn({ items }: Checklist): number {
    return items.filter(({ checked }) => checked).length;
  }
}
