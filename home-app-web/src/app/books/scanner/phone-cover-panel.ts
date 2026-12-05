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
import { TranslocoDirective } from '@jsverse/transloco';
import { EMPTY, Subscription, catchError, filter, switchMap, take, timer } from 'rxjs';
import { AppIcon } from '../../shared/app-icon';
import { BookScannerApiService } from './book-scanner-api.service';
import { SCAN_REFRESH_MILLIS } from './phone-scanner.service';

type PhoneCoverState = 'starting' | 'waiting' | 'expired' | 'failed';

@Component({
  selector: 'app-phone-cover-panel',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  templateUrl: './phone-cover-panel.html',
  host: { '(click)': 'onScrimClick($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhoneCoverPanel implements OnInit {
  readonly title = input('');
  readonly picked = output<Blob>();
  readonly closed = output();

  private readonly bookScannerApiService = inject(BookScannerApiService);
  private readonly sessionId = crypto.randomUUID();
  private watching: Subscription | null = null;

  protected readonly state = signal<PhoneCoverState>('starting');
  protected readonly pairingCode = signal<string | null>(null);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.end());
  }

  ngOnInit(): void {
    this.start();
  }

  protected start(): void {
    this.state.set('starting');
    this.bookScannerApiService.startSession(this.sessionId, this.title().trim() || null).subscribe({
      next: (started) => {
        this.pairingCode.set(started.pairingCode ?? null);
        this.state.set('waiting');
        this.watch();
      },
      error: () => this.state.set('failed'),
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
            this.state.set('expired');
          }
          return view.covers?.forBook === true;
        }),
        take(1),
        switchMap(() => this.bookScannerApiService.bookCover(this.sessionId)),
      )
      .subscribe({
        next: (photo) => this.picked.emit(photo),
        error: () => this.state.set('failed'),
      });
  }

  private end(): void {
    this.watching?.unsubscribe();
    this.bookScannerApiService.endSession(this.sessionId).subscribe({ error: () => undefined });
  }
}
