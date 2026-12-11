import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ScanSessionView } from '../data/book-models';
import { BookDialogService } from '../dialog/book-dialog.service';
import { PhoneScannerService, SCAN_REFRESH_MILLIS } from './phone-scanner.service';
import { ConfirmService, ToastService } from '@home-app/shell';

const SESSION_ID = '3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60';
const PHONE_APP = 'https://example.org/phone-app';
const SESSION = `/api/books/scanner/sessions/${SESSION_ID}`;
const DUNE = '9780441172719';
const SOLARIS = '9788308049402';

describe('PhoneScannerService', () => {
  let phoneScannerService: PhoneScannerService;
  let http: HttpTestingController;
  let bookDialogService: BookDialogService;
  let confirmService: ConfirmService;

  function sessionWith(...isbns: string[]): ScanSessionView {
    return {
      expiresAt: '2026-12-05T13:00:00Z',
      expired: false,
      books: isbns.map((isbn) => ({ isbn, inLibrary: isbn === SOLARIS })),
    };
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
    vi.spyOn(crypto, 'randomUUID').mockReturnValue(SESSION_ID);
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    phoneScannerService = TestBed.inject(PhoneScannerService);
    http = TestBed.inject(HttpTestingController);
    bookDialogService = TestBed.inject(BookDialogService);
    confirmService = TestBed.inject(ConfirmService);
    phoneScannerService.enter();
    http.expectOne('/api/books/scanner').flush({ available: true, phoneAppUrl: PHONE_APP });
    const start = http.expectOne(SESSION);
    expect(start.request.method).toBe('PUT');
    start.flush({ pairingCode: 'data:image/png;base64,AA', expiresAt: '2026-12-05T13:00:00Z' });
    vi.advanceTimersByTime(0);
    http.expectOne(SESSION).flush(sessionWith());
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('shows the pairing code and the books that come from the phone with their titles', () => {
    refresh(sessionWith(DUNE, SOLARIS));
    answerLookups();

    expect(phoneScannerService.pairingCode()).toBe('data:image/png;base64,AA');
    expect(phoneScannerService.phoneAppUrl()).toBe(PHONE_APP);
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

  it('asks before leaving books that were not added and ends the session', async () => {
    refresh(sessionWith(DUNE));
    answerLookups();

    const leaving = phoneScannerService.leave();
    expect(confirmService.current()?.params).toEqual({ count: 1 });
    confirmService.confirm();

    await expect(leaving).resolves.toBe(true);
    expect(http.expectOne(SESSION).request.method).toBe('DELETE');
    expect(phoneScannerService.pairingCode()).toBeNull();
  });

  it('keeps the phone session open when leaving with nothing to add', async () => {
    refresh(sessionWith());

    await expect(phoneScannerService.leave()).resolves.toBe(true);

    http.expectNone({ method: 'DELETE' });
    expect(phoneScannerService.pairingCode()).not.toBeNull();

    phoneScannerService.enter();
    http.expectOne('/api/books/scanner').flush({ available: true });
    vi.advanceTimersByTime(0);
    expect(http.expectOne(SESSION).request.method).toBe('GET');
  });

  it('shows the later expiry after the phone keeps scanning', () => {
    refresh({ ...sessionWith(DUNE), expiresAt: '2030-01-01T12:00:00Z' });

    expect(phoneScannerService.expiresAt()).toBe('2030-01-01T12:00:00Z');
  });

  it('renews an expired code under the same session', () => {
    refresh({ ...sessionWith(DUNE), expired: true });
    answerLookups();
    expect(phoneScannerService.expired()).toBe(true);

    phoneScannerService.renew();
    const renewal = http.expectOne(SESSION);
    expect(renewal.request.method).toBe('PUT');
    renewal.flush({ pairingCode: 'data:image/png;base64,BB', expiresAt: '2026-12-05T14:00:00Z' });
    vi.advanceTimersByTime(0);
    http.expectOne(SESSION).flush(sessionWith(DUNE));

    expect(phoneScannerService.expired()).toBe(false);
    expect(phoneScannerService.pairingCode()).toBe('data:image/png;base64,BB');
  });
});
