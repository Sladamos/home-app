import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { FlatApiService, FlatBackupFile } from '../data/flat-api.service';
import { BackupSummary } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { messageKeyOf } from '../shared/problem-message';

export const BACKUP_WORKS = ['downloading', 'checking', 'restoring'] as const;
export type BackupWork = (typeof BACKUP_WORKS)[number];

@Injectable({ providedIn: 'root' })
export class FlatBackupService {
  private readonly flatApiService = inject(FlatApiService);
  private readonly flatService = inject(FlatService);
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
    this.flatApiService.downloadBackup().subscribe({
      next: (backup) => this.save(backup),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  restore(file: Blob): void {
    this.start('checking');
    this.flatApiService.backupSummary(file).subscribe({
      next: (summary) => this.askToRestore(file, summary),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private start(work: BackupWork): void {
    this.toastService.dismiss();
    this.currentWork.set(work);
  }

  private askToRestore(file: Blob, { createdAt, flats }: BackupSummary): void {
    this.currentWork.set(null);
    this.confirmService.ask({
      titleKey: 'flat.backup.confirm.title',
      textKey: 'flat.backup.confirm.text',
      params: {
        date: this.localFormatService.dateAndTime(createdAt),
        flats: this.counted(flats),
        current: this.counted(this.flatService.flats().length),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'flat.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private counted(count: number): string {
    const pluralKey = this.localFormatService.pluralKey('flat.count', count);
    return this.translocoService.translate(pluralKey, { count });
  }

  private upload(file: Blob): void {
    this.start('restoring');
    this.flatApiService.restoreBackup(file).subscribe({
      next: () => this.showRestored(),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private showRestored(): void {
    this.currentWork.set(null);
    this.flatService.load();
    this.toastService.show({ messageKey: 'flat.backup.restored' });
  }

  private save(backup: FlatBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.currentWork.set(null);
    this.toastService.show({ messageKey: 'flat.backup.downloaded' });
  }

  private fail(problem: unknown): void {
    this.currentWork.set(null);
    this.toastService.show({ messageKey: messageKeyOf(problem) });
  }
}
