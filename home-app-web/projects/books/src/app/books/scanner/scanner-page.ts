import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookCover } from '../shared/book-cover';
import { titleWithVolume } from '../shared/book-labels';
import { PhoneScannerService } from './phone-scanner.service';
import { AppIcon, LocalFormatService } from '@home-app/shell';

@Component({
  selector: 'app-scanner-page',
  imports: [AppIcon, BookCover, RouterLink, TranslocoDirective],
  templateUrl: './scanner-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ScannerPage implements OnInit {
  protected readonly titleWithVolume = titleWithVolume;
  protected readonly phoneScannerService = inject(PhoneScannerService);
  protected readonly localFormatService = inject(LocalFormatService);

  ngOnInit(): void {
    this.phoneScannerService.enter();
  }
}
