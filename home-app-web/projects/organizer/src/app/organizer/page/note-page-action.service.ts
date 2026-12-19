import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskSearchService } from '../shared/task-search.service';
import { NotePage, NotePagePlace, TOP } from './note-page-models';
import { NotePageWritingService } from './note-page-writing.service';
import { NotePageService } from './note-page.service';
import { NoteTreeService } from './note-tree.service';

@Injectable({ providedIn: 'root' })
export class NotePageActionService {
  private readonly notePageService = inject(NotePageService);
  private readonly notePageWritingService = inject(NotePageWritingService);
  private readonly noteTreeService = inject(NoteTreeService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly taskSearchService = inject(TaskSearchService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly router = inject(Router);

  async open(id: string): Promise<void> {
    const queryParams = id ? { page: id } : {};
    const extras = { queryParams, onSameUrlNavigation: 'reload' } as const;
    if (await this.router.navigate(['/notes'], extras)) {
      this.taskSearchService.query.set('');
    }
  }

  async add(parentId: string): Promise<void> {
    if (!(await this.notePageWritingService.mayLeave())) {
      return;
    }
    const id = crypto.randomUUID();
    this.organizerSavingService.save(this.notePageService.add({ id, parentId }), () => {
      this.noteTreeService.unfold([parentId]);
      void this.open(id);
    });
  }

  togglePin(page: NotePage): void {
    this.organizerSavingService.save(this.notePageService.pin(page), () => undefined);
  }

  place(place: NotePagePlace): void {
    const before = this.noteTreeService.pageOf(place.id);
    if (!before || this.noteTreeService.familyOf(place.id).includes(place.parentId)) {
      return;
    }
    const back = this.placeOf(before);
    this.organizerSavingService.save(this.notePageService.place(place), () => {
      this.noteTreeService.unfold([place.parentId]);
      if (before.parentId !== place.parentId) {
        this.toastService.show({
          messageKey: 'organizer.page.moved',
          params: { title: this.titleOf(before) },
          undo: () => this.placeBack(back),
        });
      }
    });
  }

  async askToRemove(page: NotePage, openId: string): Promise<void> {
    const family = this.noteTreeService.familyOf(page.id);
    const leaves = family.includes(openId);
    if (leaves && !(await this.notePageWritingService.mayLeave())) {
      return;
    }
    const subpages = family.length - 1;
    const title = this.titleOf(page);
    this.confirmService.ask({
      titleKey: 'organizer.page.removal.title',
      textKey: subpages ? 'organizer.page.removal.textWithSubpages' : 'organizer.page.removal.text',
      params: { title, subpages: this.countOfSubpages(subpages) },
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.remove',
      danger: true,
      onConfirm: () => this.remove(page, leaves),
    });
  }

  restore(id: string, title: string): void {
    this.organizerSavingService.save(this.notePageService.restoreFromTrash(id), () => {
      const params = { title: title || this.unnamed() };
      this.toastService.show({ messageKey: 'organizer.toast.restored', params });
    });
  }

  titleOf({ title }: Pick<NotePage, 'title'>): string {
    return title.trim() || this.unnamed();
  }

  countOfSubpages(count: number): string {
    const key = this.localFormatService.pluralKey('organizer.page.subpageCount', count);
    return this.translocoService.translate(key, { count });
  }

  private remove(page: NotePage, leaves: boolean): void {
    const title = this.titleOf(page);
    this.organizerSavingService.save(this.notePageService.moveToTrash(page.id), () => {
      if (leaves) {
        void this.open(page.parentId);
      }
      this.toastService.show({
        messageKey: 'organizer.toast.trashed',
        params: { title },
        undo: () => this.bringBack(page.id, leaves),
      });
    });
  }

  private bringBack(id: string, opens: boolean): void {
    const restoring = this.notePageService.restoreFromTrash(id);
    this.organizerSavingService.save(restoring, () => {
      if (opens) {
        void this.open(id);
      }
    });
  }

  private placeOf({ id, parentId }: NotePage): NotePagePlace {
    const siblings = this.noteTreeService.subpagesOf(parentId);
    const index = siblings.findIndex((page) => page.id === id);
    return { id, parentId, beforeId: siblings.at(index + 1)?.id ?? TOP };
  }

  private placeBack(place: NotePagePlace): void {
    this.organizerSavingService.save(this.notePageService.place(place), () => undefined);
  }

  private unnamed(): string {
    return this.translocoService.translate('organizer.page.unnamed');
  }
}
