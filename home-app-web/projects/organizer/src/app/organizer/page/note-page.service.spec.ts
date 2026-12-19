import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { NotePageService } from './note-page.service';

const API = '/api/organizer';
const PAGE = { id: 'flat', title: 'Mieszkanie', pinned: false };
const UNAVAILABLE = { status: 503, statusText: 'Service Unavailable' };

describe('NotePageService', () => {
  let notePageService: NotePageService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    notePageService = TestBed.inject(NotePageService);
    backend = TestBed.inject(HttpTestingController);
    notePageService.load();
  });

  afterEach(() => backend.verify());

  function answerRead(pages: readonly object[]): void {
    backend.expectOne(`${API}/note-pages`).flush(pages);
    backend.expectOne(`${API}/note-page-trash`).flush([]);
  }

  it('keeps what it has when reading again fails', () => {
    answerRead([PAGE]);
    expect(notePageService.loading()).toBe('READY');

    notePageService.reload();
    backend.expectOne(`${API}/note-page-trash`);
    backend.expectOne(`${API}/note-pages`).flush(null, UNAVAILABLE);

    expect(notePageService.loading()).toBe('READY');
    expect(notePageService.pages()).toHaveLength(1);
  });

  it('tells that the first reading failed', () => {
    backend.expectOne(`${API}/note-page-trash`);
    backend.expectOne(`${API}/note-pages`).flush(null, UNAVAILABLE);

    expect(notePageService.loading()).toBe('FAILED');
  });

  it('pins and unpins', () => {
    answerRead([PAGE]);

    notePageService.pin({ ...PAGE, parentId: '' }).subscribe();
    backend.expectOne({ method: 'PUT', url: `${API}/note-pages/flat/pin` }).flush(null);
    answerRead([{ ...PAGE, pinned: true }]);
    expect(notePageService.pages().at(0)?.pinned).toBe(true);

    notePageService.pin({ ...PAGE, parentId: '', pinned: true }).subscribe();
    backend.expectOne({ method: 'DELETE', url: `${API}/note-pages/flat/pin` }).flush(null);
    answerRead([PAGE]);
    expect(notePageService.pages().at(0)?.pinned).toBe(false);
  });
});
