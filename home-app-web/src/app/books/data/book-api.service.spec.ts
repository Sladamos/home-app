import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { BookApiService, BookBackupFile } from './book-api.service';

describe('BookApiService', () => {
  let bookApiService: BookApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    bookApiService = TestBed.inject(BookApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('moves to the trash with PUT and restores with DELETE', () => {
    bookApiService.moveToTrash('b1').subscribe();
    bookApiService.restoreFromTrash('b1').subscribe();

    const methods = http.match('/api/books/b1/trash').map((request) => request.request.method);
    expect(methods).toEqual(['PUT', 'DELETE']);
  });

  it('duplicates under the id chosen by the client', () => {
    bookApiService.duplicateBook('copy-id', 'source-id').subscribe();

    expect(http.expectOne('/api/books/copy-id/duplicate-of/source-id').request.method).toBe('PUT');
  });

  it('sends a cover as an image body', () => {
    const image = new Blob(['jpeg'], { type: 'image/png' });

    bookApiService.changeCover('b1', image).subscribe();

    const request = http.expectOne('/api/books/b1/cover');
    expect(request.request.method).toBe('PUT');
    expect(request.request.headers.get('Content-Type')).toBe('image/png');
    expect(request.request.body).toBe(image);
  });

  it('asks for a backup in the chosen format and names it after the server file name', () => {
    let backup: BookBackupFile | undefined;

    bookApiService
      .downloadBackup({ format: 'XLSX', language: 'PL' })
      .subscribe((file) => (backup = file));
    http.expectOne('/api/books/backup?format=XLSX&language=PL').flush(new Blob(['sheet']), {
      headers: { 'Content-Disposition': 'attachment; filename="books-20261201.xlsx"' },
    });

    expect(backup?.name).toBe('books-20261201.xlsx');
  });

  it('searches ISBN candidates only by the parts of the book that are known', () => {
    bookApiService
      .isbnCandidates({ title: 'Diuna', author: 'Frank Herbert', publisher: '' })
      .subscribe();

    http
      .expectOne('/api/books/isbn-lookups?title=Diuna&author=Frank%20Herbert')
      .flush({ sources: [], candidates: [] });
  });

  it('tells how many books were restored from a backup', () => {
    let restored = -1;

    bookApiService
      .restoreBackup(new Blob(['csv']))
      .subscribe((response) => (restored = response.restoredBooks ?? 0));
    const request = http.expectOne('/api/books/backup');
    expect(request.request.headers.get('Content-Type')).toBe('application/octet-stream');
    request.flush({ restoredBooks: 7 });

    expect(restored).toBe(7);
  });

  it('builds cover addresses', () => {
    expect(bookApiService.coverThumbnailUrl('c1')).toBe('/api/books/covers/c1/thumbnail');
    expect(bookApiService.fullCoverUrl('c1')).toBe('/api/books/covers/c1/full');
  });
});
