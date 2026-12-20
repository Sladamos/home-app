import { ChangeDetectionStrategy, Component, DOCUMENT, computed, inject } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon, PhonesService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { interval } from 'rxjs';
import { filter, map } from 'rxjs/operators';
import { OrganizerBackupService } from './backup/organizer-backup.service';
import { ChecklistForm } from './checklist/checklist-form';
import { ChecklistService } from './checklist/checklist.service';
import { OrganizerLoadingService } from './data/organizer-loading.service';
import { OrganizerService } from './data/organizer.service';
import { TodayService } from './dates/today.service';
import { CompletionDetails } from './dialog/completion-details';
import { CompletionForm } from './dialog/completion-form';
import { MoveForm } from './dialog/move-form';
import { OrganizerDialogService } from './dialog/organizer-dialog.service';
import { TaskDetails } from './dialog/task-details';
import { TaskForm } from './dialog/task-form';
import { EquipmentDetails } from './equipment/equipment-details';
import { EquipmentForm } from './equipment/equipment-form';
import { EquipmentService } from './equipment/equipment.service';
import { ClearHistoryForm } from './history/clear-history-form';
import { NoteWritingService } from './note/note-writing.service';
import { StickyNoteService } from './note/sticky-note.service';
import { NotePageWritingService } from './page/note-page-writing.service';
import { NotePageService } from './page/note-page.service';
import { PhoneTaskService } from './phone/phone-task.service';
import { QuickEntryService } from './quick/quick-entry.service';
import { OrganizerSavingService } from './shared/organizer-saving.service';
import { WarrantyDetails } from './warranty/warranty-details';
import { WarrantyForm } from './warranty/warranty-form';
import { WarrantyService } from './warranty/warranty.service';

const CALENDAR = '/';
const TO_CHECK = '/to-check';
const NOTE_PAGES = '/notes';
const STICKY_NOTES = '/sticky-notes';
const CHECKLISTS = '/checklists';
const CHECKLIST_ARCHIVE = '/checklist-archive';
const WARRANTIES = '/warranties';
const EQUIPMENT = '/equipment';
const PHONE_CHECK_MILLIS = 10_000;

@Component({
  selector: 'app-organizer-layout',
  imports: [
    AppIcon,
    ChecklistForm,
    ClearHistoryForm,
    CompletionDetails,
    CompletionForm,
    EquipmentDetails,
    EquipmentForm,
    MoveForm,
    RouterOutlet,
    TaskDetails,
    TaskForm,
    TranslocoDirective,
    WarrantyDetails,
    WarrantyForm,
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
  private readonly organizerService = inject(OrganizerService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly equipmentService = inject(EquipmentService);
  private readonly stickyNoteService = inject(StickyNoteService);
  private readonly checklistService = inject(ChecklistService);
  private readonly notePageService = inject(NotePageService);
  private readonly notePageWritingService = inject(NotePageWritingService);
  private readonly noteWritingService = inject(NoteWritingService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly organizerLoadingService = inject(OrganizerLoadingService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly organizerBackupService = inject(OrganizerBackupService);
  private readonly phoneTaskService = inject(PhoneTaskService);
  private readonly phonesService = inject(PhonesService);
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

  private readonly toCheckPages = computed(() => {
    const count = this.phoneTaskService.waiting().length;
    const shown = this.phonesService.available() || count > 0;
    const open = this.url().startsWith(TO_CHECK);
    return shown ? [{ address: TO_CHECK, name: 'toCheck', count, open }] : [];
  });
  private readonly calendarPages = computed(() => [
    {
      address: CALENDAR,
      name: 'tasks',
      count: this.organizerService.waitingTasks().length,
      open: this.url() === CALENDAR,
    },
    ...this.toCheckPages(),
    {
      address: '/history',
      name: 'history',
      count: this.organizerService.history().length,
      open: this.url().startsWith('/history'),
    },
    {
      address: '/trash',
      name: 'trash',
      count:
        this.organizerService.trash().length +
        this.notePageService.trash().length +
        this.stickyNoteService.trash().length +
        this.checklistService.trash().length +
        this.warrantyService.trash().length +
        this.equipmentService.trash().length,
      open: this.url().startsWith('/trash'),
    },
  ]);
  private readonly notePages = computed(() => [
    {
      address: NOTE_PAGES,
      name: 'notePages',
      count: this.notePageService.pages().length,
      open: this.url().startsWith(NOTE_PAGES),
    },
    {
      address: STICKY_NOTES,
      name: 'stickyNotes',
      count: this.stickyNoteService.notes().length,
      open: this.url().startsWith(STICKY_NOTES),
    },
  ]);
  private readonly checklistPages = computed(() => [
    {
      address: CHECKLISTS,
      name: 'checklists',
      count: this.checklistService.open().length,
      open: this.url().startsWith(CHECKLISTS),
    },
    {
      address: CHECKLIST_ARCHIVE,
      name: 'checklistArchive',
      count: this.checklistService.archive().length,
      open: this.url().startsWith(CHECKLIST_ARCHIVE),
    },
  ]);
  private readonly warrantyPages = computed(() => [
    {
      address: WARRANTIES,
      name: 'warranties',
      count: this.warrantyService.warranties().length,
      open: this.url().startsWith(WARRANTIES),
    },
  ]);
  private readonly equipmentPages = computed(() => [
    {
      address: EQUIPMENT,
      name: 'equipment',
      count: this.equipmentService.equipment().length,
      open: this.url().startsWith(EQUIPMENT),
    },
  ]);
  protected readonly sections = computed(() => [
    { name: 'calendar', pages: this.calendarPages() },
    { name: 'notes', pages: this.notePages() },
    { name: 'checklists', pages: this.checklistPages() },
    { name: 'warranties', pages: this.warrantyPages() },
    { name: 'equipment', pages: this.equipmentPages() },
  ]);

  constructor() {
    this.organizerLoadingService.load();
    this.phoneTaskService.check();
    interval(PHONE_CHECK_MILLIS)
      .pipe(
        filter(() => this.document.visibilityState === 'visible'),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.checkPhone());
  }

  private checkPhone(): void {
    this.phoneTaskService.check();
    if (this.organizerSavingService.saving()) {
      return;
    }
    if (this.url().startsWith(STICKY_NOTES)) {
      this.stickyNoteService.reload();
    }
    if (this.url().startsWith(CHECKLISTS) && !this.checklistService.changing()) {
      this.checklistService.reload();
    }
  }

  protected refresh(): void {
    this.todayService.refresh();
    this.organizerLoadingService.reload();
    void this.notePageWritingService.refresh();
    this.phoneTaskService.check();
  }

  protected refreshWhenShown(): void {
    if (this.document.visibilityState === 'visible') {
      this.refresh();
    } else {
      void this.notePageWritingService.saveNow();
    }
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    const unsavedPage = this.notePageWritingService.changed();
    if (unsavedPage) {
      void this.notePageWritingService.saveNow();
    }
    const unsaved = unsavedPage || this.checklistService.changing();
    if (this.quickEntryService.started() || this.noteWritingService.changed() || unsaved) {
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
