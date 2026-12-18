import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { OrganizerApiService, OrganizerBackupFile } from '../data/organizer-api.service';
import { BackupSummary } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { messageKeyOf } from '../shared/problem-message';

export const BACKUP_WORKS = ['downloading', 'checking', 'restoring'] as const;
export type BackupWork = (typeof BACKUP_WORKS)[number];

@Injectable({ providedIn: 'root' })
export class OrganizerBackupService {
  private readonly organizerApiService = inject(OrganizerApiService);
  private readonly organizerService = inject(OrganizerService);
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

  private askToRestore(file: Blob, { createdAt, tasks }: BackupSummary): void {
    this.currentWork.set(null);
    this.confirmService.ask({
      titleKey: 'organizer.backup.confirm.title',
      textKey: 'organizer.backup.confirm.text',
      params: {
        date: this.localFormatService.dateAndTime(createdAt),
        tasks: this.counted(tasks),
        current: this.counted(this.organizerService.waitingTasks().length),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private counted(count: number): string {
    const key = this.localFormatService.pluralKey('organizer.count', count);
    return this.translocoService.translate(key, { count });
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
    this.organizerService.load();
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
