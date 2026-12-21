import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { EMPTY_LAYOUT, PlanLayout } from './plan-models';
import { PlanEditorService } from './plan-editor.service';
import { room } from './plan-testing';

const PLAN = '/api/flat/flats/kwiatowa/plan';
const ONE_ROOM: PlanLayout = { ...EMPTY_LAYOUT, rooms: [room('salon', [0, 0, 400, 300])] };
const TWO_ROOMS: PlanLayout = {
  ...EMPTY_LAYOUT,
  rooms: [...ONE_ROOM.rooms, room('kuchnia', [400, 0, 200, 300])],
};

describe('PlanEditorService', () => {
  const show = vi.fn();
  const ask = vi.fn();
  let editor: PlanEditorService;
  let backend: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    show.mockClear();
    ask.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ToastService, useValue: { show } },
        { provide: ConfirmService, useValue: { ask } },
      ],
    });
    editor = TestBed.inject(PlanEditorService);
    backend = TestBed.inject(HttpTestingController);
    editor.open('kwiatowa');
    backend.expectOne(PLAN).flush({ revision: 3, layout: ONE_ROOM });
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  it('keeps a change by itself after a moment', () => {
    editor.change(TWO_ROOMS);
    backend.expectNone({ method: 'PUT', url: PLAN });
    expect(editor.state()).toBe('CHANGED');

    vi.advanceTimersByTime(1000);

    const request = backend.expectOne({ method: 'PUT', url: PLAN });
    expect(request.request.body).toEqual({ revision: 3, layout: TWO_ROOMS });
    request.flush({ revision: 4, layout: TWO_ROOMS });
    expect(editor.state()).toBe('SAVED');
  });

  it('keeps also what was changed while saving, with the next revision', () => {
    editor.change(TWO_ROOMS);
    vi.advanceTimersByTime(1000);
    const first = backend.expectOne({ method: 'PUT', url: PLAN });
    editor.change(ONE_ROOM);
    first.flush({ revision: 4, layout: TWO_ROOMS });
    expect(editor.layout()).toEqual(ONE_ROOM);

    vi.advanceTimersByTime(1000);

    const second = backend.expectOne({ method: 'PUT', url: PLAN });
    expect(second.request.body).toEqual({ revision: 4, layout: ONE_ROOM });
    second.flush({ revision: 5, layout: ONE_ROOM });
  });

  it('goes back and forward', () => {
    editor.change(TWO_ROOMS);
    editor.undo();
    expect(editor.layout()).toEqual(ONE_ROOM);
    expect(editor.canUndo()).toBe(false);

    editor.redo();
    expect(editor.layout()).toEqual(TWO_ROOMS);

    editor.undo();
    editor.change({ ...ONE_ROOM, rooms: [] });
    expect(editor.canRedo()).toBe(false);
    vi.advanceTimersByTime(1000);
    backend.expectOne({ method: 'PUT', url: PLAN }).flush({ revision: 4, layout: EMPTY_LAYOUT });
  });

  it('takes a whole drag back in one step', () => {
    editor.preview({ ...ONE_ROOM, rooms: [room('salon', [10, 0, 400, 300])] });
    editor.preview({ ...ONE_ROOM, rooms: [room('salon', [20, 0, 400, 300])] });
    vi.advanceTimersByTime(5000);
    backend.expectNone({ method: 'PUT', url: PLAN });
    editor.commitPreview();

    editor.undo();

    expect(editor.layout()).toEqual(ONE_ROOM);
    expect(editor.state()).toBe('SAVED');
    vi.advanceTimersByTime(1000);
  });

  it('remembers nothing when a drag ends where it began', () => {
    editor.preview(TWO_ROOMS);
    editor.preview(ONE_ROOM);
    editor.commitPreview();

    expect(editor.canUndo()).toBe(false);
    expect(editor.state()).toBe('SAVED');
  });

  it('shows the newer plan when somebody else changed it', () => {
    editor.change(TWO_ROOMS);
    vi.advanceTimersByTime(1000);
    backend
      .expectOne({ method: 'PUT', url: PLAN })
      .flush(
        { messageKey: 'flat.plan.changedElsewhere' },
        { status: 422, statusText: 'Unprocessable' },
      );

    expect(show).toHaveBeenCalledWith({ messageKey: 'flat.plan.changedElsewhere' });
    const other = { ...ONE_ROOM, rooms: [room('gabinet', [0, 0, 100, 100])] };
    backend.expectOne({ method: 'GET', url: PLAN }).flush({ revision: 9, layout: other });
    expect(editor.layout()).toEqual(other);
    expect(editor.state()).toBe('SAVED');
    expect(editor.canUndo()).toBe(false);
  });

  it('keeps an unsaved plan on the screen and saves it on request', () => {
    editor.change(TWO_ROOMS);
    vi.advanceTimersByTime(1000);
    backend
      .expectOne({ method: 'PUT', url: PLAN })
      .flush(null, { status: 503, statusText: 'Unavailable' });
    expect(editor.state()).toBe('FAILED');
    expect(editor.layout()).toEqual(TWO_ROOMS);

    editor.saveNow();

    backend.expectOne({ method: 'PUT', url: PLAN }).flush({ revision: 4, layout: TWO_ROOMS });
    expect(editor.state()).toBe('SAVED');
  });

  it('saves before leaving without asking', async () => {
    editor.change(TWO_ROOMS);
    const leaving = editor.mayLeave();
    backend.expectOne({ method: 'PUT', url: PLAN }).flush({ revision: 4, layout: TWO_ROOMS });

    expect(await leaving).toBe(true);
    expect(ask).not.toHaveBeenCalled();
  });

  it('asks before leaving a plan that cannot be saved', async () => {
    editor.change(TWO_ROOMS);
    const leaving = editor.mayLeave();
    backend
      .expectOne({ method: 'PUT', url: PLAN })
      .flush(null, { status: 503, statusText: 'Unavailable' });

    expect(ask).toHaveBeenCalledOnce();
    ask.mock.calls[0][0].onCancel();
    expect(await leaving).toBe(false);
    editor.saveNow();
    backend.expectOne({ method: 'PUT', url: PLAN }).flush({ revision: 4, layout: TWO_ROOMS });
  });

  it('takes a newer plan when nothing waits to be saved', () => {
    editor.refresh();
    backend.expectOne(PLAN).flush({ revision: 4, layout: TWO_ROOMS });

    expect(editor.layout()).toEqual(TWO_ROOMS);
  });

  it('does not read over unsaved changes', () => {
    editor.change(TWO_ROOMS);
    editor.refresh();
    backend.expectNone({ method: 'GET', url: PLAN });

    vi.advanceTimersByTime(1000);
    backend.expectOne({ method: 'PUT', url: PLAN }).flush({ revision: 4, layout: TWO_ROOMS });
  });
});
