import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, concat, defer, filter, forkJoin, ignoreElements, map, tap } from 'rxjs';
import { OrganizerLoading } from '../data/organizer.service';
import { StickyNote, StickyNotePlan, TrashedStickyNote } from './note-models';
import { StickyNoteApiService } from './sticky-note-api.service';

interface StickyNoteContents {
  readonly notes: readonly StickyNote[];
  readonly trash: readonly TrashedStickyNote[];
}

@Injectable({ providedIn: 'root' })
export class StickyNoteService {
  private readonly stickyNoteApiService = inject(StickyNoteApiService);

  private readonly currentLoading = signal<OrganizerLoading>('LOADING');
  private readonly contents = signal<StickyNoteContents>({ notes: [], trash: [] });
  private newestRead = 0;

  readonly loading = this.currentLoading.asReadonly();
  readonly notes = computed(() => this.contents().notes);
  readonly trash = computed(() => this.contents().trash);

  load(): void {
    this.currentLoading.set('LOADING');
    this.reload();
  }

  reload(): void {
    this.readContents().subscribe({
      complete: () => this.currentLoading.set('READY'),
      error: () =>
        this.currentLoading.update((loading) => (loading === 'READY' ? 'READY' : 'FAILED')),
    });
  }

  save(plan: StickyNotePlan): Observable<void> {
    return this.changing(this.stickyNoteApiService.save(plan));
  }

  moveToPlaceOf(movedId: string, replacedId: string): Observable<void> {
    return defer(() => {
      const ids = this.notes().map(({ id }) => id);
      const order = ids.filter((id) => id !== movedId);
      order.splice(ids.indexOf(replacedId), 0, movedId);
      this.show(order);
      const ordering = this.changing(this.stickyNoteApiService.order(order));
      return ordering.pipe(tap({ error: () => this.reload() }));
    });
  }

  moveToTrash(id: string): Observable<void> {
    return this.changing(this.stickyNoteApiService.moveToTrash(id));
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.changing(this.stickyNoteApiService.restoreFromTrash(id));
  }

  emptyTrash(): Observable<void> {
    return this.changing(this.stickyNoteApiService.emptyTrash());
  }

  private show(order: readonly string[]): void {
    this.newestRead += 1;
    this.contents.update(({ notes, trash }) => ({
      notes: [...notes].sort((first, second) => order.indexOf(first.id) - order.indexOf(second.id)),
      trash,
    }));
  }

  private changing(change: Observable<unknown>): Observable<void> {
    return concat(change.pipe(ignoreElements()), this.readContents());
  }

  private readContents(): Observable<void> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return forkJoin({
        notes: this.stickyNoteApiService.notes(),
        trash: this.stickyNoteApiService.trash(),
      }).pipe(
        filter(() => read === this.newestRead),
        tap((contents) => this.contents.set(contents)),
        map(() => undefined),
      );
    });
  }
}
