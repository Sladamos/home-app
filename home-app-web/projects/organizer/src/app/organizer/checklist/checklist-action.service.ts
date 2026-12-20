import { Injectable, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskSearchService } from '../shared/task-search.service';
import { ChecklistChangesService } from './checklist-changes.service';
import { Checklist, ChecklistItem, ChecklistPlan, ItemMove } from './checklist-models';
import { ChecklistService } from './checklist.service';

@Injectable({ providedIn: 'root' })
export class ChecklistActionService {
  private readonly checklistService = inject(ChecklistService);
  private readonly checklistChangesService = inject(ChecklistChangesService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly taskSearchService = inject(TaskSearchService);
  private readonly toastService = inject(ToastService);

  readonly justAddedId = signal('');

  add(plan: ChecklistPlan, onAdded: () => void): void {
    this.organizerSavingService.save(this.checklistService.save(plan), () => {
      this.taskSearchService.query.set('');
      this.justAddedId.set(plan.id);
      onAdded();
    });
  }

  edit(plan: ChecklistPlan, onSaved: () => void): void {
    this.organizerSavingService.save(this.checklistService.save(plan), onSaved);
  }

  makeOneTime({ id: copyOf, name }: Checklist): void {
    const id = crypto.randomUUID();
    const copying = this.checklistService.save({ id, name, kind: 'ONE_TIME', copyOf });
    this.organizerSavingService.save(copying, () =>
      this.toastService.show({
        messageKey: 'organizer.checklist.madeOneTime',
        params: { name },
        undo: () => this.moveToTrash({ id, name }),
      }),
    );
  }

  addItems(list: Checklist, lines: readonly string[]): boolean {
    const problem = this.checklistChangesService.problemOf(list.items, lines);
    if (problem) {
      this.toastService.show({ messageKey: problem });
      return false;
    }
    const changes = this.checklistChangesService.adding(lines);
    const back = this.checklistChangesService.reverse(list.items, changes);
    this.checklistService.changeItems(list.id, changes);
    if (lines.length > 1) {
      this.toastService.show({
        messageKey: 'organizer.checklist.itemsAdded',
        params: { count: lines.length },
        undo: () => this.checklistService.changeItems(list.id, back),
      });
    }
    return true;
  }

  tick(list: Checklist, { id, checked }: ChecklistItem): void {
    this.checklistService.changeItems(list.id, { [id]: { checked: !checked } });
  }

  rename(list: Checklist, item: ChecklistItem, text: string): void {
    const [line] = this.checklistChangesService.linesOf(text);
    if (line && line !== item.text) {
      this.checklistService.changeItems(list.id, { [item.id]: { text: line } });
    }
  }

  move(list: Checklist, move: ItemMove): void {
    this.checklistService.changeItems(
      list.id,
      this.checklistChangesService.moving(list.items, move),
    );
  }

  removeItem(list: Checklist, { id, text }: ChecklistItem): void {
    const changes = { [id]: null };
    const back = this.checklistChangesService.reverse(list.items, changes);
    this.checklistService.changeItems(list.id, changes);
    this.toastService.show({
      messageKey: 'organizer.checklist.itemRemoved',
      params: { text },
      undo: () => this.checklistService.changeItems(list.id, back),
    });
  }

  restart(list: Checklist): void {
    const changes = this.checklistChangesService.unticking(list.items);
    const back = this.checklistChangesService.reverse(list.items, changes);
    this.checklistService.changeItems(list.id, changes);
    this.toastService.show({
      messageKey: 'organizer.checklist.restarted',
      undo: () => this.checklistService.changeItems(list.id, back),
    });
  }

  archive({ id, name }: Checklist): void {
    this.organizerSavingService.save(this.checklistService.moveToArchive(id), () =>
      this.toastService.show({
        messageKey: 'organizer.checklist.archived',
        params: { name },
        undo: () => this.unarchive({ id, name }),
      }),
    );
  }

  unarchive({ id, name }: Pick<Checklist, 'id' | 'name'>): void {
    this.organizerSavingService.save(this.checklistService.restoreFromArchive(id), () =>
      this.showRestored(name),
    );
  }

  moveToTrash({ id, name }: Pick<Checklist, 'id' | 'name'>): void {
    this.organizerSavingService.save(this.checklistService.moveToTrash(id), () =>
      this.toastService.show({
        messageKey: 'organizer.checklist.removed',
        params: { name },
        undo: () => this.restore(id, name),
      }),
    );
  }

  restore(id: string, name: string): void {
    this.organizerSavingService.save(this.checklistService.restoreFromTrash(id), () =>
      this.showRestored(name),
    );
  }

  private showRestored(name: string): void {
    this.toastService.show({ messageKey: 'organizer.checklist.restored', params: { name } });
  }
}
