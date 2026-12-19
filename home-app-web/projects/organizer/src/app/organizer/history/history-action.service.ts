import { Injectable, inject } from '@angular/core';
import { LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { Completion } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';

@Injectable({ providedIn: 'root' })
export class HistoryActionService {
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly translocoService = inject(TranslocoService);
  private readonly toastService = inject(ToastService);

  forget(completion: Completion): void {
    const what = this.organizerService.taskOf(completion.taskId)?.title ?? '';
    const forgetting = this.organizerService.forgetCompletion(completion);
    this.organizerSavingService.save(forgetting, () => {
      this.organizerDialogService.close();
      const undo = () => this.recall(completion);
      this.toastService.show({ messageKey: 'organizer.toast.forgotten', params: { what }, undo });
    });
  }

  clear(doneBefore: string, count: number): void {
    const key = this.localFormatService.pluralKey('organizer.history.entries', count);
    const what = this.translocoService.translate(key, { count });
    const clearing = this.organizerService.clearHistory(doneBefore);
    this.organizerSavingService.save(clearing, () => {
      this.organizerDialogService.close();
      this.toastService.show({ messageKey: 'organizer.toast.forgotten', params: { what } });
    });
  }

  private recall(completion: Completion): void {
    const recalling = this.organizerService.recallCompletion(completion);
    this.organizerSavingService.save(recalling, () =>
      this.toastService.show({ messageKey: 'organizer.toast.undone' }),
    );
  }
}
