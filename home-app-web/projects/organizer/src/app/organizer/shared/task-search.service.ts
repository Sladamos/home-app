import { Injectable, computed, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class TaskSearchService {
  readonly query = signal('');
  readonly searched = computed(() => this.query().trim());

  private readonly plainQuery = computed(() => this.plain(this.searched()));

  matches(title: string): boolean {
    return this.plain(title).includes(this.plainQuery());
  }

  private plain(text: string): string {
    return text
      .toLowerCase()
      .replaceAll('ł', 'l')
      .normalize('NFD')
      .replace(/\p{Diacritic}/gu, '');
  }
}
