import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  TestRequest,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { NoteDrawingService } from './drawing/note-drawing.service';
import { NotePageContent } from './note-page-models';
import { NotePageWritingService } from './note-page-writing.service';

const CONTENT = '/api/organizer/note-pages/kafka/content';
const START: NotePageContent = { title: 'Kafka', document: 'start', revision: 3 };
const UNPROCESSABLE = { status: 422, statusText: 'Unprocessable Content' };
const UNAVAILABLE = { status: 503, statusText: 'Service Unavailable' };

describe('NotePageWritingService', () => {
  let notePageWritingService: NotePageWritingService;
  let confirmService: ConfirmService;
  let backend: HttpTestingController;

  beforeEach(async () => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    notePageWritingService = TestBed.inject(NotePageWritingService);
    confirmService = TestBed.inject(ConfirmService);
    backend = TestBed.inject(HttpTestingController);
    const opening = notePageWritingService.open('kafka');
    backend.expectOne(CONTENT).flush(START);
    await opening;
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  function written(): TestRequest {
    return backend.expectOne({ method: 'PUT', url: CONTENT });
  }

  async function answer(request: TestRequest, revision: number): Promise<void> {
    request.flush({ revision });
    await vi.advanceTimersByTimeAsync(0);
  }

  it('saves once after a pause in writing', async () => {
    notePageWritingService.change({ document: 'a' });
    await vi.advanceTimersByTimeAsync(500);
    notePageWritingService.change({ document: 'ab' });
    await vi.advanceTimersByTimeAsync(500);
    backend.expectNone({ method: 'PUT' });
    expect(notePageWritingService.state()).toBe('saving');
    await vi.advanceTimersByTimeAsync(500);

    const request = written();
    expect(request.request.body).toEqual({ title: 'Kafka', document: 'ab', revision: 3 });
    await answer(request, 4);

    expect(notePageWritingService.state()).toBe('saved');
    expect(notePageWritingService.changed()).toBe(false);
    expect(notePageWritingService.start()?.document).toBe('start');
  });

  it('saves what was written during saving with the new revision', async () => {
    notePageWritingService.change({ document: 'a' });
    await vi.advanceTimersByTimeAsync(1000);
    const first = written();
    notePageWritingService.change({ document: 'ab' });
    await vi.advanceTimersByTimeAsync(1000);
    await answer(first, 4);
    expect(notePageWritingService.changed()).toBe(true);
    await vi.advanceTimersByTimeAsync(1000);

    const second = written();
    expect(second.request.body).toMatchObject({ document: 'ab', revision: 4 });
    await answer(second, 5);
    expect(notePageWritingService.changed()).toBe(false);
  });

  it('keeps trying when the application does not answer', async () => {
    notePageWritingService.change({ title: 'Kafka i Rabbit' });
    await vi.advanceTimersByTimeAsync(1000);
    written().error(new ProgressEvent('error'));
    await vi.advanceTimersByTimeAsync(0);
    expect(notePageWritingService.state()).toBe('retrying');

    await vi.advanceTimersByTimeAsync(5000);
    written().flush(null, UNAVAILABLE);
    await vi.advanceTimersByTimeAsync(5000);
    await answer(written(), 4);
    expect(notePageWritingService.state()).toBe('saved');
  });

  it('does not repeat what was refused until the text changes', async () => {
    notePageWritingService.change({ document: 'za długo' });
    await vi.advanceTimersByTimeAsync(1000);
    const messageKey = 'organizer.validation.pageSize';
    written().flush({ messageKey }, { status: 400, statusText: 'Bad Request' });
    await vi.advanceTimersByTimeAsync(20_000);

    expect(notePageWritingService.state()).toBe('refused');
    expect(TestBed.inject(ToastService).current()).toBeNull();
    notePageWritingService.change({ document: 'krócej' });
    await vi.advanceTimersByTimeAsync(1000);
    await answer(written(), 4);
    expect(notePageWritingService.state()).toBe('saved');
  });

  it('saves before leaving without any question', async () => {
    expect(await notePageWritingService.mayLeave()).toBe(true);

    notePageWritingService.change({ document: 'a' });
    const leaving = notePageWritingService.mayLeave();
    await vi.advanceTimersByTimeAsync(0);
    written().flush({ revision: 4 });

    expect(await leaving).toBe(true);
    expect(confirmService.current()).toBeNull();
  });

  it('asks before leaving when saving fails', async () => {
    notePageWritingService.change({ document: 'a' });
    const staying = notePageWritingService.mayLeave();
    await vi.advanceTimersByTimeAsync(0);
    written().error(new ProgressEvent('error'));
    await vi.advanceTimersByTimeAsync(0);
    expect(confirmService.current()?.titleKey).toBe('organizer.page.leaving.title');
    confirmService.cancel();
    expect(await staying).toBe(false);
    expect(notePageWritingService.written()?.document).toBe('a');

    const leaving = notePageWritingService.mayLeave();
    await vi.advanceTimersByTimeAsync(0);
    confirmService.confirm();
    expect(await leaving).toBe(true);
    expect(notePageWritingService.changed()).toBe(false);
    await vi.advanceTimersByTimeAsync(20_000);
  });

  it('asks which version stays when the page changed elsewhere', async () => {
    const messageKey = 'organizer.page.changedElsewhere';
    notePageWritingService.change({ document: 'moje' });
    await vi.advanceTimersByTimeAsync(1000);
    written().flush({ messageKey }, UNPROCESSABLE);
    await vi.advanceTimersByTimeAsync(0);
    expect(confirmService.current()?.titleKey).toBe('organizer.page.conflict.title');

    confirmService.cancel();
    backend.expectOne({ method: 'GET', url: CONTENT }).flush({ ...START, revision: 8 });
    await vi.advanceTimersByTimeAsync(0);
    const mine = written();
    expect(mine.request.body).toMatchObject({ document: 'moje', revision: 8 });
    mine.flush({ messageKey }, UNPROCESSABLE);
    await vi.advanceTimersByTimeAsync(0);

    confirmService.confirm();
    backend
      .expectOne({ method: 'GET', url: CONTENT })
      .flush({ title: 'Kafka', document: 'tamto', revision: 9 });
    await vi.advanceTimersByTimeAsync(0);
    expect(notePageWritingService.start()?.document).toBe('tamto');
    expect(notePageWritingService.changed()).toBe(false);
  });

  it('shows what was written on another computer only when nothing is written here', async () => {
    notePageWritingService.change({ document: 'a' });
    await notePageWritingService.refresh();
    backend.expectNone({ method: 'GET' });
    await vi.advanceTimersByTimeAsync(1000);
    await answer(written(), 4);

    const refreshing = notePageWritingService.refresh();
    const later = { title: 'Kafka', document: 'później', revision: 5 };
    backend.expectOne({ method: 'GET', url: CONTENT }).flush(later);
    await refreshing;
    expect(notePageWritingService.start()?.document).toBe('później');

    const late = notePageWritingService.refresh();
    const answerComing = backend.expectOne({ method: 'GET', url: CONTENT });
    notePageWritingService.change({ document: 'piszę' });
    answerComing.flush({ title: 'Kafka', document: 'inne', revision: 6 });
    await late;
    expect(notePageWritingService.written()?.document).toBe('piszę');
    notePageWritingService.close();
  });

  it('shows the page opened last and tells when one cannot be opened', async () => {
    const first = notePageWritingService.open('kafka');
    const late = backend.expectOne(CONTENT);
    const second = notePageWritingService.open('rabbit');
    backend.expectOne('/api/organizer/note-pages/rabbit/content').flush(START);
    late.flush(START);
    await Promise.all([first, second]);
    expect(notePageWritingService.written()?.id).toBe('rabbit');

    const failing = notePageWritingService.open('kafka');
    backend.expectOne(CONTENT).error(new ProgressEvent('error'));
    await failing;
    expect(notePageWritingService.opening()).toBe('FAILED');
  });

  it('stores a new drawing before the note that shows it', async () => {
    const id = TestBed.inject(NoteDrawingService).keep([
      { shape: 'PEN', colour: 'INK', width: 3, points: [{ x: 1, y: 2 }] },
    ]);
    notePageWritingService.change({ document: `drawing ${id}` });
    await vi.advanceTimersByTimeAsync(1000);

    const drawing = backend.expectOne(`/api/organizer/note-drawings/${id}`);
    backend.expectNone({ method: 'PUT', url: CONTENT });
    drawing.flush(null);
    await vi.advanceTimersByTimeAsync(0);
    await answer(written(), 4);

    expect(notePageWritingService.state()).toBe('saved');
  });

  it('keeps the note unsaved and tries again when its drawing was not stored', async () => {
    const id = TestBed.inject(NoteDrawingService).keep([
      { shape: 'PEN', colour: 'INK', width: 3, points: [{ x: 1, y: 2 }] },
    ]);
    const drawing = () => backend.expectOne(`/api/organizer/note-drawings/${id}`);
    notePageWritingService.change({ document: `drawing ${id}` });
    await vi.advanceTimersByTimeAsync(1000);
    drawing().flush(null, UNAVAILABLE);
    await vi.advanceTimersByTimeAsync(0);
    expect(notePageWritingService.state()).toBe('retrying');
    expect(notePageWritingService.changed()).toBe(true);

    await vi.advanceTimersByTimeAsync(5000);
    drawing().flush(null);
    await vi.advanceTimersByTimeAsync(0);
    await answer(written(), 4);
    expect(notePageWritingService.state()).toBe('saved');
  });

  it('does not write a note that was left while its drawing was being stored', async () => {
    const id = TestBed.inject(NoteDrawingService).keep([
      { shape: 'PEN', colour: 'INK', width: 3, points: [{ x: 1, y: 2 }] },
    ]);
    notePageWritingService.change({ document: `drawing ${id}` });
    await vi.advanceTimersByTimeAsync(1000);
    const drawing = backend.expectOne(`/api/organizer/note-drawings/${id}`);

    notePageWritingService.close();
    drawing.flush(null);
    await vi.advanceTimersByTimeAsync(0);

    backend.expectNone({ method: 'PUT', url: CONTENT });
  });
});
