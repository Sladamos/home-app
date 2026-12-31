import { Injectable, signal } from '@angular/core';

export type TripsDialog =
  | { readonly kind: 'trip'; readonly id: string | null; readonly idea: boolean }
  | { readonly kind: 'place'; readonly id: string | null }
  | { readonly kind: 'stay'; readonly id: string | null }
  | { readonly kind: 'cost'; readonly id: string | null };

@Injectable({ providedIn: 'root' })
export class TripsDialogService {
  private readonly opened = signal<TripsDialog | null>(null);

  readonly current = this.opened.asReadonly();

  open(dialog: TripsDialog): void {
    this.opened.set(dialog);
  }

  close(): void {
    this.opened.set(null);
  }
}
