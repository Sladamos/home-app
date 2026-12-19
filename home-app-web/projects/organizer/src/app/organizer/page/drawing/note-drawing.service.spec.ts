import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Stroke } from './drawing-models';
import { NoteDrawingService } from './note-drawing.service';

const API = '/api/organizer/note-drawings';
const STROKES: readonly Stroke[] = [
  { shape: 'PEN', colour: 'INK', width: 3, points: [{ x: 1, y: 2 }] },
];

describe('NoteDrawingService', () => {
  let noteDrawingService: NoteDrawingService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    noteDrawingService = TestBed.inject(NoteDrawingService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('stores only the drawings the note still shows, each once', async () => {
    noteDrawingService.keep(STROKES);
    const id = noteDrawingService.keep(STROKES);
    const document = JSON.stringify({ type: 'drawing', attrs: { id } });

    const storing = noteDrawingService.store(document);
    const request = backend.expectOne(`${API}/${id}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ strokes: STROKES });
    request.flush(null);
    await storing;

    await noteDrawingService.store(document);
  });

  it('tries again to store a drawing that was not stored', async () => {
    const id = noteDrawingService.keep(STROKES);
    const failing = noteDrawingService.store(id);
    backend.expectOne(`${API}/${id}`).error(new ProgressEvent('offline'));
    await expect(failing).rejects.toBeDefined();

    const storing = noteDrawingService.store(id);
    backend.expectOne(`${API}/${id}`).flush(null);
    await storing;
  });

  it('reads a drawing once and knows the ones just drawn', async () => {
    const reading = noteDrawingService.strokesOf('old');
    backend.expectOne(`${API}/old`).flush({ strokes: STROKES });
    expect(await reading).toEqual(STROKES);
    expect(await noteDrawingService.strokesOf('old')).toEqual(STROKES);

    const id = noteDrawingService.keep(STROKES);
    expect(await noteDrawingService.strokesOf(id)).toEqual(STROKES);
    await noteDrawingService.store('old');
  });

  it('reads a drawing once also when it is wanted twice at the same time', async () => {
    const readings = [noteDrawingService.strokesOf('old'), noteDrawingService.strokesOf('old')];
    backend.expectOne(`${API}/old`).flush({ strokes: STROKES });

    expect(await Promise.all(readings)).toEqual([STROKES, STROKES]);
  });

  it('reads again after a failure', async () => {
    const failing = noteDrawingService.strokesOf('old');
    backend.expectOne(`${API}/old`).error(new ProgressEvent('offline'));
    await expect(failing).rejects.toBeDefined();

    const reading = noteDrawingService.strokesOf('old');
    backend.expectOne(`${API}/old`).flush({ strokes: STROKES });
    expect(await reading).toEqual(STROKES);
  });
});
