import { Injectable, signal } from '@angular/core';

const TOAST_DURATION_MS = 5000;

export interface Toast {
  readonly messageKey: string;
  readonly params: Record<string, string | number>;
  readonly undo: (() => void) | null;
  readonly gone: (() => void) | null;
}

export interface ToastRequest {
  readonly messageKey: string;
  readonly params?: Record<string, string | number>;
  readonly undo?: () => void;
  readonly gone?: () => void;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly shown = signal<Toast | null>(null);
  private hideTimer: ReturnType<typeof setTimeout> | null = null;

  readonly current = this.shown.asReadonly();

  show(request: ToastRequest): void {
    this.dismiss();
    this.shown.set({
      messageKey: request.messageKey,
      params: request.params ?? {},
      undo: request.undo ?? null,
      gone: request.gone ?? null,
    });
    this.restartTimer();
  }

  undo(): void {
    const toast = this.hide();
    toast?.undo?.();
  }

  dismiss(): void {
    const toast = this.hide();
    toast?.gone?.();
  }

  private hide(): Toast | null {
    const toast = this.shown();
    this.shown.set(null);
    this.stopTimer();
    return toast;
  }

  private restartTimer(): void {
    this.stopTimer();
    this.hideTimer = setTimeout(() => this.dismiss(), TOAST_DURATION_MS);
  }

  private stopTimer(): void {
    if (this.hideTimer !== null) {
      clearTimeout(this.hideTimer);
      this.hideTimer = null;
    }
  }
}
