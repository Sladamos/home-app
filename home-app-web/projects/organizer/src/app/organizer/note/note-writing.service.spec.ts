import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { StickyNote } from './note-models';
import { NoteWritingService } from './note-writing.service';
import { StickyNoteService } from './sticky-note.service';

const API = '/api/organizer';
const DRILL: StickyNote = {
  id: 'drill',
  text: 'Wiertarka',
  colour: 'PINK',
  addedOn: '2026-12-19',
};

describe('NoteWritingService', () => {
  let noteWritingService: NoteWritingService;
  let confirmService: ConfirmService;
  let toastService: ToastService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    noteWritingService = TestBed.inject(NoteWritingService);
    confirmService = TestBed.inject(ConfirmService);
    toastService = TestBed.inject(ToastService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerContents(...notes: readonly StickyNote[]): void {
    backend.expectOne(`${API}/sticky-notes`).flush([...notes]);
    backend.expectOne(`${API}/sticky-note-trash`).flush([]);
  }

  it('starts a new note in the colour of the first one', () => {
    noteWritingService.add();
    expect(noteWritingService.written()).toMatchObject({ text: '', colour: 'YELLOW' });

    TestBed.inject(StickyNoteService).load();
    answerContents(DRILL);
    noteWritingService.add();

    expect(noteWritingService.written()).toMatchObject({ colour: 'PINK', added: true });
  });

  it('saves a new note without the space around the text', () => {
    noteWritingService.add();
    noteWritingService.change({ text: '  Filmy:\n– Diuna 2\n ', colour: 'BLUE' });
    const id = noteWritingService.written()?.id;
    noteWritingService.save();

    const request = backend.expectOne(`${API}/sticky-notes/${id}`);
    expect(request.request.body).toEqual({ text: 'Filmy:\n– Diuna 2', colour: 'BLUE' });
    request.flush(null);
    answerContents(DRILL);

    expect(noteWritingService.written()).toBeNull();
    expect(toastService.current()?.messageKey).toBe('organizer.note.added');
  });

  it('keeps the text when it could not be saved and sends it again as the same note', () => {
    noteWritingService.add();
    noteWritingService.change({ text: 'Wiertarka' });
    const id = noteWritingService.written()?.id;
    noteWritingService.save();
    backend.expectOne(`${API}/sticky-notes/${id}`).error(new ProgressEvent('error'));
    expect(noteWritingService.written()?.text).toBe('Wiertarka');

    noteWritingService.save();
    backend.expectOne(`${API}/sticky-notes/${id}`).flush(null);
    answerContents();
    expect(noteWritingService.written()).toBeNull();
  });

  it('saves neither an empty note nor one that did not change', () => {
    noteWritingService.add();
    noteWritingService.change({ text: ' \n ' });
    noteWritingService.save();
    expect(noteWritingService.written()).not.toBeNull();

    noteWritingService.edit(DRILL);
    noteWritingService.save();
    expect(noteWritingService.written()).toBeNull();
  });

  it('counts a new colour as a change only on a note that exists', () => {
    noteWritingService.add();
    noteWritingService.change({ colour: 'GREEN' });
    expect(noteWritingService.changed()).toBe(false);

    noteWritingService.edit(DRILL);
    noteWritingService.change({ colour: 'GREEN' });
    expect(noteWritingService.changed()).toBe(true);
    noteWritingService.change({ colour: 'PINK', text: 'Wiertarka ' });
    expect(noteWritingService.changed()).toBe(false);
  });

  it('asks before another note takes the place of unsaved changes', () => {
    noteWritingService.edit(DRILL);
    noteWritingService.change({ text: 'Wiertarka Tomka' });
    noteWritingService.add();
    confirmService.cancel();
    expect(noteWritingService.written()?.text).toBe('Wiertarka Tomka');

    noteWritingService.add();
    confirmService.confirm();
    expect(noteWritingService.written()?.added).toBe(true);
  });

  it('lets the page go only when nothing would be lost', async () => {
    noteWritingService.edit(DRILL);
    expect(await noteWritingService.mayLeave()).toBe(true);
    expect(noteWritingService.written()).toBeNull();

    noteWritingService.edit(DRILL);
    noteWritingService.change({ text: 'Inna' });
    const staying = noteWritingService.mayLeave();
    confirmService.cancel();
    expect(await staying).toBe(false);
    expect(noteWritingService.written()?.text).toBe('Inna');

    const leaving = noteWritingService.mayLeave();
    confirmService.confirm();
    expect(await leaving).toBe(true);
    expect(noteWritingService.written()).toBeNull();
  });
});
