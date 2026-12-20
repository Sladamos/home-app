import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { MarkedText } from '../page/marked-text';
import { TaskSearchService } from '../shared/task-search.service';
import { ChecklistActionService } from './checklist-action.service';
import { ChecklistAddField } from './checklist-add-field';
import { ChecklistMenu } from './checklist-menu';
import { Checklist } from './checklist-models';
import { ChecklistRow } from './checklist-row';

const SHORT_LIST = 8;

@Component({
  selector: 'app-checklist-card',
  imports: [
    AppIcon,
    ChecklistAddField,
    ChecklistMenu,
    ChecklistRow,
    MarkedText,
    TranslocoDirective,
  ],
  template: `
    <ng-container *transloco="let t">
      <div class="checklist-top">
        <h4><app-marked-text [text]="list().name" /></h4>
        @if (list().items.length; as count) {
          <span data-testid="progress">{{
            t('organizer.checklist.progress', { checked: checked().length, count })
          }}</span>
        }
        <app-checklist-menu [list]="list()" />
      </div>
      @if (list().items.length; as count) {
        <div class="checklist-bar"><i [style.width.%]="(100 * checked().length) / count"></i></div>
      }
      @if (shown().length) {
        <div class="checklist-items">
          @for (item of shown(); track item.id) {
            <app-checklist-row
              #row
              data-testid="waiting-item"
              [list]="list()"
              [item]="item"
              [class.dragged]="item.id === draggedId()"
              [class.target]="item.id === targetId()"
              [attr.draggable]="!taskSearchService.searched() && row.written() === null"
              (dragstart)="drag($event, item.id)"
              (dragover)="hover($event, item.id)"
              (dragleave)="targetId.set('')"
              (drop)="drop($event, item.id)"
              (dragend)="finishDragging()"
            />
          }
        </div>
      }
      @if (foldable()) {
        <button
          type="button"
          class="checklist-fold"
          data-testid="show-all"
          (click)="unfolded.set(!unfolded())"
        >
          {{
            unfolded()
              ? t('organizer.checklist.showLess')
              : t('organizer.checklist.showAll', { count: waiting().length })
          }}
        </button>
      }
      <app-checklist-add-field [list]="list()" />
      @if (checked().length; as count) {
        <button
          type="button"
          class="checklist-fold"
          data-testid="fold-checked"
          [attr.aria-expanded]="checkedShown()"
          (click)="checkedFolded.set(!checkedFolded())"
        >
          <app-icon name="down" />{{ t('organizer.checklist.checked', { count }) }}
        </button>
        @if (checkedShown()) {
          <div class="checklist-items">
            @for (item of checked(); track item.id) {
              <app-checklist-row data-testid="checked-item" [list]="list()" [item]="item" />
            }
          </div>
        }
        @if (list().kind === 'REUSABLE') {
          <button
            type="button"
            class="btn small"
            data-testid="restart"
            [class.primary]="finished()"
            (click)="checklistActionService.restart(list())"
          >
            <app-icon name="repeat" />{{ t('organizer.checklist.restart') }}
          </button>
        } @else if (finished()) {
          <button
            type="button"
            class="btn small primary"
            data-testid="archive"
            (click)="checklistActionService.archive(list())"
          >
            <app-icon name="archive" />{{ t('organizer.checklist.archive') }}
          </button>
        }
      }
    </ng-container>
  `,
  host: { 'data-testid': 'checklist', '[class.finished]': 'finished()' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistCard {
  protected readonly checklistActionService = inject(ChecklistActionService);
  protected readonly taskSearchService = inject(TaskSearchService);

  readonly list = input.required<Checklist>();
  protected readonly unfolded = signal(false);
  protected readonly checkedFolded = signal(false);
  protected readonly draggedId = signal('');
  protected readonly targetId = signal('');

  protected readonly waiting = computed(() => this.list().items.filter((item) => !item.checked));
  protected readonly checked = computed(() => this.list().items.filter((item) => item.checked));
  protected readonly finished = computed(() => this.checked().length > 0 && !this.waiting().length);
  protected readonly foldable = computed(
    () => this.waiting().length > SHORT_LIST + 1 && !this.taskSearchService.searched(),
  );
  protected readonly shown = computed(() =>
    this.foldable() && !this.unfolded() ? this.waiting().slice(0, SHORT_LIST) : this.waiting(),
  );
  protected readonly checkedShown = computed(
    () => !this.checkedFolded() || !!this.taskSearchService.searched(),
  );

  protected drag(event: DragEvent, id: string): void {
    event.dataTransfer?.setData('text/plain', id);
    this.draggedId.set(id);
  }

  protected hover(event: DragEvent, id: string): void {
    if (this.draggedId() && this.draggedId() !== id) {
      event.preventDefault();
      this.targetId.set(id);
    }
  }

  protected drop(event: DragEvent, replacedId: string): void {
    event.preventDefault();
    const movedId = this.draggedId();
    this.finishDragging();
    if (movedId && movedId !== replacedId) {
      this.checklistActionService.move(this.list(), { movedId, replacedId });
    }
  }

  protected finishDragging(): void {
    this.draggedId.set('');
    this.targetId.set('');
  }
}
