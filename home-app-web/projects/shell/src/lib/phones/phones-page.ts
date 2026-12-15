import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../app-icon';
import { ClockService } from '../core/clock.service';
import { LocalFormatService } from '../core/i18n/local-format.service';
import { ConnectedPhone } from './phone-models';
import { PhonePairing } from './phone-pairing';
import { PhonesService } from './phones.service';

const DAY_MILLIS = 24 * 60 * 60 * 1000;
const WARNING_DAYS = 7;

@Component({
  selector: 'app-phones-page',
  imports: [AppIcon, PhonePairing, TranslocoDirective],
  templateUrl: './phones-page.html',
  styleUrl: './phones-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhonesPage implements OnInit {
  protected readonly phonesService = inject(PhonesService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly pairing = signal(false);
  private readonly clockService = inject(ClockService);

  ngOnInit(): void {
    this.phonesService.load();
  }

  protected disconnectsSoon(phone: ConnectedPhone): boolean {
    const left = new Date(phone.disconnectsAt).getTime() - this.clockService.now().getTime();
    return left < WARNING_DAYS * DAY_MILLIS;
  }
}
