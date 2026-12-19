import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClockService, ConfirmService, ToastService } from '@home-app/shell';
import { EntryWritingService } from './entry-writing.service';
import { EquipmentEntry } from './equipment-models';

const API = '/api/organizer/equipment';
const FILTER: EquipmentEntry = { id: 'e', day: '2026-11-22', text: 'Filtr' };

describe('EntryWritingService', () => {
  let entryWritingService: EntryWritingService;
  let confirmService: ConfirmService;
  let toastService: ToastService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ClockService, useValue: { today: () => '2026-12-19' } },
      ],
    });
    entryWritingService = TestBed.inject(EntryWritingService);
    confirmService = TestBed.inject(ConfirmService);
    toastService = TestBed.inject(ToastService);
    backend = TestBed.inject(HttpTestingController);
    entryWritingService.start('washer');
  });

  afterEach(() => backend.verify());

  function answerContents(): void {
    backend.expectOne(API).flush([]);
    backend.expectOne('/api/organizer/equipment-trash').flush([]);
  }

  it('starts with an empty entry from today', () => {
    expect(entryWritingService.written()).toMatchObject({ day: '2026-12-19', text: '' });
    expect(entryWritingService.edited()).toBe(false);
    expect(entryWritingService.changed()).toBe(false);
  });

  it('saves the entry and is ready for the next one', () => {
    entryWritingService.change({ text: '  Odkamieniony\n', day: '2026-12-13' });
    const { id } = entryWritingService.written();
    entryWritingService.save();

    const saving = backend.expectOne(`${API}/washer/entries/${id}`);
    expect(saving.request.body).toEqual({ day: '2026-12-13', text: 'Odkamieniony' });
    saving.flush(null);
    answerContents();

    expect(entryWritingService.written()).toMatchObject({ day: '2026-12-19', text: '' });
    expect(entryWritingService.written().id).not.toBe(id);
    expect(toastService.current()?.messageKey).toBe('organizer.entry.added');
  });

  it('keeps the text when saving fails', () => {
    entryWritingService.change({ text: 'Filtr' });
    entryWritingService.save();
    backend
      .expectOne(({ url }) => url.startsWith(`${API}/washer/entries/`))
      .error(new ProgressEvent('error'));

    expect(entryWritingService.written().text).toBe('Filtr');
    expect(entryWritingService.changed()).toBe(true);
  });

  it('does not save an empty entry', () => {
    entryWritingService.change({ text: '  ' });
    entryWritingService.save();

    expect(entryWritingService.changed()).toBe(false);
  });

  it('asks before an entry that was not saved is lost', () => {
    const left = vi.fn();
    entryWritingService.change({ text: 'Filtr' });
    entryWritingService.leave(left);
    confirmService.cancel();
    expect(left).not.toHaveBeenCalled();
    expect(entryWritingService.written().text).toBe('Filtr');

    entryWritingService.leave(left);
    confirmService.confirm();
    expect(left).toHaveBeenCalledOnce();
    expect(entryWritingService.changed()).toBe(false);
  });

  it('a new day alone is worth a question only in an entry that exists', () => {
    entryWritingService.change({ day: '2026-12-01' });
    expect(entryWritingService.changed()).toBe(false);

    entryWritingService.edit(FILTER);
    expect(entryWritingService.edited()).toBe(true);
    entryWritingService.change({ day: '2026-12-01' });
    expect(entryWritingService.changed()).toBe(true);
  });

  it('closes an entry that was opened and not changed without sending it', () => {
    entryWritingService.edit(FILTER);
    entryWritingService.save();

    expect(entryWritingService.edited()).toBe(false);
  });

  it('removes an entry and brings the same one back', () => {
    entryWritingService.remove(FILTER);
    const removing = backend.expectOne(`${API}/washer/entries/e`);
    expect(removing.request.method).toBe('DELETE');
    removing.flush(null);
    answerContents();

    toastService.undo();
    const restoring = backend.expectOne(`${API}/washer/entries/e`);
    expect(restoring.request.body).toEqual({ day: '2026-11-22', text: 'Filtr' });
    restoring.flush(null);
    answerContents();
  });
});
