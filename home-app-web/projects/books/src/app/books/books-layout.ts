import {
  ChangeDetectionStrategy,
  Component,
  DOCUMENT,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { interval } from 'rxjs';
import { EventType, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs/operators';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookBackupService } from './backup/book-backup.service';
import { BOOK_BACKUP_FORMATS, BookBackupFormat, BookShelf, ReadingShelf } from './data/book-models';
import { BookDialog } from './dialog/book-dialog';
import { BookDialogService } from './dialog/book-dialog.service';
import { NewBookDialog } from './dialog/new-book-dialog';
import { PhoneScannerService } from './scanner/phone-scanner.service';
import { BOOK_SPINES } from './shared/book-loader';
import { ShelfService } from './shelf/shelf.service';
import { BookWalkService } from './walk/book-walk.service';
import { AppIcon } from '@home-app/shell';

const PHONE_CHECK_MILLIS = 10_000;

@Component({
  selector: 'app-books-layout',
  imports: [
    AppIcon,
    BookDialog,
    NewBookDialog,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
    TranslocoDirective,
  ],
  templateUrl: './books-layout.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  host: {
    '(window:focus)': 'phoneScannerService.checkWaiting()',
    '(document:visibilitychange)': 'checkWhenShown()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BooksLayout implements OnInit {
  protected readonly shelfService = inject(ShelfService);
  protected readonly bookDialogService = inject(BookDialogService);
  protected readonly bookBackupService = inject(BookBackupService);
  protected readonly phoneScannerService = inject(PhoneScannerService);
  private readonly bookWalkService = inject(BookWalkService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);

  protected readonly backupFormats = BOOK_BACKUP_FORMATS;
  protected readonly choosingBackupFormat = signal(false);

  protected readonly sideShelves: readonly BookShelf[] = ['ALL'];
  protected readonly sideReadings: readonly ReadingShelf[] = ['FINISHED', 'NOT_FINISHED'];
  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );
  protected readonly spines = BOOK_SPINES;
  protected readonly starting = computed(
    () => !this.shelfService.overview() && !this.shelfService.problem(),
  );
  protected readonly onTrashPage = computed(() => this.url().startsWith('/trash'));
  protected readonly onGenresPage = computed(() => this.url().startsWith('/genres'));
  protected readonly onPublishersPage = computed(() => this.url().startsWith('/publishers'));
  protected readonly onStatisticsPage = computed(() => this.url().startsWith('/statistics'));
  protected readonly onScannerPage = computed(() => this.url().startsWith('/scanner'));
  protected readonly onCompletePage = computed(() => this.url().startsWith('/complete'));
  protected readonly onSettingsPage = computed(() => this.url().startsWith('/settings'));
  protected readonly onShelfPage = computed(
    () =>
      !this.onTrashPage() &&
      !this.onGenresPage() &&
      !this.onPublishersPage() &&
      !this.onScannerPage() &&
      !this.onSettingsPage() &&
      !this.onCompletePage() &&
      !this.onStatisticsPage(),
  );

  constructor() {
    interval(PHONE_CHECK_MILLIS)
      .pipe(
        filter(() => this.document.visibilityState === 'visible'),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.phoneScannerService.checkWaiting());
  }

  ngOnInit(): void {
    this.shelfService.refresh();
    this.phoneScannerService.checkWaiting();
  }

  protected checkWhenShown(): void {
    if (this.document.visibilityState === 'visible') {
      this.phoneScannerService.checkWaiting();
    }
  }

  protected showAllBooks(): void {
    if (this.onShelfPage() || this.shelfService.inReading()) {
      this.shelfService.showAllBooks();
    }
    void this.router.navigateByUrl('/');
  }

  protected chooseReading(reading: ReadingShelf): void {
    if (this.onShelfPage() || !this.shelfService.readingChosen(reading)) {
      this.shelfService.chooseReading(reading);
    }
    void this.router.navigateByUrl('/');
  }

  protected chooseWishlist(): void {
    if (this.onShelfPage() || !this.shelfService.wishlistChosen()) {
      this.shelfService.chooseWishlist();
    }
    void this.router.navigateByUrl('/');
  }

  protected openTrash(): void {
    void this.router.navigateByUrl('/trash');
  }

  protected openStatistics(): void {
    void this.router.navigateByUrl('/statistics');
  }

  protected openGenres(): void {
    void this.router.navigateByUrl('/genres');
  }

  protected openPublishers(): void {
    void this.router.navigateByUrl('/publishers');
  }

  protected openScanner(): void {
    void this.router.navigateByUrl('/scanner');
  }

  protected openCompleteData(): void {
    void this.router.navigateByUrl('/complete');
  }

  protected toggleBackupFormats(): void {
    this.choosingBackupFormat.update((choosing) => !choosing);
  }

  protected downloadBackup(format: BookBackupFormat): void {
    this.choosingBackupFormat.set(false);
    this.bookBackupService.download(format);
  }

  protected restoreBackup(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.bookBackupService.restore(file);
    }
  }
}
