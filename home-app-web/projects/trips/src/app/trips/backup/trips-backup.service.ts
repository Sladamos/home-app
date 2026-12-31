import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TripsApiService } from '../data/trips-api.service';
import { BackupSummary, TripsBackupFile } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { messageKeyOf } from '../shared/problem-message';
import { TripsTextService } from '../shared/trips-text.service';

export const BACKUP_WORKS = ['downloading', 'checking', 'restoring'] as const;
export type BackupWork = (typeof BACKUP_WORKS)[number];

@Injectable({ providedIn: 'root' })
export class TripsBackupService {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly tripsService = inject(TripsService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly tripsTextService = inject(TripsTextService);
  private readonly document = inject(DOCUMENT);

  private readonly currentWork = signal<BackupWork | null>(null);

  readonly work = this.currentWork.asReadonly();
  readonly busy = computed(() => this.work() !== null);

  download(): void {
    this.start('downloading');
    this.tripsApiService.downloadBackup().subscribe({
      next: (backup) => this.save(backup),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  restore(file: Blob): void {
    this.start('checking');
    this.tripsApiService.backupSummary(file).subscribe({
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
      titleKey: 'trips.backup.confirm.title',
      textKey: 'trips.backup.confirm.text',
      params: {
        date: this.localFormatService.dateAndTime(summary.createdAt),
        contents: this.tripsTextService.plural('trips.backup.trips', summary.trips),
        current: this.tripsTextService.plural(
          'trips.backup.trips',
          this.tripsService.trips().length,
        ),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'trips.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private upload(file: Blob): void {
    this.start('restoring');
    this.tripsApiService.restoreBackup(file).subscribe({
      next: () => this.showRestored(),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private showRestored(): void {
    this.currentWork.set(null);
    this.tripsService.load();
    this.toastService.show({ messageKey: 'trips.backup.restored' });
  }

  private save(backup: TripsBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.currentWork.set(null);
    this.toastService.show({ messageKey: 'trips.backup.downloaded' });
  }

  private fail(problem: unknown): void {
    this.currentWork.set(null);
    this.toastService.show({ messageKey: messageKeyOf(problem) });
  }
}
