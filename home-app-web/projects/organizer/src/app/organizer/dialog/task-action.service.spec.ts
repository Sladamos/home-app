import { TestBed } from '@angular/core/testing';
import { ClockService, ConfirmService, ToastService } from '@home-app/shell';
import { of } from 'rxjs';
import { translationTesting } from '../../../testing/translation-testing';
import { Recurrence, Task } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerDialogService } from './organizer-dialog.service';
import { TaskActionService } from './task-action.service';

const ONE_OFF: Task = {
  id: 'task',
  title: 'Dentysta',
  description: '',
  due: { date: '2026-12-18', time: '10:30' },
  recurrence: null,
  reminder: null,
  schedule: null,
  nextDateIfDoneToday: null,
  nextTimeIfDoneNow: null,
  finished: false,
};

function repeated(kind: Recurrence['kind']): Task {
  return { ...ONE_OFF, recurrence: { kind, every: { count: 1, unit: 'MONTH' } } };
}

describe('TaskActionService', () => {
  const organizerService = {
    taskOf: vi.fn(),
    settings: vi.fn(),
    complete: vi.fn(() => of(undefined)),
    undoCompletion: vi.fn(() => of(undefined)),
    moveTask: vi.fn(() => of(undefined)),
    saveTask: vi.fn(() => of(undefined)),
    moveToTrash: vi.fn(() => of(undefined)),
    restoreFromTrash: vi.fn(() => of(undefined)),
  };
  let taskActionService: TaskActionService;
  let toastService: ToastService;
  let organizerDialogService: OrganizerDialogService;

  beforeEach(() => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        { provide: OrganizerService, useValue: organizerService },
        { provide: ClockService, useValue: { today: () => '2026-12-17' } },
      ],
    });
    taskActionService = TestBed.inject(TaskActionService);
    toastService = TestBed.inject(ToastService);
    organizerDialogService = TestBed.inject(OrganizerDialogService);
  });

  it('finishes a one-off task at once and can undo it', () => {
    taskActionService.finish(ONE_OFF);

    expect(organizerService.complete).toHaveBeenCalledWith(
      expect.objectContaining({ taskId: 'task', doneOn: '2026-12-17' }),
      { choice: 'SCHEDULE' },
    );
    expect(organizerDialogService.current()).toBeNull();

    toastService.undo();
    expect(organizerService.undoCompletion).toHaveBeenCalledOnce();
  });

  it('asks about the next date of a repeated task before finishing it', () => {
    taskActionService.finish(repeated('AFTER_DONE'));

    expect(organizerService.complete).not.toHaveBeenCalled();
    expect(organizerDialogService.current()).toEqual({ kind: 'completion', id: 'task' });
  });

  it('tells the next date of a repeated task, or that it waits for one', () => {
    organizerService.taskOf.mockReturnValue({ ...ONE_OFF, due: { date: '2027-01-15', time: '' } });
    taskActionService.complete(repeated('FIXED'), { choice: 'SCHEDULE' });
    expect(toastService.current()?.params).toEqual({ when: 'pt., 15 stycznia 2027' });

    organizerService.taskOf.mockReturnValue({ ...ONE_OFF, due: null });
    taskActionService.complete(repeated('FIXED'), { choice: 'UNDATED' });
    expect(toastService.current()?.messageKey).toBe('organizer.toast.waiting');
  });

  it('moves a dropped task and keeps its hour', () => {
    taskActionService.dropOn(ONE_OFF, '2026-12-20');

    const due = { date: '2026-12-20', time: '10:30' };
    expect(organizerService.moveTask).toHaveBeenCalledWith('task', due, 'ONCE');

    toastService.undo();
    expect(organizerService.saveTask).toHaveBeenCalledWith(ONE_OFF);
  });

  it('asks what to move when a task with a fixed date is dropped', () => {
    taskActionService.dropOn(repeated('FIXED'), '2026-12-20');

    expect(organizerService.moveTask).not.toHaveBeenCalled();
    expect(organizerDialogService.current()).toEqual({
      kind: 'move',
      id: 'task',
      date: '2026-12-20',
    });
  });

  it('does nothing when a task is dropped on its own day', () => {
    taskActionService.dropOn(ONE_OFF, '2026-12-18');

    expect(organizerService.moveTask).not.toHaveBeenCalled();
    expect(toastService.current()).toBeNull();
  });

  it('moves a task to the trash only after the question, and brings it back', () => {
    taskActionService.askToRemove(ONE_OFF);
    expect(organizerService.moveToTrash).not.toHaveBeenCalled();

    TestBed.inject(ConfirmService).confirm();
    expect(organizerService.moveToTrash).toHaveBeenCalledWith('task');

    toastService.undo();
    expect(organizerService.restoreFromTrash).toHaveBeenCalledWith('task');
  });
});
