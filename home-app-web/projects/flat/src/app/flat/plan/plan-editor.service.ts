import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { FlatApiService } from '../data/flat-api.service';
import { FlatService } from '../data/flat.service';
import { messageKeyOf } from '../shared/problem-message';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { EMPTY_LAYOUT, FlatPlan, PlanLayout } from './plan-models';

export const SAVE_STATES = ['SAVED', 'CHANGED', 'SAVING', 'FAILED'] as const;
export type SaveState = (typeof SAVE_STATES)[number];
export type PlanLoading = 'LOADING' | 'READY' | 'FAILED';

const CHANGED_ELSEWHERE = 'flat.plan.changedElsewhere';
const SAVE_DELAY_MILLIS = 1000;
const LONGEST_HISTORY = 100;
const NO_PLAN: FlatPlan = { revision: 0, layout: EMPTY_LAYOUT };

type Listener = (saved: boolean) => void;

/** A changed plan is kept by itself; one that cannot be kept stays on the screen until it can. */
@Injectable({ providedIn: 'root' })
export class PlanEditorService {
  private readonly flatApiService = inject(FlatApiService);
  private readonly flatService = inject(FlatService);
  private readonly toastService = inject(ToastService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);

  private readonly flatId = signal<string | null>(null);
  private readonly saved = signal(NO_PLAN);
  private readonly shown = signal(EMPTY_LAYOUT);
  private readonly beforePreview = signal<PlanLayout | null>(null);
  private readonly past = signal<readonly PlanLayout[]>([]);
  private readonly future = signal<readonly PlanLayout[]>([]);
  private readonly running = signal(false);
  private readonly failed = signal(false);
  private readonly currentLoading = signal<PlanLoading>('LOADING');
  private listeners: Listener[] = [];
  private timer: ReturnType<typeof setTimeout> | undefined;

  readonly loading = this.currentLoading.asReadonly();
  readonly layout = this.shown.asReadonly();
  readonly canUndo = computed(() => this.past().length > 0);
  readonly canRedo = computed(() => this.future().length > 0);
  private readonly differs = computed(() => !this.same(this.shown(), this.saved().layout));
  readonly unsaved = computed(() => this.differs() || this.running());
  readonly state = computed<SaveState>(() => {
    if (this.running()) {
      return 'SAVING';
    }
    if (!this.differs()) {
      return 'SAVED';
    }
    return this.failed() ? 'FAILED' : 'CHANGED';
  });

  open(flatId: string): void {
    this.close();
    this.flatId.set(flatId);
    this.read(flatId);
  }

  close(): void {
    clearTimeout(this.timer);
    this.flatId.set(null);
    this.running.set(false);
    this.currentLoading.set('LOADING');
    this.show(NO_PLAN);
  }

  refresh(): void {
    const flatId = this.flatId();
    if (flatId && this.state() === 'SAVED' && !this.beforePreview()) {
      this.read(flatId);
    }
  }

  change(layout: PlanLayout): void {
    this.preview(layout);
    this.commitPreview();
  }

  preview(layout: PlanLayout): void {
    this.beforePreview.update((before) => before ?? this.shown());
    this.shown.set(layout);
  }

  commitPreview(): void {
    const before = this.beforePreview();
    this.beforePreview.set(null);
    if (before && !this.same(before, this.shown())) {
      this.past.update((past) => [...past, before].slice(-LONGEST_HISTORY));
      this.future.set([]);
      this.schedule();
    }
  }

  undo(): void {
    const previous = this.past().at(-1);
    if (previous) {
      this.past.update((past) => past.slice(0, -1));
      this.future.update((future) => [...future, this.shown()]);
      this.shown.set(previous);
      this.schedule();
    }
  }

  redo(): void {
    const next = this.future().at(-1);
    if (next) {
      this.future.update((future) => future.slice(0, -1));
      this.past.update((past) => [...past, this.shown()]);
      this.shown.set(next);
      this.schedule();
    }
  }

  saveNow(): void {
    clearTimeout(this.timer);
    this.commitPreview();
    this.save();
  }

  mayLeave(): Promise<boolean> {
    if (this.state() === 'SAVED') {
      return Promise.resolve(true);
    }
    return new Promise((resolve) => {
      this.listeners.push((saved) => {
        if (saved) {
          resolve(true);
        } else {
          void this.unsavedChangesService.mayLeave(true).then(resolve);
        }
      });
      this.saveNow();
    });
  }

  private schedule(): void {
    clearTimeout(this.timer);
    this.timer = setTimeout(() => this.save(), SAVE_DELAY_MILLIS);
  }

  private save(): void {
    const flatId = this.flatId();
    if (this.running() || this.beforePreview()) {
      return;
    }
    if (!flatId || !this.differs()) {
      this.tell(true);
      return;
    }
    clearTimeout(this.timer);
    this.running.set(true);
    const layout = this.shown();
    const plan = { revision: this.saved().revision, layout };
    this.flatApiService.savePlan(flatId, plan).subscribe({
      next: ({ revision }) => this.finish(flatId, { revision, layout }),
      error: (problem: unknown) => this.fail(flatId, problem),
    });
  }

  private finish(flatId: string, plan: FlatPlan): void {
    this.flatService.markPlanned(flatId, true);
    if (flatId !== this.flatId()) {
      return;
    }
    this.running.set(false);
    this.failed.set(false);
    this.saved.set(plan);
    if (!this.differs()) {
      this.tell(true);
    } else if (this.listeners.length > 0) {
      this.save();
    } else {
      this.schedule();
    }
  }

  private fail(flatId: string, problem: unknown): void {
    if (flatId !== this.flatId()) {
      return;
    }
    const messageKey = messageKeyOf(problem);
    this.running.set(false);
    this.failed.set(true);
    this.toastService.show({ messageKey });
    if (messageKey === CHANGED_ELSEWHERE) {
      this.read(flatId);
    }
    this.tell(messageKey === CHANGED_ELSEWHERE);
  }

  private tell(saved: boolean): void {
    const listeners = this.listeners;
    this.listeners = [];
    listeners.forEach((listener) => listener(saved));
  }

  private read(flatId: string): void {
    const shownBefore = this.shown();
    this.flatApiService.plan(flatId).subscribe({
      next: (plan) => {
        const untouched = this.shown() === shownBefore && !this.running();
        if (flatId === this.flatId() && untouched) {
          this.take(plan);
        }
      },
      error: () =>
        this.currentLoading.update((loading) => (loading === 'READY' ? 'READY' : 'FAILED')),
    });
  }

  private take(plan: FlatPlan): void {
    const newer = this.loading() !== 'READY' || plan.revision !== this.saved().revision;
    if (newer) {
      this.show(plan);
    }
    this.currentLoading.set('READY');
  }

  private show(plan: FlatPlan): void {
    this.failed.set(false);
    this.beforePreview.set(null);
    this.past.set([]);
    this.future.set([]);
    this.saved.set(plan);
    this.shown.set(plan.layout);
  }

  private same(first: PlanLayout, second: PlanLayout): boolean {
    return first === second || JSON.stringify(first) === JSON.stringify(second);
  }
}
