import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { OrganizerApiService, OrganizerBackupFile } from '../data/organizer-api.service';
import { OrganizerLoadingService } from '../data/organizer-loading.service';
import { BackupSummary } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { ChecklistService } from '../checklist/checklist.service';
import { EquipmentService } from '../equipment/equipment.service';
import { NoteTextService } from '../note/note-text.service';
import { StickyNoteService } from '../note/sticky-note.service';
import { NotePageService } from '../page/note-page.service';
import { messageKeyOf } from '../shared/problem-message';
import { WarrantyTextService } from '../warranty/warranty-text.service';
import { WarrantyService } from '../warranty/warranty.service';

export const BACKUP_WORKS = ['downloading', 'checking', 'restoring'] as const;
export type BackupWork = (typeof BACKUP_WORKS)[number];

@Injectable({ providedIn: 'root' })
export class OrganizerBackupService {
  private readonly organizerApiService = inject(OrganizerApiService);
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerLoadingService = inject(OrganizerLoadingService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly warrantyTextService = inject(WarrantyTextService);
  private readonly equipmentService = inject(EquipmentService);
  private readonly stickyNoteService = inject(StickyNoteService);
  private readonly notePageService = inject(NotePageService);
  private readonly checklistService = inject(ChecklistService);
  private readonly noteTextService = inject(NoteTextService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly document = inject(DOCUMENT);

  private readonly currentWork = signal<BackupWork | null>(null);

  readonly work = this.currentWork.asReadonly();
  readonly busy = computed(() => this.work() !== null);

  download(): void {
    this.start('downloading');
    this.organizerApiService.downloadBackup().subscribe({
      next: (backup) => this.save(backup),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  restore(file: Blob): void {
    this.start('checking');
    this.organizerApiService.backupSummary(file).subscribe({
      next: (summary) => this.askToRestore(file, summary),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private start(work: BackupWork): void {
    this.toastService.dismiss();
    this.currentWork.set(work);
  }

  private askToRestore(file: Blob, summary: BackupSummary): void {
    this.currentWork.set(null);
    this.confirmService.ask({
      titleKey: 'organizer.backup.confirm.title',
      textKey: 'organizer.backup.confirm.text',
      params: {
        date: this.localFormatService.dateAndTime(summary.createdAt),
        tasks: this.counted(summary),
        current: this.counted({
          tasks: this.organizerService.waitingTasks().length,
          warranties: this.warrantyService.warranties().length,
          equipment: this.equipmentService.equipment().length,
          stickyNotes: this.stickyNoteService.notes().length,
          checklists: this.checklistService.open().length + this.checklistService.archive().length,
          notePages: this.notePageService.pages().length,
        }),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private counted(summary: Omit<BackupSummary, 'createdAt'>): string {
    const { tasks, warranties, equipment, stickyNotes, notePages, checklists } = summary;
    const countedTasks = this.plural('organizer.count', tasks);
    const countedEquipment = this.plural('organizer.equipment.count', equipment);
    const countedPages = this.plural('organizer.page.count', notePages);
    const countedNotes = this.noteTextService.count(stickyNotes);
    const countedWarranties = this.warrantyTextService.count(warranties);
    const countedLists = this.plural('organizer.checklist.count', checklists);
    const countedThings = [countedWarranties, countedEquipment];
    const counted = [countedTasks, countedPages, countedNotes, countedLists, ...countedThings];
    return counted.join(', ');
  }

  private plural(key: string, count: number): string {
    const pluralKey = this.localFormatService.pluralKey(key, count);
    return this.translocoService.translate(pluralKey, { count });
  }

  private upload(file: Blob): void {
    this.start('restoring');
    this.organizerApiService.restoreBackup(file).subscribe({
      next: () => this.showRestored(),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private showRestored(): void {
    this.currentWork.set(null);
    this.organizerLoadingService.load();
    this.toastService.show({ messageKey: 'organizer.backup.restored' });
  }

  private save(backup: OrganizerBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.currentWork.set(null);
    this.toastService.show({ messageKey: 'organizer.backup.downloaded' });
  }

  private fail(problem: unknown): void {
    this.currentWork.set(null);
    this.toastService.show({ messageKey: messageKeyOf(problem) });
  }
}
