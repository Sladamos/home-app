import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AppIcon, ClockService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FLAT_STATUSES, Flat, FlatStatus } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatDialogService } from '../form/flat-dialog.service';
import { FlatScoreService } from '../score/flat-score.service';
import { FlatTextService } from '../score/flat-text.service';
import { FlatCard } from './flat-card';

export const FLAT_ORDERS = ['score', 'cost', 'size', 'commute'] as const;
type FlatOrder = (typeof FLAT_ORDERS)[number];

@Component({
  selector: 'app-flats-page',
  imports: [AppIcon, FlatCard, RouterLink, TranslocoDirective],
  templateUrl: './flats-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatsPage {
  private readonly flatService = inject(FlatService);
  protected readonly flatDialogService = inject(FlatDialogService);
  protected readonly flatScoreService = inject(FlatScoreService);
  protected readonly flatTextService = inject(FlatTextService);
  private readonly clockService = inject(ClockService);

  protected readonly orders = FLAT_ORDERS;
  protected readonly order = signal<FlatOrder>('score');
  private readonly chosenStatus = signal<FlatStatus | null>(null);

  protected readonly all = this.flatService.flats;
  protected readonly statuses = computed(() =>
    FLAT_STATUSES.map((status) => ({ status, count: this.withStatus(status).length })).filter(
      ({ count }) => count > 0,
    ),
  );
  protected readonly status = computed(() => {
    const chosen = this.chosenStatus();
    return this.statuses().some(({ status }) => status === chosen) ? chosen : null;
  });
  protected readonly shown = computed(() => {
    const status = this.status();
    return this.ordered(status ? this.withStatus(status) : this.all());
  });
  protected readonly best = computed(() => {
    const wanted = this.all().filter(({ status }) => status !== 'REJECTED');
    const [first] = this.flatScoreService.ranked(wanted);
    return first;
  });
  protected readonly nextVisit = computed(() => {
    const today = this.clockService.today();
    const [first] = this.withStatus('VISIT')
      .filter(({ visitAt = '' }) => visitAt >= today)
      .sort((one, other) => (one.visitAt ?? '').localeCompare(other.visitAt ?? ''));
    return first;
  });

  protected choose(status: FlatStatus | null): void {
    this.chosenStatus.set(status);
  }

  protected orderBy(event: Event): void {
    this.order.set((event.target as HTMLSelectElement).value as FlatOrder);
  }

  private withStatus(status: FlatStatus): Flat[] {
    return this.all().filter((flat) => flat.status === status);
  }

  private ordered(flats: readonly Flat[]): readonly Flat[] {
    switch (this.order()) {
      case 'score':
        return this.flatScoreService.ranked(flats);
      case 'cost':
        return this.sorted(flats, (flat) => this.flatScoreService.monthlyCost(flat) || Infinity);
      case 'size':
        return this.sorted(flats, ({ facts }) => -(facts.size ?? 0));
      case 'commute':
        return this.sorted(flats, ({ facts }) => facts.commuteMinutes ?? Infinity);
    }
  }

  private sorted(flats: readonly Flat[], value: (flat: Flat) => number): readonly Flat[] {
    const judged = flats.map((flat) => ({ flat, value: value(flat) }));
    judged.sort((first, second) =>
      first.value < second.value ? -1 : Number(first.value > second.value),
    );
    return judged.map(({ flat }) => flat);
  }
}
