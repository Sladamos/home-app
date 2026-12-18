import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '../core/toast/toast.service';
import { AppLanguage } from '../core/i18n/app-language';

const CHOICE = '/api/core/module-choice';

export interface OfferedModule {
  readonly id: string;
  readonly names: Readonly<Record<AppLanguage, string>>;
  readonly version: string;
  readonly requiredCore: string;
  readonly installed: boolean;
  readonly downloadBytes: number;
  readonly chosen: boolean;
  readonly available: boolean;
}

interface ModuleChoiceView {
  readonly available: boolean;
  readonly downloadableKnown: boolean;
  readonly restartNeeded: boolean;
  readonly modules: readonly OfferedModule[];
}

export type ModuleChoiceState = 'loading' | 'failed' | 'ready' | 'restarting' | 'unavailable';

@Injectable({ providedIn: 'root' })
export class ModuleChoiceService {
  private readonly http = inject(HttpClient);
  private readonly toastService = inject(ToastService);
  private readonly view = signal<ModuleChoiceView | null>(null);
  private readonly currentState = signal<ModuleChoiceState>('loading');
  private readonly changing = signal<string | null>(null);

  readonly state = this.currentState.asReadonly();
  readonly changedModule = this.changing.asReadonly();
  readonly modules = computed(() => this.view()?.modules ?? []);
  readonly downloadableKnown = computed(() => this.view()?.downloadableKnown ?? true);
  readonly restartNeeded = computed(() => this.view()?.restartNeeded ?? false);

  load(): void {
    if (this.currentState() === 'restarting') {
      return;
    }
    this.currentState.set('loading');
    this.http.get<ModuleChoiceView>(CHOICE).subscribe({
      next: (view) => this.show(view),
      error: () => this.currentState.set('failed'),
    });
  }

  change(module: OfferedModule, chosen: boolean): void {
    const address = `${CHOICE}/modules/${module.id}`;
    this.changing.set(module.id);
    const request = chosen
      ? this.http.put<ModuleChoiceView>(address, null)
      : this.http.delete<ModuleChoiceView>(address);
    request.subscribe({
      next: (view) => {
        this.changing.set(null);
        this.show(view);
      },
      error: () => {
        this.changing.set(null);
        this.toastService.show({ messageKey: 'settings.modules.failed' });
      },
    });
  }

  isOnlyOne(module: OfferedModule): boolean {
    return module.chosen && this.modules().filter(({ chosen }) => chosen).length === 1;
  }

  restart(): void {
    this.currentState.set('restarting');
    this.http.put<void>(`${CHOICE}/restart`, null).subscribe({
      error: () => {
        this.currentState.set('ready');
        this.toastService.show({ messageKey: 'settings.modules.restartFailed' });
      },
    });
  }

  private show(view: ModuleChoiceView): void {
    this.view.set(view);
    this.currentState.set(view.available ? 'ready' : 'unavailable');
  }
}
