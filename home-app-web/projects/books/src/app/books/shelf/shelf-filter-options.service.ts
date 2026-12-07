import { Injectable, inject, signal } from '@angular/core';
import { BookApiService } from '../data/book-api.service';
import { Binding, PaletteColor } from '../data/book-models';

@Injectable({ providedIn: 'root' })
export class ShelfFilterOptionsService {
  private readonly bookApiService = inject(BookApiService);

  readonly colors = signal<readonly PaletteColor[]>([]);
  readonly bindings = signal<readonly Binding[]>([]);
  readonly languages = signal<readonly string[]>([]);

  load(): void {
    this.bookApiService.filterOptions().subscribe({
      next: (options) => {
        this.colors.set(options.colors ?? []);
        this.bindings.set(options.bindings ?? []);
        this.languages.set(options.languages ?? []);
      },
      error: () => {
        this.colors.set([]);
        this.bindings.set([]);
        this.languages.set([]);
      },
    });
  }

  withChosen<T>(options: readonly T[], chosen: T | null | undefined): readonly T[] {
    return chosen && !options.includes(chosen) ? [...options, chosen] : options;
  }
}
