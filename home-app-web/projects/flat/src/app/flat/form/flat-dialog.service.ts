import { Injectable, signal } from '@angular/core';

export interface OpenedFlatForm {
  readonly flatId: string | null;
}

@Injectable({ providedIn: 'root' })
export class FlatDialogService {
  private readonly current = signal<OpenedFlatForm | null>(null);

  readonly opened = this.current.asReadonly();

  openNew(): void {
    this.current.set({ flatId: null });
  }

  edit(flatId: string): void {
    this.current.set({ flatId });
  }

  close(): void {
    this.current.set(null);
  }
}
