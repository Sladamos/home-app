import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { FinanceApiService, FinanceBackupFile } from '../data/finance-api.service';
import { BackupSummary } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { messageKeyOf } from '../shared/problem-message';

export const BACKUP_WORKS = ['downloading', 'checking', 'restoring'] as const;
export type BackupWork = (typeof BACKUP_WORKS)[number];

@Injectable({ providedIn: 'root' })
export class FinanceBackupService {
  private readonly financeApiService = inject(FinanceApiService);
  private readonly financeService = inject(FinanceService);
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
    this.financeApiService.downloadBackup().subscribe({
      next: (backup) => this.save(backup),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  restore(file: Blob): void {
    this.start('checking');
    this.financeApiService.backupSummary(file).subscribe({
      next: (summary) => this.askToRestore(file, summary),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private start(work: BackupWork): void {
    this.toastService.dismiss();
    this.currentWork.set(work);
  }

  private askToRestore(file: Blob, { createdAt, operations }: BackupSummary): void {
    this.currentWork.set(null);
    this.confirmService.ask({
      titleKey: 'finance.backup.confirm.title',
      textKey: 'finance.backup.confirm.text',
      params: {
        date: this.localFormatService.dateAndTime(createdAt),
        operations: this.counted(operations),
        current: this.counted(this.financeService.operations().length),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'finance.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private counted(count: number): string {
    const key = this.localFormatService.pluralKey('finance.count', count);
    return this.translocoService.translate(key, { count });
  }

  private upload(file: Blob): void {
    this.start('restoring');
    this.financeApiService.restoreBackup(file).subscribe({
      next: () => this.showRestored(),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private showRestored(): void {
    this.currentWork.set(null);
    this.financeService.load();
    this.toastService.show({ messageKey: 'finance.backup.restored' });
  }

  private save(backup: FinanceBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.currentWork.set(null);
    this.toastService.show({ messageKey: 'finance.backup.downloaded' });
  }

  private fail(problem: unknown): void {
    this.currentWork.set(null);
    this.toastService.show({ messageKey: messageKeyOf(problem) });
  }
}
