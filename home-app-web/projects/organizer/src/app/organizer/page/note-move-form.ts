import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerModal } from '../shared/organizer-modal';
import { NotePageActionService } from './note-page-action.service';
import { NotePage, TOP } from './note-page-models';
import { NoteTreeService } from './note-tree.service';

interface MoveTarget {
  readonly page: NotePage;
  readonly level: number;
}

@Component({
  selector: 'app-note-move-form',
  imports: [OrganizerModal, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-organizer-modal
        testId="note-move-form"
        [heading]="t('organizer.page.moveTitle', { title: notePageActionService.titleOf(page()) })"
        (closed)="closed.emit()"
      >
        <div class="move-targets">
          <button
            type="button"
            data-testid="move-to-top"
            [disabled]="!page().parentId"
            (click)="moveTo(top)"
          >
            {{ t('organizer.page.topLevel') }}
          </button>
          @for (target of targets(); track target.page.id) {
            <button
              type="button"
              data-testid="move-target"
              [style.--level]="target.level"
              [disabled]="target.page.id === page().parentId"
              (click)="moveTo(target.page.id)"
            >
              {{ notePageActionService.titleOf(target.page) }}
            </button>
          }
        </div>
      </app-organizer-modal>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteMoveForm {
  private readonly noteTreeService = inject(NoteTreeService);
  protected readonly notePageActionService = inject(NotePageActionService);

  readonly page = input.required<NotePage>();
  readonly closed = output();
  protected readonly top = TOP;
  protected readonly targets = computed(() => this.targetsIn(TOP, 0));

  protected moveTo(parentId: string): void {
    this.closed.emit();
    this.notePageActionService.place({ id: this.page().id, parentId, beforeId: TOP });
  }

  private targetsIn(parentId: string, level: number): readonly MoveTarget[] {
    return this.noteTreeService
      .subpagesOf(parentId)
      .filter(({ id }) => id !== this.page().id)
      .flatMap((page) => [{ page, level }, ...this.targetsIn(page.id, level + 1)]);
  }
}
