import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { ConfirmService, ToastService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { NotePageActionService } from './note-page-action.service';
import { NotePageWritingService } from './note-page-writing.service';
import { NotePageService } from './note-page.service';
import { NoteTreeService } from './note-tree.service';

const API = '/api/organizer';
const PAGES = [
  { id: 'flat', title: 'Mieszkanie', pinned: false },
  { id: 'viewing', title: 'Oględziny', pinned: false, parentId: 'flat' },
  { id: 'rates', title: 'Raty', pinned: false, parentId: 'flat' },
  { id: 'study', title: ' ', pinned: true },
];

describe('NotePageActionService', () => {
  const navigate = vi.fn();
  let notePageActionService: NotePageActionService;
  let noteTreeService: NoteTreeService;
  let backend: HttpTestingController;

  beforeEach(() => {
    navigate.mockReset().mockResolvedValue(true);
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Router, useValue: { navigate } },
      ],
    });
    notePageActionService = TestBed.inject(NotePageActionService);
    noteTreeService = TestBed.inject(NoteTreeService);
    backend = TestBed.inject(HttpTestingController);
    TestBed.inject(NotePageService).load();
    answerRead();
  });

  afterEach(() => backend.verify());

  function answerRead(): void {
    backend.expectOne(`${API}/note-pages`).flush(PAGES);
    backend.expectOne(`${API}/note-page-trash`).flush([]);
  }

  function expectPlace(id: string, place: object): void {
    const request = backend.expectOne(`${API}/note-pages/${id}/place`);
    expect(request.request.body).toEqual(place);
    request.flush(null);
    answerRead();
  }

  it('opens a new subpage and unfolds its parent', async () => {
    noteTreeService.toggle('flat');

    await notePageActionService.add('flat');
    const request = backend.expectOne({ method: 'PUT' });
    expect(request.request.body).toEqual({ parentId: 'flat' });
    request.flush(null);
    answerRead();

    const page = request.request.url.split('/').at(-1);
    expect(navigate).toHaveBeenCalledWith(
      ['/notes'],
      expect.objectContaining({ queryParams: { page } }),
    );
    expect(noteTreeService.isFolded('flat')).toBe(false);
  });

  it('adds and removes nothing when the writer stays with unsaved words', async () => {
    vi.spyOn(TestBed.inject(NotePageWritingService), 'mayLeave').mockResolvedValue(false);

    await notePageActionService.add('');
    await notePageActionService.askToRemove(noteTreeService.pageOf('flat')!, 'flat');

    expect(TestBed.inject(ConfirmService).current()).toBeNull();
    expect(navigate).not.toHaveBeenCalled();
  });

  it('puts a moved page back where it was', () => {
    notePageActionService.place({ id: 'viewing', parentId: 'study', beforeId: '' });
    expectPlace('viewing', { parentId: 'study', beforeId: undefined });

    TestBed.inject(ToastService).current()?.undo?.();

    expectPlace('viewing', { parentId: 'flat', beforeId: 'rates' });
  });

  it('does not put a page into itself or its subpage', () => {
    notePageActionService.place({ id: 'flat', parentId: 'flat', beforeId: '' });
    notePageActionService.place({ id: 'flat', parentId: 'viewing', beforeId: '' });

    expect(TestBed.inject(ToastService).current()).toBeNull();
  });

  it('asks before removing and opens the parent afterwards', async () => {
    await notePageActionService.askToRemove(noteTreeService.pageOf('viewing')!, 'viewing');
    backend.expectNone({ method: 'PUT' });

    TestBed.inject(ConfirmService).confirm();
    backend.expectOne(`${API}/note-page-trash/viewing`).flush(null);
    answerRead();

    expect(navigate).toHaveBeenCalledWith(
      ['/notes'],
      expect.objectContaining({ queryParams: { page: 'flat' } }),
    );
  });

  it('tells when the removed page has subpages', async () => {
    const confirmService = TestBed.inject(ConfirmService);

    await notePageActionService.askToRemove(noteTreeService.pageOf('flat')!, '');
    expect(confirmService.current()?.textKey).toBe('organizer.page.removal.textWithSubpages');

    await notePageActionService.askToRemove(noteTreeService.pageOf('study')!, '');
    expect(confirmService.current()?.textKey).toBe('organizer.page.removal.text');
  });

  it('opens the parent of a removed page also when its subpage was open', async () => {
    await notePageActionService.askToRemove(noteTreeService.pageOf('flat')!, 'rates');
    TestBed.inject(ConfirmService).confirm();
    backend.expectOne(`${API}/note-page-trash/flat`).flush(null);
    answerRead();

    expect(navigate).toHaveBeenCalledWith(['/notes'], expect.objectContaining({ queryParams: {} }));
  });

  it('stays on the open page when another one is removed and brought back', async () => {
    const mayLeave = vi.spyOn(TestBed.inject(NotePageWritingService), 'mayLeave');

    await notePageActionService.askToRemove(noteTreeService.pageOf('viewing')!, 'flat');
    TestBed.inject(ConfirmService).confirm();
    backend.expectOne(`${API}/note-page-trash/viewing`).flush(null);
    answerRead();
    TestBed.inject(ToastService).undo();
    const restoring = backend.expectOne(`${API}/note-page-trash/viewing`);
    expect(restoring.request.method).toBe('DELETE');
    restoring.flush(null);
    answerRead();

    expect(mayLeave).not.toHaveBeenCalled();
    expect(navigate).not.toHaveBeenCalled();
  });
});
