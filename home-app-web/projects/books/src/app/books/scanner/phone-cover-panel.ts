import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { EMPTY, Subscription, catchError, filter, switchMap, take, timer } from 'rxjs';
import { BookScannerApiService } from './book-scanner-api.service';
import { SCAN_REFRESH_MILLIS } from './phone-scanner.service';
import { AppIcon, PhonePairing, PhonesService } from '@home-app/shell';

@Component({
  selector: 'app-phone-cover-panel',
  imports: [A11yModule, AppIcon, PhonePairing, TranslocoDirective],
  templateUrl: './phone-cover-panel.html',
  host: { '(click)': 'onScrimClick($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhoneCoverPanel implements OnInit {
  readonly title = input('');
  readonly picked = output<Blob>();
  readonly closed = output();

  private readonly bookScannerApiService = inject(BookScannerApiService);
  private readonly translocoService = inject(TranslocoService);
  private readonly sessionId = crypto.randomUUID();
  private watching: Subscription | null = null;

  protected readonly phonesService = inject(PhonesService);
  protected readonly failed = signal(false);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.end());
  }

  ngOnInit(): void {
    this.phonesService.load();
    this.start();
  }

  private start(): void {
    const coverFor =
      this.title().trim() || this.translocoService.translate<string>('books.form.newTitle');
    this.bookScannerApiService.startSession(this.sessionId, coverFor).subscribe({
      next: () => this.watch(),
      error: () => this.failed.set(true),
    });
  }

  protected close(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();
    this.closed.emit();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('lookup-scrim')) {
      this.close(event);
    }
  }

  private watch(): void {
    this.watching?.unsubscribe();
    this.watching = timer(0, SCAN_REFRESH_MILLIS)
      .pipe(
        switchMap(() =>
          this.bookScannerApiService.session(this.sessionId).pipe(catchError(() => EMPTY)),
        ),
        filter((view) => {
          if (view.expired) {
            this.start();
          }
          return view.covers?.forBook === true;
        }),
        take(1),
        switchMap(() => this.bookScannerApiService.bookCover(this.sessionId)),
      )
      .subscribe({
        next: (photo) => this.picked.emit(photo),
        error: () => this.failed.set(true),
      });
  }

  private end(): void {
    this.watching?.unsubscribe();
    this.bookScannerApiService.endSession(this.sessionId).subscribe({ error: () => undefined });
  }
}
