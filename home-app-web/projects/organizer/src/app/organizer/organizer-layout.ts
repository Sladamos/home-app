import { ChangeDetectionStrategy, Component, DOCUMENT, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { filter, map } from 'rxjs/operators';
import { OrganizerBackupService } from './backup/organizer-backup.service';
import { OrganizerService } from './data/organizer.service';
import { TodayService } from './dates/today.service';
import { CompletionDetails } from './dialog/completion-details';
import { CompletionForm } from './dialog/completion-form';
import { MoveForm } from './dialog/move-form';
import { OrganizerDialogService } from './dialog/organizer-dialog.service';
import { ReminderSettingsForm } from './dialog/reminder-settings-form';
import { TaskDetails } from './dialog/task-details';
import { TaskForm } from './dialog/task-form';
import { QuickEntryService } from './quick/quick-entry.service';

const CALENDAR = '/';

@Component({
  selector: 'app-organizer-layout',
  imports: [
    AppIcon,
    CompletionDetails,
    CompletionForm,
    MoveForm,
    ReminderSettingsForm,
    RouterOutlet,
    TaskDetails,
    TaskForm,
    TranslocoDirective,
  ],
  templateUrl: './organizer-layout.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  host: {
    '(window:beforeunload)': 'warnBeforeUnload($event)',
    '(window:focus)': 'refresh()',
    '(document:visibilitychange)': 'refreshWhenShown()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OrganizerLayout {
  protected readonly organizerService = inject(OrganizerService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly organizerBackupService = inject(OrganizerBackupService);
  private readonly quickEntryService = inject(QuickEntryService);
  private readonly todayService = inject(TodayService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );

  protected readonly pages = computed(() => [
    {
      address: CALENDAR,
      name: 'tasks',
      count: this.organizerService.waitingTasks().length,
      open: this.url() === CALENDAR,
    },
    {
      address: '/history',
      name: 'history',
      count: this.organizerService.completions().length,
      open: this.url().startsWith('/history'),
    },
    {
      address: '/trash',
      name: 'trash',
      count: this.organizerService.trash().length,
      open: this.url().startsWith('/trash'),
    },
  ]);

  constructor() {
    this.organizerService.load();
  }

  protected refresh(): void {
    this.todayService.refresh();
    this.organizerService.reload();
  }

  protected refreshWhenShown(): void {
    if (this.document.visibilityState === 'visible') {
      this.refresh();
    }
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.quickEntryService.started()) {
      event.preventDefault();
    }
  }

  protected restoreBackup(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.organizerBackupService.restore(file);
    }
  }

  protected open(address: string): void {
    void this.router.navigateByUrl(address);
  }
}
