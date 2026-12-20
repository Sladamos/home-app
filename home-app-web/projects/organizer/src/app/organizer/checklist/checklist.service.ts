import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import {
  BehaviorSubject,
  EMPTY,
  Observable,
  Subject,
  catchError,
  concat,
  concatMap,
  defer,
  filter,
  finalize,
  first,
  forkJoin,
  ignoreElements,
  map,
  tap,
} from 'rxjs';
import { OrganizerLoading } from '../data/organizer.service';
import { messageKeyOf } from '../shared/problem-message';
import { ChecklistApiService } from './checklist-api.service';
import { ChecklistChangesService } from './checklist-changes.service';
import { Checklist, ChecklistChanges, ChecklistPlan, TrashedChecklist } from './checklist-models';

interface ChecklistContents {
  readonly lists: readonly Checklist[];
  readonly trash: readonly TrashedChecklist[];
}

@Injectable({ providedIn: 'root' })
export class ChecklistService {
  private readonly checklistApiService = inject(ChecklistApiService);
  private readonly checklistChangesService = inject(ChecklistChangesService);
  private readonly toastService = inject(ToastService);

  private readonly currentLoading = signal<OrganizerLoading>('LOADING');
  private readonly contents = signal<ChecklistContents>({ lists: [], trash: [] });
  private readonly waitingChanges = signal(0);
  private readonly changes = new Subject<Observable<unknown>>();
  private readonly settled = new BehaviorSubject(true);
  private newestRead = 0;

  readonly loading = this.currentLoading.asReadonly();
  readonly open = computed(() => this.contents().lists.filter(({ archivedOn }) => !archivedOn));
  readonly archive = computed(() =>
    this.contents()
      .lists.filter(({ archivedOn }) => archivedOn)
      .sort((first, second) => (second.archivedOn ?? '').localeCompare(first.archivedOn ?? '')),
  );
  readonly trash = computed(() => this.contents().trash);
  readonly changing = computed(() => this.waitingChanges() > 0);

  constructor() {
    this.changes.pipe(concatMap((change) => change)).subscribe();
  }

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

  itemsOf(id: string): Checklist['items'] {
    return this.contents().lists.find((list) => list.id === id)?.items ?? [];
  }

  changeItems(id: string, changes: ChecklistChanges): void {
    this.newestRead += 1;
    this.waitingChanges.update((count) => count + 1);
    this.settled.next(false);
    const items = this.checklistChangesService.applied(this.itemsOf(id), changes);
    this.showItems(id, items);
    this.changes.next(this.sending(id, changes));
  }

  save(plan: ChecklistPlan): Observable<void> {
    return this.changed(this.checklistApiService.save(plan));
  }

  moveToArchive(id: string): Observable<void> {
    return this.changed(this.checklistApiService.moveToArchive(id));
  }

  restoreFromArchive(id: string): Observable<void> {
    return this.changed(this.checklistApiService.restoreFromArchive(id));
  }

  moveToTrash(id: string): Observable<void> {
    return this.changed(this.checklistApiService.moveToTrash(id));
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.changed(this.checklistApiService.restoreFromTrash(id));
  }

  emptyTrash(): Observable<void> {
    return this.changed(this.checklistApiService.emptyTrash());
  }

  private sending(id: string, changes: ChecklistChanges): Observable<unknown> {
    let failed = false;
    return this.checklistApiService.changeItems(id, changes).pipe(
      tap(({ items }) => {
        if (this.waitingChanges() === 1) {
          this.showItems(id, items);
        }
      }),
      catchError((problem: unknown) => {
        failed = true;
        this.toastService.show({ messageKey: messageKeyOf(problem) });
        return EMPTY;
      }),
      finalize(() => {
        this.waitingChanges.update((count) => count - 1);
        if (failed) {
          this.reload();
        }
        this.settled.next(!this.changing());
      }),
    );
  }

  private showItems(id: string, items: Checklist['items']): void {
    this.contents.update(({ lists, trash }) => ({
      lists: lists.map((list) => (list.id === id ? { ...list, items } : list)),
      trash,
    }));
  }

  private changed(change: Observable<unknown>): Observable<void> {
    const itemsKept = this.settled.pipe(first(Boolean), ignoreElements());
    return concat(itemsKept, change.pipe(ignoreElements()), this.readContents());
  }

  private readContents(): Observable<void> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return forkJoin({
        lists: this.checklistApiService.lists(),
        trash: this.checklistApiService.trash(),
      }).pipe(
        filter(() => read === this.newestRead && !this.changing()),
        tap((contents) => this.contents.set(contents)),
        map(() => undefined),
      );
    });
  }
}
