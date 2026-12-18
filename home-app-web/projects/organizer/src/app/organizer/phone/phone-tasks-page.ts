import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AppIcon, PhonesService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { PhoneTaskService, ReadPhoneTask } from './phone-task.service';

@Component({
  selector: 'app-phone-tasks-page',
  imports: [AppIcon, TranslocoDirective],
  templateUrl: './phone-tasks-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhoneTasksPage {
  protected readonly phoneTaskService = inject(PhoneTaskService);
  protected readonly phonesService = inject(PhonesService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly taskTextService = inject(TaskTextService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly router = inject(Router);

  constructor() {
    this.phonesService.load();
    this.phoneTaskService.check();
  }

  protected openForm({ id, plan }: ReadPhoneTask): void {
    this.organizerDialogService.completePhoneTask(id, plan);
  }

  protected openPhones(): void {
    void this.router.navigateByUrl('/settings');
  }
}
