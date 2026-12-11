import { DestroyRef, Injectable, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Subscription, catchError, switchMap, timer } from 'rxjs';
import { BookApiService } from '../data/book-api.service';
import { NewCover, STARTING_COVER_COLORS, ScanSessionView } from '../data/book-models';
import { BookDialogService } from '../dialog/book-dialog.service';
import { emptyDraft } from '../dialog/book-draft';
import { ShelfService } from '../shelf/shelf.service';
import { BookScannerApiService } from './book-scanner-api.service';
import { ConfirmService, ToastService } from '@home-app/shell';

export const SCAN_REFRESH_MILLIS = 2000;

export type PairingState = 'starting' | 'ready' | 'failed';

export interface ScannedBookFound {
  readonly title: string;
  readonly volume: number | undefined;
  readonly authors: string;
  readonly coverUrl: string | null;
}

export type ScannedBookLookup = 'searching' | 'notFound' | ScannedBookFound;

export interface ScannedBookRow {
  readonly isbn: string;
  readonly inLibrary: boolean;
  readonly withCover: boolean;
  readonly phoneCoverUrl: string | null;
  readonly lookup: ScannedBookLookup;
  readonly found: ScannedBookFound | null;
}

export interface CoveredBookRow {
  readonly id: string;
  readonly title: string;
  readonly volume: number | undefined;
  readonly author: string;
  readonly color: string | undefined;
  readonly coverUrl: string | null;
}

export interface NewCoverRow {
  readonly isbn: string;
  readonly photoUrl: string;
  readonly books: readonly CoveredBookRow[];
}

interface ScannedIsbn {
  readonly isbn: string;
  readonly inLibrary: boolean;
  readonly withCover: boolean;
}

interface ScanSession {
  readonly id: string;
  readonly pairingCode: string;
  readonly expiresAt: string;
}

