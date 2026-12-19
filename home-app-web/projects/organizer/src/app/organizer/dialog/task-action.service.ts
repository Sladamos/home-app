import { Injectable, inject } from '@angular/core';
import { ConfirmService, ToastService } from '@home-app/shell';
import { Completion, NextDue, Task, TaskDue } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { TodayService } from '../dates/today.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { OrganizerDialogService } from './organizer-dialog.service';

@Injectable({ providedIn: 'root' })
export class TaskActionService {
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly taskTextService = inject(TaskTextService);
  private readonly todayService = inject(TodayService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  finish(task: Task): void {
    if (task.recurrence) {
      this.organizerDialogService.completeTask(task.id);
      return;
    }
    this.complete(task, { choice: 'SCHEDULE' });
  }

  complete(task: Task, next: NextDue): void {
    const completion: Completion = {
      id: crypto.randomUUID(),
      taskId: task.id,
      doneOn: this.todayService.today(),
      due: task.due,
      forgotten: false,
    };
    const completing = this.organizerService.complete(completion, next);
    this.organizerSavingService.save(completing, () => {
      this.organizerDialogService.close();
      const undo = () => this.undo(completion);
      this.showCompleted(task, undo);
    });
  }

  undo(completion: Completion): void {
    const undoing = this.organizerService.undoCompletion(completion);
    this.organizerSavingService.save(undoing, () => {
      this.organizerDialogService.close();
      this.toastService.show({ messageKey: 'organizer.toast.undone' });
    });
  }

  dropOn(task: Task, date: string): void {
    if (task.due?.date === date) {
      return;
    }
    if (task.recurrence?.kind === 'FIXED' && task.due) {
      this.organizerDialogService.moveTask(task.id, date);
      return;
    }
    const due: TaskDue = { date, time: task.due?.time ?? '' };
    const moving = this.organizerService.moveTask(task.id, due, 'ONCE');
    this.organizerSavingService.save(moving, () => {
      const undo = () => this.bringBack(task);
      const params = { title: task.title, when: this.taskTextService.due(due) };
      this.toastService.show({ messageKey: 'organizer.toast.moved', params, undo });
    });
  }

  askToRemove(task: Task): void {
    this.confirmService.ask({
      titleKey: 'organizer.removal.title',
      textKey: 'organizer.removal.text',
      params: { title: task.title },
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.removal.ok',
      danger: true,
      onConfirm: () => this.remove(task),
    });
  }

  restore(id: string, title: string): void {
    const restoring = this.organizerService.restoreFromTrash(id);
    this.organizerSavingService.save(restoring, () =>
      this.toastService.show({ messageKey: 'organizer.toast.restored', params: { title } }),
    );
  }

  private remove({ id, title }: Task): void {
    const removing = this.organizerService.moveToTrash(id);
    this.organizerSavingService.save(removing, () => {
      this.organizerDialogService.close();
      const undo = () => this.restore(id, title);
      this.toastService.show({ messageKey: 'organizer.toast.trashed', params: { title }, undo });
    });
  }

  private bringBack(task: Task): void {
    const moving = this.organizerService.saveTask(task);
    this.organizerSavingService.save(moving, () =>
      this.toastService.show({ messageKey: 'organizer.toast.undone' }),
    );
  }

  private showCompleted({ id, title, recurrence }: Task, undo: () => void): void {
    if (!recurrence) {
      this.toastService.show({ messageKey: 'organizer.toast.done', params: { title }, undo });
      return;
    }
    const due = this.organizerService.taskOf(id)?.due;
    if (!due) {
      this.toastService.show({ messageKey: 'organizer.toast.waiting', undo });
      return;
    }
    const params = { when: this.taskTextService.due(due) };
    this.toastService.show({ messageKey: 'organizer.toast.next', params, undo });
  }
}
