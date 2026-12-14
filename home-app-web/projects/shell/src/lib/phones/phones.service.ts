import { Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService } from '../core/confirm/confirm.service';
import { ToastService } from '../core/toast/toast.service';
import { PhoneApiService } from './phone-api.service';
import { ConnectedPhone, PhonesView } from './phone-models';

const NO_PHONES: PhonesView = { available: false, phoneAppUrl: '', phones: [] };

@Injectable({ providedIn: 'root' })
export class PhonesService {
  private readonly phoneApiService = inject(PhoneApiService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly view = signal<PhonesView>(NO_PHONES);

  readonly available = computed(() => this.view().available);
  readonly phoneAppUrl = computed(() => this.view().phoneAppUrl);
  readonly phones = computed(() => this.view().phones);

  load(): void {
    this.phoneApiService.phones().subscribe({
      next: (view) => this.view.set(view),
      error: () => undefined,
    });
  }

  disconnect(phone: ConnectedPhone): void {
    this.confirmService.ask({
      titleKey: 'phones.disconnect.title',
      textKey: 'phones.disconnect.text',
      params: { name: phone.name },
      cancelKey: 'app.cancel',
      confirmKey: 'phones.disconnect.ok',
      danger: true,
      onConfirm: () => this.disconnectNow(phone.id),
    });
  }

  private disconnectNow(phoneId: string): void {
    this.phoneApiService.disconnect(phoneId).subscribe({
      next: () => this.load(),
      error: () => this.toastService.show({ messageKey: 'phones.disconnect.failed' }),
    });
  }
}
