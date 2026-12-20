import { Injectable, signal } from '@angular/core';
import { TaskPlan } from '../data/organizer-models';
import { WarrantyStart } from '../warranty/warranty-draft.service';

export type TaskStart = Omit<TaskPlan, 'id'>;

export type OpenOrganizerDialog =
  | { readonly kind: 'details'; readonly id: string }
  | { readonly kind: 'form'; readonly id: string | null; readonly start: TaskStart | null }
  | { readonly kind: 'phoneTask'; readonly id: string; readonly start: TaskStart }
  | { readonly kind: 'move'; readonly id: string; readonly date: string }
  | { readonly kind: 'completion'; readonly id: string }
  | { readonly kind: 'done'; readonly id: string }
  | { readonly kind: 'clearHistory' }
  | { readonly kind: 'warranty'; readonly id: string }
  | {
      readonly kind: 'warrantyForm';
      readonly id: string | null;
      readonly start: WarrantyStart | null;
    }
  | { readonly kind: 'equipment'; readonly id: string }
  | { readonly kind: 'equipmentForm'; readonly id: string | null }
  | { readonly kind: 'checklistForm'; readonly id: string | null };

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

  clearHistory(): void {
    this.opened.set({ kind: 'clearHistory' });
  }

  openWarranty(id: string): void {
    this.opened.set({ kind: 'warranty', id });
  }

  addWarranty(start: WarrantyStart | null): void {
    this.opened.set({ kind: 'warrantyForm', id: null, start });
  }

  editWarranty(id: string): void {
    this.opened.set({ kind: 'warrantyForm', id, start: null });
  }

  openEquipment(id: string): void {
    this.opened.set({ kind: 'equipment', id });
  }

  addEquipment(): void {
    this.opened.set({ kind: 'equipmentForm', id: null });
  }

  editEquipment(id: string): void {
    this.opened.set({ kind: 'equipmentForm', id });
  }

  addChecklist(): void {
    this.opened.set({ kind: 'checklistForm', id: null });
  }

  editChecklist(id: string): void {
    this.opened.set({ kind: 'checklistForm', id });
  }

  close(): void {
    this.opened.set(null);
  }
}
