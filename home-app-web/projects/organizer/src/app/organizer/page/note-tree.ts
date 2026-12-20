import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { NotePageActionService } from './note-page-action.service';
import { NotePage, TOP } from './note-page-models';
import { NoteTreeService } from './note-tree.service';

const TOP_PART_OF_ROW = 0.28;

type DropPlace = 'before' | 'into';

interface DropTarget {
  readonly id: string;
  readonly place: DropPlace;
}

@Component({
  selector: 'app-note-tree',
  imports: [AppIcon, NgTemplateOutlet, TranslocoDirective],
  template: `
    <nav
      class="note-tree"
      data-testid="note-tree"
      *transloco="let t"
      [attr.aria-label]="t('organizer.side.notePages')"
    >
      <div class="note-tree-list">
        <button
          type="button"
          class="btn primary"
          data-testid="new-page"
          [disabled]="organizerSavingService.saving()"
          (click)="notePageActionService.add(top)"
        >
          <app-icon name="plus" />{{ t('organizer.page.add') }}
        </button>
        @if (noteTreeService.pinned(); as pinned) {
          @if (pinned.length) {
            <h3>{{ t('organizer.page.pinned') }}</h3>
            @for (page of pinned; track page.id) {
              <div class="leaf" data-testid="pinned-page" [class.current]="page.id === openId()">
                <span class="no-fold"></span>
                <ng-container [ngTemplateOutlet]="name" [ngTemplateOutletContext]="{ page }" />
              </div>
            }
            <h3>{{ t('organizer.page.all') }}</h3>
          }
        }
        <ng-container
          [ngTemplateOutlet]="branch"
          [ngTemplateOutletContext]="{ pages: noteTreeService.subpagesOf(top), level: 0 }"
        />
      </div>

      <ng-template #branch let-pages="pages" let-level="level">
        @for (page of asPages(pages); track page.id) {
          @let subpages = noteTreeService.subpagesOf(page.id);
          @let folded = noteTreeService.isFolded(page.id);
          <div
            class="leaf"
            data-testid="tree-page"
            draggable="true"
            [style.--level]="level"
            [class.current]="page.id === openId()"
            [attr.data-drop]="target()?.id === page.id ? target()?.place : null"
            (dragstart)="drag($event, page.id)"
            (dragover)="hover($event, page.id)"
            (dragleave)="target.set(null)"
            (drop)="drop($event, page)"
            (dragend)="finishDragging()"
          >
            @if (subpages.length) {
              <button
                type="button"
                class="fold-leaf"
                data-testid="fold-page"
                [attr.aria-expanded]="!folded"
                [attr.aria-label]="
                  t(folded ? 'organizer.page.unfold' : 'organizer.page.fold', {
                    title: notePageActionService.titleOf(page),
                  })
                "
                (click)="noteTreeService.toggle(page.id)"
              >
                <app-icon name="next" />
              </button>
            } @else {
              <span class="no-fold"></span>
            }
            <ng-container [ngTemplateOutlet]="name" [ngTemplateOutletContext]="{ page }" />
            <button
              type="button"
              class="leaf-add"
              data-testid="add-subpage"
              [disabled]="organizerSavingService.saving()"
              [attr.title]="t('organizer.page.addSubpage')"
              [attr.aria-label]="
                t('organizer.page.addSubpageTo', { title: notePageActionService.titleOf(page) })
              "
              (click)="notePageActionService.add(page.id)"
            >
              <app-icon name="plus" />
            </button>
            <button
              type="button"
              class="leaf-add leaf-remove"
              data-testid="remove-page"
              [disabled]="organizerSavingService.saving()"
              [attr.title]="t('organizer.remove')"
              [attr.aria-label]="
                t('organizer.page.removeNamed', { title: notePageActionService.titleOf(page) })
              "
              (click)="notePageActionService.askToRemove(page, openId())"
            >
              <app-icon name="trash" />
            </button>
          </div>
          @if (subpages.length && !folded) {
            <ng-container
              [ngTemplateOutlet]="branch"
              [ngTemplateOutletContext]="{ pages: subpages, level: level + 1 }"
            />
          }
        }
      </ng-template>
      <ng-template #name let-page="page">
        <button
          type="button"
          class="leaf-name"
          data-testid="open-page"
          [attr.aria-current]="page.id === openId() ? 'page' : null"
          (click)="notePageActionService.open(page.id)"
        >
          {{ notePageActionService.titleOf(page) }}
        </button>
      </ng-template>
    </nav>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteTree {
  protected readonly noteTreeService = inject(NoteTreeService);
  protected readonly notePageActionService = inject(NotePageActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);

  readonly openId = input('');
  protected readonly top = TOP;
  protected readonly target = signal<DropTarget | null>(null);
  private readonly draggedId = signal('');

  protected asPages(pages: readonly NotePage[]): readonly NotePage[] {
    return pages;
  }

  protected drag(event: DragEvent, id: string): void {
    event.dataTransfer?.setData('text/plain', '');
    this.draggedId.set(id);
  }

  protected hover(event: DragEvent, id: string): void {
    const draggedId = this.draggedId();
    if (draggedId && !this.noteTreeService.familyOf(draggedId).includes(id)) {
      event.preventDefault();
      this.target.set({ id, place: this.placeOn(event) });
    }
  }

  protected drop(event: DragEvent, { id, parentId }: NotePage): void {
    event.preventDefault();
    const draggedId = this.draggedId();
    const place = this.placeOn(event);
    this.finishDragging();
    if (draggedId) {
      const into = { id: draggedId, parentId: id, beforeId: TOP };
      const before = { id: draggedId, parentId, beforeId: id };
      this.notePageActionService.place(place === 'into' ? into : before);
    }
  }

  protected finishDragging(): void {
    this.draggedId.set('');
    this.target.set(null);
  }

  private placeOn({ currentTarget, clientY }: DragEvent): DropPlace {
    const { top, height } = (currentTarget as HTMLElement).getBoundingClientRect();
    return clientY - top < height * TOP_PART_OF_ROW ? 'before' : 'into';
  }
}
