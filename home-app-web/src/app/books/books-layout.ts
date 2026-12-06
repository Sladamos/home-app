import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs/operators';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../shared/app-icon';
import { BookBackupService } from './backup/book-backup.service';
import { BOOK_BACKUP_FORMATS, BookBackupFormat, BookShelf } from './data/book-models';
import { BookDialog } from './dialog/book-dialog';
import { BookDialogService } from './dialog/book-dialog.service';
import { NewBookDialog } from './dialog/new-book-dialog';
import { PhoneScannerService } from './scanner/phone-scanner.service';
import { ShelfService } from './shelf/shelf.service';
import { BookWalkService } from './walk/book-walk.service';

const SPINE_COLORS = [
  '#6d28d9',
  '#b4532a',
  '#1f5f4a',
  '#8b1e2d',
  '#1d5e78',
  '#b8891a',
  '#7e2a5a',
  '#253a7a',
];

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
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BooksLayout implements OnInit {
  protected readonly shelfService = inject(ShelfService);
  protected readonly bookDialogService = inject(BookDialogService);
  protected readonly bookBackupService = inject(BookBackupService);
  protected readonly phoneScannerService = inject(PhoneScannerService);
  private readonly bookWalkService = inject(BookWalkService);
  private readonly router = inject(Router);

  protected readonly backupFormats = BOOK_BACKUP_FORMATS;
  protected readonly choosingBackupFormat = signal(false);

  protected readonly sideShelves: readonly BookShelf[] = ['ALL'];
  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );
  protected readonly spines = SPINE_COLORS.map((color, index) => ({
    color,
    height: `${58 + ((index * 23) % 38)}px`,
  }));
  protected readonly starting = computed(
    () => !this.shelfService.overview() && !this.shelfService.problem(),
  );
  protected readonly onTrashPage = computed(() => this.url().startsWith('/books/trash'));
  protected readonly onGenresPage = computed(() => this.url().startsWith('/books/genres'));
  protected readonly onStatisticsPage = computed(() => this.url().startsWith('/books/statistics'));
  protected readonly onSettingsPage = computed(() => this.url().startsWith('/books/settings'));
  protected readonly onScannerPage = computed(() => this.url().startsWith('/books/scanner'));
  protected readonly onShelfPage = computed(
    () =>
      !this.onTrashPage() &&
      !this.onGenresPage() &&
      !this.onScannerPage() &&
      !this.onStatisticsPage() &&
      !this.onSettingsPage(),
  );

  ngOnInit(): void {
    this.shelfService.refresh();
    this.phoneScannerService.checkAvailability();
  }

  protected choose(shelf: BookShelf): void {
    this.shelfService.choose(shelf);
    void this.router.navigateByUrl('/books');
  }

  protected openTrash(): void {
    void this.router.navigateByUrl('/books/trash');
  }

  protected openStatistics(): void {
    void this.router.navigateByUrl('/books/statistics');
  }

  protected openSettings(): void {
    void this.router.navigateByUrl('/books/settings');
  }

  protected openGenres(): void {
    void this.router.navigateByUrl('/books/genres');
  }

  protected openScanner(): void {
    void this.router.navigateByUrl('/books/scanner');
  }

  protected completeMissingIsbns(): void {
    const books = this.shelfService.booksWithoutIsbn().map((book) => ({
      id: book.id ?? '',
      title: book.title ?? '',
    }));
    this.bookWalkService.start({ kind: 'missingIsbn' }, books);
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