@Injectable({ providedIn: 'root' })
export class PhoneScannerService {
  private readonly bookScannerApiService = inject(BookScannerApiService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookDialogService = inject(BookDialogService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly shelfService = inject(ShelfService);

  private readonly availableAnswer = signal(false);
  private readonly phoneAppAnswer = signal<string | null>(null);
  private readonly session = signal<ScanSession | null>(null);
  private readonly pairing = signal<PairingState>('starting');
  private readonly sessionExpired = signal(false);
  private readonly scannedIsbns = signal<readonly ScannedIsbn[]>([]);
  private readonly scannedCovers = signal<readonly NewCover[]>([]);
  private readonly lookups = signal<Readonly<Record<string, ScannedBookLookup>>>({});
  private readonly addingIsbn = signal<string | null>(null);
  private readonly addingInOrder = signal(false);
  private forgottenIsbns = new Set<string>();
  private refreshing: Subscription | null = null;

  readonly available = this.availableAnswer.asReadonly();
  readonly phoneAppUrl = this.phoneAppAnswer.asReadonly();
  readonly pairingState = this.pairing.asReadonly();
  readonly pairingCode = computed(() => this.session()?.pairingCode ?? null);
  readonly expiresAt = computed(() => this.session()?.expiresAt ?? null);
  readonly expired = this.sessionExpired.asReadonly();
  readonly adding = this.addingIsbn.asReadonly();
  readonly inOrder = this.addingInOrder.asReadonly();
  readonly books = computed<ScannedBookRow[]>(() =>
    this.scannedIsbns().map((scanned) => {
      const lookup = this.lookups()[scanned.isbn] ?? 'searching';
      const phoneCoverUrl = scanned.withCover ? this.phoneCoverUrl(scanned.isbn) : null;
      return {
        ...scanned,
        phoneCoverUrl,
        lookup,
        found: typeof lookup === 'object' ? lookup : null,
      };
    }),
  );
  readonly newCovers = computed<NewCoverRow[]>(() =>
    this.scannedCovers().map((cover) => ({
      isbn: cover.isbn ?? '',
      photoUrl: this.phoneCoverUrl(cover.isbn ?? '') ?? '',
      books: (cover.books ?? []).map((book) => ({
        id: book.id ?? '',
        title: book.title ?? '',
        volume: book.cover?.volumeNumber,
        author: book.cover?.author ?? '',
        color: book.cover?.color,
        coverUrl: book.cover?.coverId
          ? this.bookApiService.coverThumbnailUrl(book.cover.coverId)
          : null,
      })),
    })),
  );
  readonly booksToAdd = computed(() => this.books().filter((book) => !book.inLibrary));

  constructor() {
    this.bookDialogService.closings
      .pipe(takeUntilDestroyed(inject(DestroyRef)))
      .subscribe((closing) => this.dialogClosed(closing.added));
  }

  checkAvailability(): void {
    this.bookScannerApiService
      .scannerStatus()
      .pipe(catchError(() => EMPTY))
      .subscribe((status) => this.availableAnswer.set(status.available === true));
  }

  enter(): void {
    this.bookScannerApiService.scannerStatus().subscribe({
      next: (status) => {
        this.availableAnswer.set(status.available === true);
        this.phoneAppAnswer.set(status.phoneAppUrl ?? null);
        if (status.available) {
          this.open();
        }
      },
      error: () => this.pairing.set('failed'),
    });
  }

  private open(): void {
    const session = this.session();
    if (session) {
      this.watch(session.id);
      return;
    }
    this.startSession(crypto.randomUUID());
  }

  renew(): void {
    const session = this.session();
    this.startSession(session?.id ?? crypto.randomUUID());
  }

  add(isbn: string): void {
    this.addingIsbn.set(isbn);
    const draft = {
      ...emptyDraft(
        STARTING_COVER_COLORS[this.scannedIsbns().length % STARTING_COVER_COLORS.length],
      ),
      isbn,
    };
    const session = this.session();
    const withCover = this.scannedIsbns().some((book) => book.isbn === isbn && book.withCover);
    if (!session || !withCover) {
      this.bookDialogService.openNewBook(draft, true);
      return;
    }
    this.bookScannerApiService.cover(session.id, isbn).subscribe({
      next: (file) => {
        const photo = { kind: 'chosen' as const, file, url: URL.createObjectURL(file) };
        this.bookDialogService.openNewBook({ ...draft, photo }, true);
      },
      error: () => this.bookDialogService.openNewBook(draft, true),
    });
  }

  replaceCover(isbn: string, bookId: string): void {
    const session = this.session();
    if (!session) {
      return;
    }
    this.bookScannerApiService
      .cover(session.id, isbn)
      .pipe(switchMap((file) => this.bookApiService.changeCover(bookId, file)))
      .subscribe({
        next: () => {
          this.forget(isbn);
          this.shelfService.refresh();
          this.toastService.show({ messageKey: 'books.scanner.covers.replaced' });
        },
        error: () => this.toastService.show({ messageKey: 'books.scanner.covers.failed' }),
      });
  }

  rejectCover(isbn: string): void {
    this.forget(isbn);
  }

  addInOrder(): void {
    const first = this.booksToAdd()[0];
    if (!first) {
      return;
    }
    this.addingInOrder.set(true);
    this.add(first.isbn);
  }

  skip(isbn: string): void {
    const skipped = this.scannedIsbns().find((book) => book.isbn === isbn);
    if (!skipped) {
      return;
    }
    this.hide(isbn);
    this.toastService.show({
      messageKey: 'books.scanner.skipped',
      undo: () => this.bringBack(skipped),
      gone: () => this.forget(isbn),
    });
  }

  leave(): Promise<boolean> {
    if (this.scannedIsbns().length === 0) {
      this.pause();
      return Promise.resolve(true);
    }
    return new Promise((resolve) =>
      this.confirmService.ask({
        titleKey: 'books.scanner.leave.title',
        textKey: 'books.scanner.leave.text',
        params: { count: this.scannedIsbns().length },
        cancelKey: 'books.scanner.leave.back',
        confirmKey: 'books.scanner.leave.ok',
        danger: true,
        onConfirm: () => {
          this.end();
          resolve(true);
        },
        onCancel: () => resolve(false),
      }),
    );
  }

  private startSession(sessionId: string): void {
    this.pairing.set('starting');
    this.bookScannerApiService.startSession(sessionId).subscribe({
      next: (started) => {
        this.session.set({
          id: sessionId,
          pairingCode: started.pairingCode ?? '',
          expiresAt: started.expiresAt ?? '',
        });
        this.sessionExpired.set(false);
        this.pairing.set('ready');
        this.watch(sessionId);
      },
      error: () => this.pairing.set('failed'),
    });
  }

  private watch(sessionId: string): void {
    this.refreshing?.unsubscribe();
    this.refreshing = timer(0, SCAN_REFRESH_MILLIS)
      .pipe(
        switchMap(() =>
          this.bookScannerApiService.session(sessionId).pipe(catchError(() => EMPTY)),
        ),
      )
      .subscribe((view) => this.show(view));
  }

  private show(view: ScanSessionView): void {
    this.sessionExpired.set(view.expired === true);
    this.prolong(view.expiresAt);
    const all = (view.books ?? []).map((book) => ({
      isbn: book.isbn ?? '',
      inLibrary: book.inLibrary === true,
      withCover: book.withCover === true,
    }));
    this.scannedCovers.set(
      (view.covers?.forShelvedBooks ?? []).filter(
        (cover) => !this.forgottenIsbns.has(cover.isbn ?? ''),
      ),
    );
    const known = [
      ...all.map((book) => book.isbn),
      ...(view.covers?.forShelvedBooks ?? []).map((cover) => cover.isbn ?? ''),
    ];
    this.forgottenIsbns = new Set(known.filter((isbn) => this.forgottenIsbns.has(isbn)));
    const scanned = all.filter((book) => !this.forgottenIsbns.has(book.isbn));
    this.scannedIsbns.set(scanned);
    scanned
      .filter((book) => this.lookups()[book.isbn] === undefined)
      .forEach((book) => this.lookUp(book.isbn));
  }

  private lookUp(isbn: string): void {
    this.lookups.update((lookups) => ({ ...lookups, [isbn]: 'searching' }));
    this.bookApiService.lookUpIsbn(isbn).subscribe({
      next: (lookup) => {
        const proposal = lookup.proposal;
        const title = proposal?.titles?.[0];
        const cover = proposal?.covers?.[0]?.key;
        const found: ScannedBookLookup = title
          ? {
              title,
              volume: proposal?.volume,
              authors: (proposal?.authors ?? []).join(', '),
              coverUrl: cover ? this.bookApiService.lookupCoverUrl(isbn, cover) : null,
            }
          : 'notFound';
        this.lookups.update((lookups) => ({ ...lookups, [isbn]: found }));
      },
      error: () => this.lookups.update((lookups) => ({ ...lookups, [isbn]: 'notFound' })),
    });
  }

  private dialogClosed(added: boolean): void {
    const isbn = this.addingIsbn();
    if (isbn === null) {
      return;
    }
    this.addingIsbn.set(null);
    if (!added) {
      this.addingInOrder.set(false);
      return;
    }
    this.forget(isbn);
    if (!this.addingInOrder()) {
      return;
    }
    const next = this.booksToAdd().find((book) => book.isbn !== isbn);
    if (next) {
      this.add(next.isbn);
    } else {
      this.addingInOrder.set(false);
    }
  }

  private hide(isbn: string): void {
    this.forgottenIsbns.add(isbn);
    this.scannedIsbns.update((books) => books.filter((book) => book.isbn !== isbn));
    this.scannedCovers.update((covers) => covers.filter((cover) => cover.isbn !== isbn));
  }

  private phoneCoverUrl(isbn: string): string | null {
    const session = this.session();
    return session ? this.bookScannerApiService.coverUrl(session.id, isbn) : null;
  }

  private bringBack(skipped: ScannedIsbn): void {
    this.forgottenIsbns.delete(skipped.isbn);
    this.scannedIsbns.update((books) =>
      books.some((book) => book.isbn === skipped.isbn) ? books : [...books, skipped],
    );
  }

  private forget(isbn: string): void {
    this.hide(isbn);
    const session = this.session();
    if (session) {
      this.bookScannerApiService.forgetBook(session.id, isbn).subscribe({
        next: () => this.forgotten(isbn),
        error: () => undefined,
      });
    }
  }

  private forgotten(isbn: string): void {
    this.forgottenIsbns.delete(isbn);
    const session = this.session();
    if (session && this.refreshing) {
      this.watch(session.id);
    }
  }

  private prolong(expiresAt: string | undefined): void {
    const session = this.session();
    if (session && expiresAt && session.expiresAt !== expiresAt) {
      this.session.set({ ...session, expiresAt });
    }
  }

  private pause(): void {
    this.refreshing?.unsubscribe();
    this.refreshing = null;
  }

  private end(): void {
    this.refreshing?.unsubscribe();
    this.refreshing = null;
    const session = this.session();
    this.session.set(null);
    this.scannedIsbns.set([]);
    this.scannedCovers.set([]);
    this.lookups.set({});
    this.forgottenIsbns = new Set();
    this.addingInOrder.set(false);
    if (session) {
      this.bookScannerApiService.endSession(session.id).subscribe({ error: () => undefined });
    }
  }
}
