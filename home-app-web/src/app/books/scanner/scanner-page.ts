import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';
import { BookCover } from '../shared/book-cover';
import { PhoneScannerService } from './phone-scanner.service';

export const SCANNER_DOWNLOAD_URL = 'https://github.com/Sladamos/home-app/releases?q=telefon';

@Component({
  selector: 'app-scanner-page',
  imports: [AppIcon, BookCover, RouterLink, TranslocoDirective],
  templateUrl: './scanner-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ScannerPage implements OnInit {
  protected readonly phoneScannerService = inject(PhoneScannerService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly downloadUrl = SCANNER_DOWNLOAD_URL;

  ngOnInit(): void {
    this.phoneScannerService.enter();
  }
}
