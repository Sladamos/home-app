import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { SportApiService } from '../data/sport-api.service';
import { SportLoadingService } from '../data/sport-loading.service';
import { BackupSummary, SportBackupFile } from '../data/sport-models';
import { GymService } from '../gym/gym.service';
import { BloodPressureService } from '../health/blood-pressure.service';
import { WeightService } from '../health/weight.service';
import { messageKeyOf } from '../shared/problem-message';
import { SwimService } from '../swim/swim.service';
import { SailingService } from '../sailing/sailing.service';
import { TrailService } from '../trail/trail.service';

export const BACKUP_WORKS = ['downloading', 'checking', 'restoring'] as const;
export type BackupWork = (typeof BACKUP_WORKS)[number];

@Injectable({ providedIn: 'root' })
export class SportBackupService {
  private readonly sportApiService = inject(SportApiService);
  private readonly sportLoadingService = inject(SportLoadingService);
  private readonly swimService = inject(SwimService);
  private readonly weightService = inject(WeightService);
  private readonly bloodPressureService = inject(BloodPressureService);
  private readonly gymService = inject(GymService);
  private readonly trailService = inject(TrailService);
  private readonly sailingService = inject(SailingService);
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
    this.sportApiService.downloadBackup().subscribe({
      next: (backup) => this.save(backup),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  restore(file: Blob): void {
    this.start('checking');
    this.sportApiService.backupSummary(file).subscribe({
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
      titleKey: 'sport.backup.confirm.title',
      textKey: 'sport.backup.confirm.text',
      params: {
        date: this.localFormatService.dateAndTime(summary.createdAt),
        contents: this.counted(summary),
        current: this.counted({
          swims: this.swimService.swims().length,
          weights: this.weightService.weights().length,
          bloodPressures: this.bloodPressureService.bloodPressures().length,
          exercises: this.gymService.exercises().length,
          plans: this.gymService.plans().length,
          workouts: this.gymService.workouts().length,
          routes: this.trailService.routes().length,
          trips: this.trailService.trips().length,
          cruises: this.sailingService.cruises().length,
        }),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'sport.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private counted(summary: Omit<BackupSummary, 'createdAt'>): string {
    const { swims, weights, bloodPressures, exercises, plans, workouts, routes, trips, cruises } =
      summary;
    const counts: readonly [string, number][] = [
      ['sport.swim.count', swims],
      ['sport.sailing.count', cruises],
      ['sport.trail.counts.trips', trips],
      ['sport.trail.counts.routes', routes],
      ['sport.gym.counts.workouts', workouts],
      ['sport.gym.counts.plans', plans],
      ['sport.gym.counts.exercises', exercises],
      ['sport.weight.count', weights],
      ['sport.bloodPressure.count', bloodPressures],
    ];
    const present = counts.filter(([, count]) => count > 0);
    if (!present.length) {
      return this.translocoService.translate('sport.backup.nothing');
    }
    return present.map(([key, count]) => this.plural(key, count)).join(', ');
  }

  private plural(key: string, count: number): string {
    const pluralKey = this.localFormatService.pluralKey(key, count);
    return this.translocoService.translate(pluralKey, { count });
  }

  private upload(file: Blob): void {
    this.start('restoring');
    this.sportApiService.restoreBackup(file).subscribe({
      next: () => this.showRestored(),
      error: (problem: unknown) => this.fail(problem),
    });
  }

  private showRestored(): void {
    this.currentWork.set(null);
    this.sportLoadingService.load();
    this.toastService.show({ messageKey: 'sport.backup.restored' });
  }

  private save(backup: SportBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.currentWork.set(null);
    this.toastService.show({ messageKey: 'sport.backup.downloaded' });
  }

  private fail(problem: unknown): void {
    this.currentWork.set(null);
    this.toastService.show({ messageKey: messageKeyOf(problem) });
  }
}
