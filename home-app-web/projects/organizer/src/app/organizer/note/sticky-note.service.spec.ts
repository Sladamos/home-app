import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { StickyNoteService } from './sticky-note.service';

const API = '/api/organizer';

function note(id: string) {
  return { id, text: id, colour: 'YELLOW', addedOn: '2026-12-19' };
}

describe('StickyNoteService', () => {
  let stickyNoteService: StickyNoteService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    stickyNoteService = TestBed.inject(StickyNoteService);
    backend = TestBed.inject(HttpTestingController);
    stickyNoteService.load();
    answerContents('a', 'b', 'c');
  });

  afterEach(() => backend.verify());

  function answerContents(...ids: readonly string[]): void {
    backend.expectOne(`${API}/sticky-notes`).flush(ids.map(note));
    backend.expectOne(`${API}/sticky-note-trash`).flush([]);
  }

  function shown(): readonly string[] {
    return stickyNoteService.notes().map(({ id }) => id);
  }

  it('reads notes in their order', () => {
    expect(stickyNoteService.loading()).toBe('READY');
    expect(shown()).toEqual(['a', 'b', 'c']);
  });

  it('shows a moved note in its new place before the answer comes', () => {
    stickyNoteService.moveToPlaceOf('a', 'c').subscribe();

    expect(shown()).toEqual(['b', 'c', 'a']);
    const request = backend.expectOne(`${API}/sticky-note-order`);
    expect(request.request.body).toEqual({ noteIds: ['b', 'c', 'a'] });
    request.flush(null);
    answerContents('b', 'c', 'a');

    stickyNoteService.moveToPlaceOf('a', 'b').subscribe();
    expect(shown()).toEqual(['a', 'b', 'c']);
    backend.expectOne(`${API}/sticky-note-order`).flush(null);
    answerContents('a', 'b', 'c');
  });

  it('ignores an older read that comes after a note was moved', () => {
    stickyNoteService.reload();
    const oldNotes = backend.expectOne(`${API}/sticky-notes`);
    const oldTrash = backend.expectOne(`${API}/sticky-note-trash`);
    stickyNoteService.moveToPlaceOf('c', 'a').subscribe();
    oldNotes.flush(['a', 'b', 'c'].map(note));
    oldTrash.flush([]);

    expect(shown()).toEqual(['c', 'a', 'b']);
    backend.expectOne(`${API}/sticky-note-order`).flush(null);
    answerContents('c', 'a', 'b');
  });

  it('puts notes back where they were when the order was not saved', () => {
    const failed = vi.fn();
    stickyNoteService.moveToPlaceOf('a', 'c').subscribe({ error: failed });
    backend.expectOne(`${API}/sticky-note-order`).error(new ProgressEvent('error'));
    answerContents('a', 'b', 'c');

    expect(failed).toHaveBeenCalledOnce();
    expect(shown()).toEqual(['a', 'b', 'c']);
  });
});
