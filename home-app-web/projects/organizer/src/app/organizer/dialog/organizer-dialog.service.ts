import { Injectable, signal } from '@angular/core';
import { TaskPlan } from '../data/organizer-models';

export type TaskStart = Omit<TaskPlan, 'id'>;

export type OpenOrganizerDialog =
  | { readonly kind: 'details'; readonly id: string }
  | { readonly kind: 'form'; readonly id: string | null; readonly start: TaskStart | null }
  | { readonly kind: 'phoneTask'; readonly id: string; readonly start: TaskStart }
  | { readonly kind: 'move'; readonly id: string; readonly date: string }
  | { readonly kind: 'completion'; readonly id: string }
  | { readonly kind: 'done'; readonly id: string }
  | { readonly kind: 'warranty'; readonly id: string }
  | { readonly kind: 'warrantyForm'; readonly id: string | null }
  | { readonly kind: 'settings' };

@Injectable({ providedIn: 'root' })
export class OrganizerDialogService {
  private readonly opened = signal<OpenOrganizerDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openTask(id: string): void {
    this.opened.set({ kind: 'details', id });
  }

  addTask(start: TaskStart | null): void {
    this.opened.set({ kind: 'form', id: null, start });
  }

  editTask(id: string): void {
    this.opened.set({ kind: 'form', id, start: null });
  }

  completePhoneTask(id: string, start: TaskStart): void {
    this.opened.set({ kind: 'phoneTask', id, start });
  }

  moveTask(id: string, date: string): void {
    this.opened.set({ kind: 'move', id, date });
  }

  completeTask(id: string): void {
    this.opened.set({ kind: 'completion', id });
  }

  openCompletion(id: string): void {
    this.opened.set({ kind: 'done', id });
  }

  openWarranty(id: string): void {
    this.opened.set({ kind: 'warranty', id });
  }

  addWarranty(): void {
    this.opened.set({ kind: 'warrantyForm', id: null });
  }

  editWarranty(id: string): void {
    this.opened.set({ kind: 'warrantyForm', id });
  }

  openSettings(): void {
    this.opened.set({ kind: 'settings' });
  }

  close(): void {
    this.opened.set(null);
  }
}
