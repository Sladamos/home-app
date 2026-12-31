import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService } from '../core/confirm/confirm.service';
import { ToastService } from '../core/toast/toast.service';
import { GuestApiService } from './guest-api.service';
import { GuestView, GuestsView, HostView, ShownCode } from './guest-models';

const NO_GUESTS: GuestsView = { available: false, hostName: null, modules: [], guests: [] };
const NOBODY: HostView = { state: 'NONE', hostName: null };

@Injectable({ providedIn: 'root' })
export class GuestsService {
  private readonly guestApiService = inject(GuestApiService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly view = signal<GuestsView>(NO_GUESTS);
  private readonly hostView = signal<HostView>(NOBODY);
  private readonly code = signal<ShownCode | null>(null);
  private readonly hostFailure = signal<string | null>(null);
  private readonly busy = signal(false);

  readonly available = computed(() => this.view().available);
  readonly hostName = computed(() => this.view().hostName);
  readonly modules = computed(() => this.view().modules);
  readonly guests = computed(() => this.view().guests);
  readonly host = this.hostView.asReadonly();
  readonly shownCode = this.code.asReadonly();
  readonly hostError = this.hostFailure.asReadonly();
  readonly working = this.busy.asReadonly();

  load(): void {
    this.guestApiService
      .guests()
      .subscribe({ next: (view) => this.view.set(view), error: () => undefined });
    this.guestApiService
      .host()
      .subscribe({ next: (view) => this.hostView.set(view), error: () => undefined });
  }

  nameHost(name: string): void {
    this.guestApiService.nameHost(name.trim()).subscribe({
      next: (view) => this.view.set(view),
      error: (error: unknown) => this.toastService.show({ messageKey: this.messageOf(error) }),
    });
  }

  add(name: string, modules: readonly string[], done: () => void): void {
    const guestId = crypto.randomUUID();
    this.busy.set(true);
    this.guestApiService.putGuest(guestId, name.trim(), modules).subscribe({
      next: (view) => {
        this.view.set(view);
        done();
        this.showCode(guestId, name.trim());
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.toastService.show({ messageKey: this.messageOf(error) });
      },
    });
  }

  newCode(guest: GuestView): void {
    this.confirmService.ask({
      titleKey: 'guests.newCode.title',
      textKey: 'guests.newCode.text',
      params: { name: guest.name },
      cancelKey: 'app.cancel',
      confirmKey: 'guests.newCode.ok',
      danger: false,
      onConfirm: () => this.showCode(guest.id, guest.name),
    });
  }

  hideCode(): void {
    this.code.set(null);
  }

  share(guest: GuestView, moduleId: string, shared: boolean): void {
    const modules = shared
      ? [...guest.modules, moduleId]
      : guest.modules.filter((module) => module !== moduleId);
    this.change(guest, { modules });
  }

  block(guest: GuestView): void {
    this.change(guest, { blocked: !guest.blocked });
  }

  remove(guest: GuestView): void {
    this.confirmService.ask({
      titleKey: 'guests.remove.title',
      textKey: 'guests.remove.text',
      params: { name: guest.name },
      cancelKey: 'app.cancel',
      confirmKey: 'guests.remove.ok',
      danger: true,
      onConfirm: () =>
        this.guestApiService.removeGuest(guest.id).subscribe({
          next: (view) => {
            this.view.set(view);
            this.code.set(null);
          },
          error: (error: unknown) => this.toastService.show({ messageKey: this.messageOf(error) }),
        }),
    });
  }

  connect(code: string, done: () => void): void {
    this.hostFailure.set(null);
    this.busy.set(true);
    this.guestApiService.connect(code.trim()).subscribe({
      next: (view) => {
        this.busy.set(false);
        this.hostView.set(view);
        done();
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.hostFailure.set(this.messageOf(error));
      },
    });
  }

  disconnect(): void {
    this.confirmService.ask({
      titleKey: 'guests.host.disconnect.title',
      textKey: 'guests.host.disconnect.text',
      params: { name: this.hostView().hostName ?? '' },
      cancelKey: 'app.cancel',
      confirmKey: 'guests.host.disconnect.ok',
      danger: true,
      onConfirm: () =>
        this.guestApiService.disconnect().subscribe({
          next: (view) => this.hostView.set(view),
          error: (error: unknown) => this.toastService.show({ messageKey: this.messageOf(error) }),
        }),
    });
  }

  private change(guest: GuestView, changes: object): void {
    this.guestApiService.changeGuest(guest.id, changes).subscribe({
      next: (view) => this.view.set(view),
      error: (error: unknown) => this.toastService.show({ messageKey: this.messageOf(error) }),
    });
  }

  private showCode(guestId: string, guestName: string): void {
    this.busy.set(true);
    this.guestApiService.newCode(guestId).subscribe({
      next: (shown) => {
        this.busy.set(false);
        this.code.set({ guestName, code: shown.code });
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.toastService.show({ messageKey: this.messageOf(error) });
      },
    });
  }

  private messageOf(error: unknown): string {
    const body =
      error instanceof HttpErrorResponse ? (error.error as { messageKey?: unknown }) : null;
    const key = typeof body?.messageKey === 'string' ? body.messageKey : '';
    return key.startsWith('guests.')
      ? `guests.errors.${key.slice('guests.'.length)}`
      : 'guests.errors.failed';
  }
}
