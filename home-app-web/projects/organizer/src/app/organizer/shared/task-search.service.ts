import { Injectable, computed, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class TaskSearchService {
  readonly query = signal('');
  readonly searched = computed(() => this.query().trim());

  private readonly plainQuery = computed(() => this.plain(this.searched()));

  matches(title: string): boolean {
    return this.plain(title).includes(this.plainQuery());
  }

  placeIn(text: string): number {
    return this.plain(text).indexOf(this.plainQuery());
  }

  lengthIn(text: string): number {
    return this.placeIn(text) < 0 ? 0 : this.plainQuery().length;
  }

  private plain(text: string): string {
    return text
      .toLowerCase()
      .replaceAll('ł', 'l')
      .normalize('NFD')
      .replace(/\p{Diacritic}/gu, '');
  }
}
