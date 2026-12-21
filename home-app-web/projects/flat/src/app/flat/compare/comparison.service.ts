import { Injectable, computed, inject, signal } from '@angular/core';
import { FlatService } from '../data/flat.service';
import { FlatScoreService } from '../score/flat-score.service';

const FIRST_COMPARED = 3;
const MOST_COMPARED = 4;

/** Until somebody chooses, the best flats are compared. */
@Injectable({ providedIn: 'root' })
export class ComparisonService {
  private readonly flatService = inject(FlatService);
  private readonly flatScoreService = inject(FlatScoreService);

  private readonly chosen = signal<readonly string[] | null>(null);

  readonly flats = computed(() => {
    const flats = this.flatService.flats();
    const chosen = this.chosen();
    if (!chosen) {
      const wanted = flats.filter(({ status }) => status !== 'REJECTED');
      return this.flatScoreService.ranked(wanted).slice(0, FIRST_COMPARED);
    }
    return chosen.flatMap((id) => flats.filter((flat) => flat.id === id));
  });

  has(id: string): boolean {
    return this.flats().some((flat) => flat.id === id);
  }

  toggle(id: string): void {
    const compared = this.flats().map((flat) => flat.id);
    const others = compared.filter((known) => known !== id);
    this.chosen.set(this.has(id) ? others : [...others, id].slice(-MOST_COMPARED));
  }
}
