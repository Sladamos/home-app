import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { FittedNote } from './fitted-note';
import { NoteActionService } from './note-action.service';
import { NoteWritingService } from './note-writing.service';
import { StickyNoteCard } from './sticky-note-card';
import { StickyNoteForm } from './sticky-note-form';
import { StickyNoteService } from './sticky-note.service';

@Component({
  selector: 'app-sticky-note-page',
  imports: [AppIcon, FittedNote, StickyNoteCard, StickyNoteForm, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search labelKey="organizer.note.search" />
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.stickyNotes') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="new-note"
          (click)="noteWritingService.add()"
        >
          <app-icon name="plus" />{{ t('organizer.note.new') }}
        </button>
      </div>
      @let written = noteWritingService.written();
      @let notes = shown();
      @if (written || notes.length) {
        <div class="notes">
          @if (written && !writtenInPlace()) {
            <app-sticky-note-form appFittedNote [written]="written" />
          }
          @for (note of notes; track note.id) {
            @if (written && written.id === note.id) {
              <app-sticky-note-form appFittedNote [written]="written" />
            } @else {
              <app-sticky-note-card
                appFittedNote
                [note]="note"
                [class.dragged]="note.id === draggedId()"
                [class.target]="note.id === targetId()"
                [attr.draggable]="movable()"
                (dragstart)="drag($event, note.id)"
                (dragover)="hover($event, note.id)"
                (dragleave)="targetId.set('')"
                (drop)="drop($event, note.id)"
                (dragend)="finishDragging()"
              />
            }
          }
        </div>
      } @else {
        <div class="empty" data-testid="no-notes">
          {{
            taskSearchService.searched()
              ? t('organizer.calendar.nothingFound', { query: taskSearchService.searched() })
              : t('organizer.note.none')
          }}
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StickyNotePage {
  private readonly stickyNoteService = inject(StickyNoteService);
  private readonly noteActionService = inject(NoteActionService);
  protected readonly noteWritingService = inject(NoteWritingService);
  protected readonly taskSearchService = inject(TaskSearchService);

  protected readonly draggedId = signal('');
  protected readonly targetId = signal('');
  protected readonly shown = computed(() =>
    this.stickyNoteService.notes().filter(({ text }) => this.taskSearchService.matches(text)),
  );
  protected readonly writtenInPlace = computed(() =>
    this.shown().some(({ id }) => id === this.noteWritingService.written()?.id),
  );
  protected readonly movable = computed(
    () => !this.taskSearchService.searched() && !this.noteWritingService.written(),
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

  protected drop(event: DragEvent, id: string): void {
    event.preventDefault();
    const draggedId = this.draggedId();
    this.finishDragging();
    if (draggedId && draggedId !== id) {
      this.noteActionService.moveToPlaceOf(draggedId, id);
    }
  }

  protected finishDragging(): void {
    this.draggedId.set('');
    this.targetId.set('');
  }
}
