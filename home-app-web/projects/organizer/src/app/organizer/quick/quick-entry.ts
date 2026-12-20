import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskDraftService } from '../dialog/task-draft.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { QuickEntryService } from './quick-entry.service';
import { TaskSentence } from './task-sentence.service';

@Component({
  selector: 'app-quick-entry',
  imports: [AppIcon, TranslocoDirective],
  templateUrl: './quick-entry.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class QuickEntry {
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly taskDraftService = inject(TaskDraftService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly quickEntryService = inject(QuickEntryService);
  protected readonly taskTextService = inject(TaskTextService);

  private readonly line = viewChild<ElementRef<HTMLInputElement>>('line');
  private readonly submitted = signal(false);
  protected readonly timing = computed(() => ({
    ...this.quickEntryService.sentence(),
    schedule: null,
  }));
  protected readonly untitled = computed(
    () => this.submitted() && !this.quickEntryService.sentence().title,
  );

  protected write(event: Event): void {
    this.submitted.set(false);
    this.quickEntryService.write((event.target as HTMLInputElement).value);
  }

  protected save(event: Event): void {
    event.preventDefault();
    if (!this.quickEntryService.started()) {
      this.focusLine();
      return;
    }
    this.submitted.set(true);
    const sentence = this.quickEntryService.sentence();
    if (!sentence.title) {
      return;
    }
    if (this.needsForm(sentence)) {
      this.openForm();
      return;
    }
    const id = crypto.randomUUID();
    const saving = this.organizerService.saveTask({ ...sentence, id, description: '' });
    this.organizerSavingService.save(saving, () => {
      this.startAgain();
      const params = { title: sentence.title, when: this.taskTextService.due(sentence.due) };
      this.toastService.show({
        messageKey: 'organizer.toast.added',
        params,
        undo: () => this.remove(id),
      });
    });
  }

  protected openForm(): void {
    const start = { ...this.quickEntryService.sentence(), description: '' };
    this.organizerDialogService.addTask(this.quickEntryService.started() ? start : null);
    this.submitted.set(false);
    this.quickEntryService.clear();
  }

  protected leaveByKey(event: Event): void {
    if (!this.quickEntryService.started()) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    this.leave();
  }

  protected leave(): void {
    this.unsavedChangesService.leave(true, () => this.startAgain());
  }

  private needsForm(sentence: TaskSentence): boolean {
    const draft = this.taskDraftService.draftOf({ ...sentence, description: '' });
    return !!this.taskDraftService.errorsOf(draft).reminder;
  }

  private remove(id: string): void {
    const removing = this.organizerService.moveToTrash(id);
    this.organizerSavingService.save(removing, () =>
      this.toastService.show({ messageKey: 'organizer.toast.undone' }),
    );
  }

  private startAgain(): void {
    this.submitted.set(false);
    this.quickEntryService.clear();
    this.focusLine();
  }

  private focusLine(): void {
    this.line()?.nativeElement.focus();
  }
}
