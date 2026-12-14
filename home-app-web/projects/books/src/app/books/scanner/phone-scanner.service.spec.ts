import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ScanSessionView, ScannerStatus } from '../data/book-models';
import { BookDialogService } from '../dialog/book-dialog.service';
import { PhoneScannerService, SCAN_REFRESH_MILLIS } from './phone-scanner.service';
import { ToastService } from '@home-app/shell';

const SESSION_ID = '3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60';
const SESSION = `/api/books/scanner/sessions/${SESSION_ID}`;
const STATUS = '/api/books/scanner';
const DUNE = '9780441172719';
const SOLARIS = '9788308049402';

describe('PhoneScannerService', () => {
  let phoneScannerService: PhoneScannerService;
  let http: HttpTestingController;
  let bookDialogService: BookDialogService;

  function sessionWith(...isbns: string[]): ScanSessionView {
    return {
      expiresAt: '2026-12-05T13:00:00Z',
      expired: false,
      books: isbns.map((isbn) => ({ isbn, inLibrary: isbn === SOLARIS })),
    };
  }

  function waitingStatus(books: number): ScannerStatus {
    return { available: true, waiting: { sessionId: SESSION_ID, books } };
  }

  function refresh(view: ScanSessionView): void {
    vi.advanceTimersByTime(SCAN_REFRESH_MILLIS);
    http.expectOne(SESSION).flush(view);
  }

  function answerLookups(): void {
    http
      .match((request) => request.url.startsWith('/api/books/isbn-lookups/'))
      .forEach((request) => {
        const isbn = request.request.url.split('/').pop();
        request.flush({
          proposal: isbn === DUNE ? { titles: ['Diuna'], authors: ['Frank Herbert'] } : {},
        });
      });
  }

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    phoneScannerService = TestBed.inject(PhoneScannerService);
    http = TestBed.inject(HttpTestingController);
    bookDialogService = TestBed.inject(BookDialogService);
    phoneScannerService.enter();
    http.expectOne(STATUS).flush(waitingStatus(0));
    vi.advanceTimersByTime(0);
    http.expectOne(SESSION).flush(sessionWith());
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('shows the books that come from the phone with their titles', () => {
    refresh(sessionWith(DUNE, SOLARIS));
    answerLookups();

    expect(phoneScannerService.books()).toEqual([
      {
        isbn: DUNE,
        inLibrary: false,
        withCover: false,
        phoneCoverUrl: null,
        lookup: { title: 'Diuna', authors: 'Frank Herbert', coverUrl: null },
        found: { title: 'Diuna', volume: undefined, authors: 'Frank Herbert', coverUrl: null },
      },
      {
        isbn: SOLARIS,
        inLibrary: true,
        withCover: false,
        phoneCoverUrl: null,
        lookup: 'notFound',
        found: null,
      },
    ]);
    expect(phoneScannerService.booksToAdd().map((book) => book.isbn)).toEqual([DUNE]);
  });

  it('opens the new book with the scanned ISBN, looks it up and forgets it once added', () => {
    refresh(sessionWith(DUNE));
    answerLookups();

    phoneScannerService.add(DUNE);
    const opened = bookDialogService.current();
    expect(opened?.kind === 'new' && opened.prefill?.isbn).toBe(DUNE);
    expect(opened?.kind === 'new' && opened.lookUpAtStart).toBe(true);

    bookDialogService.closeAfterAdding();

    expect(http.expectOne(`${SESSION}/books/${DUNE}`).request.method).toBe('DELETE');
    expect(phoneScannerService.books()).toEqual([]);
    refresh(sessionWith(DUNE));
    expect(phoneScannerService.books()).toEqual([]);
  });

  it('opens the new book with the cover photo taken by the phone', () => {
    const photo = new Blob(['jpeg'], { type: 'image/jpeg' });
    refresh({ ...sessionWith(), books: [{ isbn: DUNE, inLibrary: false, withCover: true }] });
    answerLookups();
    expect(phoneScannerService.books()[0].phoneCoverUrl).toBe(`${SESSION}/covers/${DUNE}`);

    phoneScannerService.add(DUNE);
    http.expectOne(`${SESSION}/covers/${DUNE}`).flush(photo);

    const opened = bookDialogService.current();
    const prefill = opened?.kind === 'new' ? opened.prefill : null;
    expect(prefill?.isbn).toBe(DUNE);
    expect(prefill?.photo.kind === 'chosen' && prefill.photo.file).toEqual(photo);
  });

  it('replaces the cover of a book in the library with the photo from the phone', () => {
    const toastService = TestBed.inject(ToastService);
    const photo = new Blob(['jpeg'], { type: 'image/jpeg' });
    refresh({
      ...sessionWith(),
      covers: {
        forShelvedBooks: [
          {
            isbn: SOLARIS,
            books: [
              {
                id: 'book-1',
                title: 'Solaris',
                cover: { author: 'Stanisław Lem', color: '#1f9894', volumeNumber: 2 },
              },
            ],
          },
        ],
        forBook: false,
      },
    });
    expect(phoneScannerService.newCovers()).toEqual([
      {
        isbn: SOLARIS,
        photoUrl: `${SESSION}/covers/${SOLARIS}`,
        books: [
          {
            id: 'book-1',
            title: 'Solaris',
            volume: 2,
            author: 'Stanisław Lem',
            color: '#1f9894',
            coverUrl: null,
          },
        ],
      },
    ]);

    phoneScannerService.replaceCover(SOLARIS, 'book-1');
    http.expectOne(`${SESSION}/covers/${SOLARIS}`).flush(photo);
    const change = http.expectOne('/api/books/book-1/cover');
    expect(change.request.method).toBe('PUT');
    change.flush(null);

    expect(http.expectOne(`${SESSION}/books/${SOLARIS}`).request.method).toBe('DELETE');
    expect(phoneScannerService.newCovers()).toEqual([]);
    expect(toastService.current()?.messageKey).toBe('books.scanner.covers.replaced');
  });

  it('rejects a cover from the phone', () => {
    refresh({
      ...sessionWith(),
      covers: { forShelvedBooks: [{ isbn: SOLARIS, books: [] }], forBook: false },
    });

    phoneScannerService.rejectCover(SOLARIS);

    expect(http.expectOne(`${SESSION}/books/${SOLARIS}`).request.method).toBe('DELETE');
    expect(phoneScannerService.newCovers()).toEqual([]);
  });

  it('keeps the book on the list when its dialog is closed without adding', () => {
    refresh(sessionWith(DUNE));
    answerLookups();

    phoneScannerService.add(DUNE);
    bookDialogService.close();

    http.expectNone(`${SESSION}/books/${DUNE}`);
    expect(phoneScannerService.books().map((book) => book.isbn)).toEqual([DUNE]);
  });

  it('skips a book and brings it back on undo', () => {
    const toastService = TestBed.inject(ToastService);
    refresh(sessionWith(DUNE, SOLARIS));
    answerLookups();

    phoneScannerService.skip(DUNE);

    http.expectNone(`${SESSION}/books/${DUNE}`);
    expect(phoneScannerService.books().map((book) => book.isbn)).toEqual([SOLARIS]);
    expect(toastService.current()?.messageKey).toBe('books.scanner.skipped');
    refresh(sessionWith(DUNE, SOLARIS));
    expect(phoneScannerService.books().map((book) => book.isbn)).toEqual([SOLARIS]);

    toastService.undo();

    expect(phoneScannerService.books().map((book) => book.isbn)).toContain(DUNE);
    refresh(sessionWith(DUNE, SOLARIS));
    expect(phoneScannerService.books().map((book) => book.isbn)).toEqual([DUNE, SOLARIS]);
    vi.advanceTimersByTime(10_000);
    http.expectNone(`${SESSION}/books/${DUNE}`);
  });

  it('forgets a skipped book once the undo is gone so the phone can scan it again', () => {
    refresh(sessionWith(DUNE));
    answerLookups();

    phoneScannerService.skip(DUNE);
    vi.advanceTimersByTime(5000);
    http.match(SESSION);
    const forgetting = http.expectOne(`${SESSION}/books/${DUNE}`);
    expect(forgetting.request.method).toBe('DELETE');
    forgetting.flush(null);
    vi.advanceTimersByTime(0);
    http.expectOne(SESSION).flush(sessionWith(DUNE));

    expect(phoneScannerService.books().map((book) => book.isbn)).toEqual([DUNE]);
  });

  it('keeps a skipped book hidden while it is being forgotten', () => {
    refresh(sessionWith(DUNE));
    answerLookups();

    phoneScannerService.skip(DUNE);
    vi.advanceTimersByTime(5000);
    http
      .match(SESSION)
      .filter((request) => !request.cancelled)
      .forEach((request) => request.flush(sessionWith(DUNE)));

    expect(phoneScannerService.books()).toEqual([]);
  });

  it('adds the books one by one and stops after the last one', () => {
    const other = '9788375780635';
    refresh(sessionWith(DUNE, other));
    answerLookups();

    phoneScannerService.addInOrder();
    bookDialogService.closeAfterAdding();
    http.expectOne(`${SESSION}/books/${DUNE}`).flush(null);

    const next = bookDialogService.current();
    expect(next?.kind === 'new' && next.prefill?.isbn).toBe(other);
    bookDialogService.closeAfterAdding();
    http.expectOne(`${SESSION}/books/${other}`).flush(null);

    expect(bookDialogService.current()).toBeNull();
    expect(phoneScannerService.inOrder()).toBe(false);
  });

  it('keeps waiting books after leaving and shows them again', () => {
    refresh(sessionWith(DUNE));
    answerLookups();

    phoneScannerService.leave();
    vi.advanceTimersByTime(SCAN_REFRESH_MILLIS * 3);
    http.expectNone(SESSION);
    expect(phoneScannerService.waiting()).toBe(1);

    phoneScannerService.enter();
    http.expectOne(STATUS).flush(waitingStatus(2));
    vi.advanceTimersByTime(0);
    http.expectOne(SESSION).flush(sessionWith(DUNE, SOLARIS));
    expect(phoneScannerService.books().map((book) => book.isbn)).toEqual([DUNE, SOLARIS]);
  });

  it('does not start asking about books after the page was left', () => {
    phoneScannerService.leave();
    phoneScannerService.enter();
    phoneScannerService.leave();

    expect(http.expectOne(STATUS).cancelled).toBe(true);
    vi.advanceTimersByTime(SCAN_REFRESH_MILLIS);
    http.expectNone(SESSION);
  });

  it('counts waiting books and covers, also after one is skipped and brought back', () => {
    refresh({
      ...sessionWith(DUNE),
      covers: { forShelvedBooks: [{ isbn: SOLARIS, books: [] }], forBook: false },
    });
    answerLookups();
    expect(phoneScannerService.waiting()).toBe(2);

    phoneScannerService.skip(DUNE);
    expect(phoneScannerService.waiting()).toBe(1);

    TestBed.inject(ToastService).undo();
    expect(phoneScannerService.waiting()).toBe(2);
  });

  it('checks how many books wait while the page is closed', () => {
    phoneScannerService.checkWaiting();
    http.expectNone(STATUS);

    phoneScannerService.leave();
    phoneScannerService.checkWaiting();
    http.expectOne(STATUS).flush(waitingStatus(4));

    expect(phoneScannerService.waiting()).toBe(4);
  });

  it('offers nothing while the library is on this computer', () => {
    phoneScannerService.leave();
    phoneScannerService.enter();
    http.expectOne(STATUS).flush({ available: false });
    vi.advanceTimersByTime(0);

    http.expectNone(SESSION);
    expect(phoneScannerService.available()).toBe(false);
    expect(phoneScannerService.waiting()).toBe(0);
  });

  it('tells when the books could not be loaded and recovers on the next visit', () => {
    phoneScannerService.leave();
    phoneScannerService.enter();
    http.expectOne(STATUS).flush(null, { status: 500, statusText: 'Internal Server Error' });
    expect(phoneScannerService.failed()).toBe(true);

    phoneScannerService.leave();
    phoneScannerService.enter();
    http.expectOne(STATUS).flush(waitingStatus(0));
    expect(phoneScannerService.failed()).toBe(false);
  });
});
