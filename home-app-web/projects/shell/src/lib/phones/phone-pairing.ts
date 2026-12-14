import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { EMPTY, Subscription, catchError, switchMap, timer } from 'rxjs';
import { LocalFormatService } from '../core/i18n/local-format.service';
import { PhoneApiService } from './phone-api.service';
import { PhonePairingView, StartedPhonePairing, WaitingPhone } from './phone-models';
import { PhonesService } from './phones.service';

export const PAIRING_REFRESH_MILLIS = 2000;

export type PhonePairingState = 'starting' | 'ready' | 'expired' | 'failed';

@Component({
  selector: 'app-phone-pairing',
  imports: [TranslocoDirective],
  templateUrl: './phone-pairing.html',
  styleUrl: './phone-pairing.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhonePairing implements OnInit {
  readonly connected = output();

  private readonly phoneApiService = inject(PhoneApiService);
  protected readonly phonesService = inject(PhonesService);
  protected readonly localFormatService = inject(LocalFormatService);
  private pairingId: string | null = null;
  private watching: Subscription | null = null;

  protected readonly state = signal<PhonePairingState>('starting');
  protected readonly pairing = signal<StartedPhonePairing | null>(null);
  protected readonly waitingPhone = signal<WaitingPhone | null>(null);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.end());
  }

  ngOnInit(): void {
    this.start();
  }

  protected start(): void {
    this.end();
    const pairingId = crypto.randomUUID();
    this.pairingId = pairingId;
    this.state.set('starting');
    this.pairing.set(null);
    this.waitingPhone.set(null);
    this.phoneApiService.startPairing(pairingId).subscribe({
      next: (pairing) => {
        if (this.pairingId !== pairingId) {
          this.cancel(pairingId);
          return;
        }
        this.pairing.set(pairing);
        this.state.set('ready');
        this.watch(pairingId);
      },
      error: () => this.state.set('failed'),
    });
  }

  protected confirm(): void {
    const pairingId = this.pairingId;
    if (!pairingId) {
      return;
    }
    this.watching?.unsubscribe();
    this.phoneApiService.confirmPairing(pairingId).subscribe({
      next: () => {
        this.pairingId = null;
        this.phonesService.load();
        this.connected.emit();
      },
      error: () => this.state.set('failed'),
    });
  }

  private watch(pairingId: string): void {
    this.watching = timer(PAIRING_REFRESH_MILLIS, PAIRING_REFRESH_MILLIS)
      .pipe(switchMap(() => this.phoneApiService.pairing(pairingId).pipe(catchError(() => EMPTY))))
      .subscribe((view) => this.show(view));
  }

  private show(view: PhonePairingView): void {
    if (view.expired) {
      this.watching?.unsubscribe();
      this.waitingPhone.set(null);
      this.state.set('expired');
      return;
    }
    this.waitingPhone.set(view.waitingPhone);
  }

  private end(): void {
    this.watching?.unsubscribe();
    const pairingId = this.pairingId;
    this.pairingId = null;
    if (pairingId) {
      this.cancel(pairingId);
    }
  }

  private cancel(pairingId: string): void {
    this.phoneApiService.cancelPairing(pairingId).subscribe({ error: () => undefined });
  }
}
