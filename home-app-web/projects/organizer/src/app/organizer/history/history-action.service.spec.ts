import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { of, throwError } from 'rxjs';
import { translationTesting } from '../../../testing/translation-testing';
import { Completion } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { HistoryActionService } from './history-action.service';

const DONE: Completion = {
  id: 'done',
  taskId: 'bedding',
  doneOn: '2026-12-12',
  due: null,
  forgotten: false,
};

describe('HistoryActionService', () => {
  const organizerService = {
    taskOf: vi.fn(() => ({ title: 'Pościel' })),
    forgetCompletion: vi.fn(() => of(undefined)),
    recallCompletion: vi.fn(() => of(undefined)),
    clearHistory: vi.fn(() => of(undefined)),
  };
  let historyActionService: HistoryActionService;
  let toastService: ToastService;
  let organizerDialogService: OrganizerDialogService;

  beforeEach(() => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [{ provide: OrganizerService, useValue: organizerService }],
    });
    historyActionService = TestBed.inject(HistoryActionService);
    toastService = TestBed.inject(ToastService);
    organizerDialogService = TestBed.inject(OrganizerDialogService);
  });

  it('forgets an entry at once, closes its details and can bring it back', () => {
    organizerDialogService.openCompletion('done');

    historyActionService.forget(DONE);

    expect(organizerService.forgetCompletion).toHaveBeenCalledWith(DONE);
    expect(organizerDialogService.current()).toBeNull();
    expect(toastService.current()).toMatchObject({
      messageKey: 'organizer.toast.forgotten',
      params: { what: 'Pościel' },
    });

    toastService.undo();
    expect(organizerService.recallCompletion).toHaveBeenCalledWith(DONE);
    expect(toastService.current()?.messageKey).toBe('organizer.toast.undone');
  });

  it('keeps the details open when the entry was not forgotten', () => {
    organizerService.forgetCompletion.mockReturnValueOnce(throwError(() => new Error('offline')));
    organizerDialogService.openCompletion('done');

    historyActionService.forget(DONE);

    expect(organizerDialogService.current()).toEqual({ kind: 'done', id: 'done' });
  });

  it('clears the old history and tells how much is gone, without a way back', () => {
    organizerDialogService.clearHistory();

    historyActionService.clear('2026-06-19', 3);

    expect(organizerService.clearHistory).toHaveBeenCalledWith('2026-06-19');
    expect(organizerDialogService.current()).toBeNull();
    expect(toastService.current()).toMatchObject({
      messageKey: 'organizer.toast.forgotten',
      params: { what: '3 wpisy' },
    });
    expect(toastService.current()?.undo).toBeUndefined();
  });
});
