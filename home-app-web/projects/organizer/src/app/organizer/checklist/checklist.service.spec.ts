import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { ChecklistService } from './checklist.service';

const API = '/api/organizer';

function list(checked: boolean) {
  const items = [{ id: 'milk', text: 'Mleko', checked, position: 0 }];
  return { id: 'shop', name: 'Zakupy', kind: 'ONE_TIME', items, archivedOn: null };
}

describe('ChecklistService', () => {
  const show = vi.fn();
  let checklistService: ChecklistService;
  let backend: HttpTestingController;

  beforeEach(() => {
    show.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ToastService, useValue: { show } },
      ],
    });
    checklistService = TestBed.inject(ChecklistService);
    backend = TestBed.inject(HttpTestingController);
    checklistService.load();
    answerContents(list(false), { ...list(true), id: 'old', archivedOn: '2026-12-07' });
  });

  afterEach(() => backend.verify());

  function answerContents(...lists: readonly unknown[]): void {
    backend.expectOne(`${API}/checklists`).flush(lists);
    backend.expectOne(`${API}/checklist-trash`).flush([]);
  }

  function ticked(): boolean | undefined {
    return checklistService.open()[0]?.items[0]?.checked;
  }

  it('divides lists into open and archived ones', () => {
    expect(checklistService.loading()).toBe('READY');
    expect(checklistService.open().map(({ id }) => id)).toEqual(['shop']);
    expect(checklistService.archive().map(({ id }) => id)).toEqual(['old']);
  });

  it('shows a tick at once and sends quick ticks one after another', () => {
    checklistService.changeItems('shop', { milk: { checked: true } });
    expect(ticked()).toBe(true);
    checklistService.changeItems('shop', { milk: { checked: false } });
    expect(ticked()).toBe(false);
    expect(checklistService.changing()).toBe(true);

    const first = backend.expectOne(`${API}/checklists/shop`);
    expect(first.request.body).toEqual({ items: { milk: { checked: true } } });
    first.flush(list(true));
    expect(ticked()).toBe(false);

    backend.expectOne(`${API}/checklists/shop`).flush(list(false));
    expect(ticked()).toBe(false);
    expect(checklistService.changing()).toBe(false);
  });

  it('ignores an older read that comes after a tick', () => {
    checklistService.reload();
    checklistService.changeItems('shop', { milk: { checked: true } });
    answerContents(list(false));

    expect(ticked()).toBe(true);
    backend.expectOne(`${API}/checklists/shop`).flush(list(true));
    expect(ticked()).toBe(true);
  });

  it('says that a change failed and shows what is really kept', () => {
    checklistService.changeItems('shop', { milk: { checked: true } });

    backend.expectOne(`${API}/checklists/shop`).flush(null, { status: 500, statusText: 'Error' });

    expect(show).toHaveBeenCalledWith({ messageKey: 'organizer.error.unexpected' });
    answerContents(list(false));
    expect(ticked()).toBe(false);
  });

  it('archives a list only after its ticks are kept', () => {
    checklistService.changeItems('shop', { milk: { checked: true } });
    checklistService.moveToArchive('shop').subscribe();
    backend.expectNone(`${API}/checklist-archive/shop`);

    backend.expectOne(`${API}/checklists/shop`).flush(list(true));
    backend.expectOne(`${API}/checklist-archive/shop`).flush(null);
    answerContents({ ...list(true), archivedOn: '2026-12-20' });

    expect(checklistService.open()).toEqual([]);
  });
});
