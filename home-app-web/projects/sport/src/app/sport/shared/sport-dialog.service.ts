import { Injectable, signal } from '@angular/core';

export type OpenSportDialog =
  | { readonly kind: 'swim'; readonly id: string | null }
  | { readonly kind: 'weight'; readonly id: string | null }
  | { readonly kind: 'bloodPressure'; readonly id: string | null };

@Injectable({ providedIn: 'root' })
export class SportDialogService {
  private readonly opened = signal<OpenSportDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openSwim(id: string | null): void {
    this.opened.set({ kind: 'swim', id });
  }

  openWeight(id: string | null): void {
    this.opened.set({ kind: 'weight', id });
  }

  openBloodPressure(id: string | null): void {
    this.opened.set({ kind: 'bloodPressure', id });
  }

  close(): void {
    this.opened.set(null);
  }
}
