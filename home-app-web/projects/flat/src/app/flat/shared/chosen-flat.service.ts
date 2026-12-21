import { Injectable, computed, inject, signal } from '@angular/core';
import { FlatService } from '../data/flat.service';

/** Pages about one flat remember which one was looked at last. */
@Injectable({ providedIn: 'root' })
export class ChosenFlatService {
  private readonly flatService = inject(FlatService);

  private readonly chosenId = signal<string | null>(null);

  readonly flats = computed(() =>
    this.flatService.flats().filter(({ status }) => status !== 'REJECTED'),
  );
  readonly flat = computed(() => {
    const [first] = this.flats();
    return this.flatService.flatOf(this.chosenId()) ?? first;
  });

  choose(id: string): void {
    this.chosenId.set(id);
  }
}
