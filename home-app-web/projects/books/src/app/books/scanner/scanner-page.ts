import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookCover } from '../shared/book-cover';
import { titleWithVolume } from '../shared/book-labels';
import { PhoneScannerService } from './phone-scanner.service';
import { AppIcon, LocalFormatService, PhonePairing, PhonesService } from '@home-app/shell';

@Component({
  selector: 'app-scanner-page',
  imports: [AppIcon, BookCover, PhonePairing, RouterLink, TranslocoDirective],
  templateUrl: './scanner-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ScannerPage implements OnInit, OnDestroy {
  protected readonly titleWithVolume = titleWithVolume;
  protected readonly phoneScannerService = inject(PhoneScannerService);
  protected readonly phonesService = inject(PhonesService);
  protected readonly localFormatService = inject(LocalFormatService);

  ngOnInit(): void {
    this.phonesService.load();
    this.phoneScannerService.enter();
  }

  ngOnDestroy(): void {
    this.phoneScannerService.leave();
  }
}
