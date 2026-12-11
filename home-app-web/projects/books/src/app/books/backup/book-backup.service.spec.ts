import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { TranslocoTestingModule } from '@jsverse/transloco';
import pl from '../../../../public/i18n/pl.json';
import { ChangedBookResponse } from '../data/book-models';
import { BookBackupService } from './book-backup.service';

describe('BookBackupService', () => {
  let bookBackupService: BookBackupService;
  let confirmService: ConfirmService;
  let http: HttpTestingController;
  const sheet = new Blob(['sheet']);
  const dune: ChangedBookResponse = { id: '1', title: 'Diuna', parts: ['TITLE', 'PAGE_COUNT'] };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [
        TranslocoTestingModule.forRoot({
          langs: { pl },
          translocoConfig: { availableLangs: ['pl'], defaultLang: 'pl' },
          preloadLangs: true,
        }),
      ],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    bookBackupService = TestBed.inject(BookBackupService);
    confirmService = TestBed.inject(ConfirmService);
    http = TestBed.inject(HttpTestingController);
  });

  function askedChanges(): unknown {
    return confirmService.current()?.params?.['changes'];
  }

  it('asks with the books and their parts that the file changes', () => {
    bookBackupService.restore(sheet);
    expect(bookBackupService.work()).toBe('checking');
    http
      .expectOne('/api/books/backup/changes')
      .flush({ newBooks: 2, replacesCovers: false, changedBooks: [dune] });

    expect(askedChanges()).toBe(
      'Nowe książki: 2.\nZmienione książki (1):\n• Diuna (tytuł, liczba stron)',
    );
    expect(bookBackupService.busy()).toBe(false);
    http.expectNone('/api/books/backup');
  });

  it('loads the file only after the answer', () => {
    bookBackupService.restore(sheet);
    http.expectOne('/api/books/backup/changes').flush({ newBooks: 1, changedBooks: [] });

    confirmService.confirm();

    expect(http.expectOne('/api/books/backup').request.body).toBe(sheet);
  });

  it('tells that nothing changes and that covers come back from a full backup', () => {
    bookBackupService.restore(sheet);
    http
      .expectOne('/api/books/backup/changes')
      .flush({ newBooks: 0, replacesCovers: true, changedBooks: [] });

    expect(askedChanges()).toBe(
      'Nowe książki: 0.\nŻadna z obecnych książek się nie zmieni.\nZdjęcia okładek też wrócą z kopii.',
    );
  });

  it('shortens a long list of changed books', () => {
    const changedBooks = Array.from({ length: 10 }, () => dune);
    bookBackupService.restore(sheet);
    http.expectOne('/api/books/backup/changes').flush({ newBooks: 0, changedBooks });

    expect(askedChanges()).toContain('Zmienione książki (10):');
    expect(askedChanges()).toContain('\n• i jeszcze 2');
  });

  it('does not ask about a file that cannot be read', () => {
    bookBackupService.restore(sheet);
    http
      .expectOne('/api/books/backup/changes')
      .flush({}, { status: 422, statusText: 'Unprocessable' });

    expect(confirmService.current()).toBeNull();
    expect(bookBackupService.busy()).toBe(false);
    expect(TestBed.inject(ToastService).current()).not.toBeNull();
  });
});
