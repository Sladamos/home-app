import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, concat, defer, filter, forkJoin, ignoreElements, map, tap } from 'rxjs';
import { OrganizerLoading } from '../data/organizer.service';
import { NotePageApiService } from './note-page-api.service';
import { NotePage, NotePagePlace, NotePagePlan, TrashedNotePage } from './note-page-models';

interface NotePageContents {
  readonly pages: readonly NotePage[];
  readonly trash: readonly TrashedNotePage[];
}

@Injectable({ providedIn: 'root' })
export class NotePageService {
  private readonly notePageApiService = inject(NotePageApiService);

  private readonly currentLoading = signal<OrganizerLoading>('LOADING');
  private readonly contents = signal<NotePageContents>({ pages: [], trash: [] });
  private newestRead = 0;

  readonly loading = this.currentLoading.asReadonly();
  readonly pages = computed(() => this.contents().pages);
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

  trashedTitleOf(id: string): string {
    return this.trash().find((page) => page.id === id)?.title ?? '';
  }

  rename(id: string, title: string): void {
    this.contents.update(({ pages, trash }) => ({
      pages: pages.map((page) => (page.id === id ? { ...page, title } : page)),
      trash,
    }));
  }

  add(plan: NotePagePlan): Observable<void> {
    return this.changing(this.notePageApiService.add(plan));
  }

  place(place: NotePagePlace): Observable<void> {
    return this.changing(this.notePageApiService.place(place));
  }

  pin({ id, pinned }: NotePage): Observable<void> {
    const change = pinned ? this.notePageApiService.unpin(id) : this.notePageApiService.pin(id);
    return this.changing(change);
  }

  moveToTrash(id: string): Observable<void> {
    return this.changing(this.notePageApiService.moveToTrash(id));
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.changing(this.notePageApiService.restoreFromTrash(id));
  }

  emptyTrash(): Observable<void> {
    return this.changing(this.notePageApiService.emptyTrash());
  }

  private changing(change: Observable<unknown>): Observable<void> {
    return concat(change.pipe(ignoreElements()), this.readContents());
  }

  private readContents(): Observable<void> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return forkJoin({
        pages: this.notePageApiService.pages(),
        trash: this.notePageApiService.trash(),
      }).pipe(
        filter(() => read === this.newestRead),
        tap((contents) => this.contents.set(contents)),
        map(() => undefined),
      );
    });
  }
}
