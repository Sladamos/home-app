import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { ToastService } from '../core/toast/toast.service';

const SHORTCUT = '/api/core/desktop-shortcut';

interface DesktopShortcutView {
  readonly available: boolean;
  readonly onDesktop: boolean;
}

const NO_SHORTCUT: DesktopShortcutView = { available: false, onDesktop: false };

@Injectable({ providedIn: 'root' })
export class DesktopShortcutService {
  private readonly http = inject(HttpClient);
  private readonly toastService = inject(ToastService);
  private readonly view = signal<DesktopShortcutView>(NO_SHORTCUT);
  private readonly changing = signal(false);

  readonly available = computed(() => this.view().available);
  readonly onDesktop = computed(() => this.view().onDesktop);
  readonly saving = this.changing.asReadonly();

  load(): void {
    this.http.get<DesktopShortcutView>(SHORTCUT).subscribe({
      next: (view) => this.view.set(view),
      error: () => this.view.set(NO_SHORTCUT),
    });
  }

  change(onDesktop: boolean): void {
    this.changing.set(true);
    this.view.update((view) => ({ ...view, onDesktop }));
    const request: Observable<unknown> = onDesktop
      ? this.http.put<DesktopShortcutView>(SHORTCUT, null)
      : this.http.delete<void>(SHORTCUT);
    request.subscribe({
      next: () => this.changing.set(false),
      error: () => this.failed(!onDesktop),
    });
  }

  private failed(onDesktop: boolean): void {
    this.view.update((view) => ({ ...view, onDesktop }));
    this.changing.set(false);
    this.toastService.show({ messageKey: 'settings.shortcut.failed' });
  }
}
