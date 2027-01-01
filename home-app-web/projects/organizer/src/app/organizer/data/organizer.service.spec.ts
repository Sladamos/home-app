import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { OrganizerTaskView } from '../../api/organizer';
import { OrganizerService } from './organizer.service';

const API = '/api/organizer';

function view(title: string, finished = false): OrganizerTaskView {
  return {
    id: title,
    title,
    description: '',
    due: { date: '2026-12-18', time: '18:00:00' },
    recurrence: { kind: 'FIXED', everyCount: 1, everyUnit: 'MONTH', quietAtNight: false },
    reminder: { beforeCount: 0, beforeUnit: 'DAY', important: false },
    scheduledOn: '2026-12-15',
    scheduledDayOfMonth: 15,
    nextDateIfDoneToday: '2027-01-15',
    nextTimeIfDoneNow: '18:00:00',
    finished,
  };
}

describe('OrganizerService', () => {
  let organizerService: OrganizerService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    organizerService = TestBed.inject(OrganizerService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerSettings(): void {
    backend.expectOne(`${API}/settings`).flush({
      reminderHour: '08:00:00',
      desktopNotices: true,
      quietHours: { on: true, from: '22:30:00', to: '07:00:00' },
    });
  }

  function answerContents(tasks: OrganizerTaskView[]): void {
    backend.expectOne(`${API}/tasks`).flush(tasks);
    backend.expectOne(`${API}/completions`).flush([]);
    backend.expectOne(`${API}/trash`).flush([]);
  }

  it('reads tasks with hours as they are written on screen', () => {
    organizerService.load();
    expect(organizerService.loading()).toBe('LOADING');
    answerSettings();
    answerContents([view('Prąd'), view('Gotowe', true)]);

    expect(organizerService.loading()).toBe('READY');
    expect(organizerService.settings().reminderHour).toBe('08:00');
    expect(organizerService.settings().quietHours).toEqual({
      on: true,
      from: '22:30',
      to: '07:00',
    });
    expect(organizerService.waitingTasks()).toEqual([
      {
        id: 'Prąd',
        title: 'Prąd',
        description: '',
        due: { date: '2026-12-18', time: '18:00' },
        recurrence: { kind: 'FIXED', every: { count: 1, unit: 'MONTH' } },
        reminder: { before: { count: 0, unit: 'DAY' }, every: null },
        schedule: { date: '2026-12-15', dayOfMonth: 15 },
        nextDateIfDoneToday: '2027-01-15',
        nextTimeIfDoneNow: '18:00',
        finished: false,
      },
    ]);
    expect(organizerService.taskOf('Gotowe')?.finished).toBe(true);
  });

  it('tells that nothing could be read, and keeps the tasks when only a later read fails', () => {
    organizerService.load();
    backend.expectOne(`${API}/settings`).error(new ProgressEvent('error'));
    backend.match(() => true);
    expect(organizerService.loading()).toBe('FAILED');

    organizerService.load();
    answerSettings();
    answerContents([view('Prąd')]);
    organizerService.reload();
    backend.expectOne(`${API}/settings`).error(new ProgressEvent('error'));
    backend.match(() => true);

    expect(organizerService.loading()).toBe('READY');
    expect(organizerService.waitingTasks()).toHaveLength(1);
  });

  it('sends a task and reads everything again', () => {
    const saved = vi.fn();
    organizerService
      .saveTask({
        id: 'new',
        title: 'Paczka',
        description: '',
        due: { date: '2026-12-18', time: '' },
        recurrence: null,
        reminder: { before: { count: 2, unit: 'DAY' }, every: { count: 1, unit: 'DAY' } },
      })
      .subscribe(saved);

    const saving = backend.expectOne(`${API}/tasks/new`);
    expect(saving.request.method).toBe('PUT');
    expect(saving.request.body).toEqual({
      title: 'Paczka',
      description: '',
      due: { date: '2026-12-18' },
      recurrence: { kind: 'NONE' },
      reminder: { beforeCount: 2, beforeUnit: 'DAY', repeatEveryDays: 1 },
    });
    saving.flush(null);
    answerContents([view('Paczka')]);

    expect(saved).toHaveBeenCalledOnce();
    expect(organizerService.waitingTasks()).toHaveLength(1);
  });

  it('sends and reads a task that waits out the night', () => {
    organizerService
      .saveTask({
        id: 'krople',
        title: 'Krople do oczu',
        description: '',
        due: { date: '2026-12-18', time: '08:00' },
        recurrence: { kind: 'FIXED', every: { count: 3, unit: 'HOUR' }, quietAtNight: true },
        reminder: null,
      })
      .subscribe();

    const saving = backend.expectOne(`${API}/tasks/krople`);
    expect(saving.request.body.recurrence).toEqual({
      kind: 'FIXED',
      everyCount: 3,
      everyUnit: 'HOUR',
      quietAtNight: true,
    });
    saving.flush(null);
    const hourly = view('Krople do oczu');
    answerContents([
      {
        ...hourly,
        recurrence: { kind: 'FIXED', everyCount: 3, everyUnit: 'HOUR', quietAtNight: true },
      },
      { ...view('Prąd'), recurrence: { ...hourly.recurrence, quietAtNight: false } },
    ]);

    expect(organizerService.taskOf('Krople do oczu')?.recurrence).toEqual({
      kind: 'FIXED',
      every: { count: 3, unit: 'HOUR' },
      quietAtNight: true,
    });
    expect(organizerService.taskOf('Prąd')?.recurrence).toEqual({
      kind: 'FIXED',
      every: { count: 1, unit: 'MONTH' },
    });
  });

  it('sends and reads an important reminder', () => {
    organizerService
      .saveTask({
        id: 'tabletki',
        title: 'Tabletki',
        description: '',
        due: { date: '2026-12-18', time: '09:00' },
        recurrence: null,
        reminder: { before: { count: 0, unit: 'DAY' }, every: null, important: true },
      })
      .subscribe();

    const saving = backend.expectOne(`${API}/tasks/tabletki`);
    expect(saving.request.body.reminder).toEqual({
      beforeCount: 0,
      beforeUnit: 'DAY',
      important: true,
    });
    saving.flush(null);
    const pills = view('Tabletki');
    answerContents([
      { ...pills, reminder: { beforeCount: 0, beforeUnit: 'DAY', important: true } },
      { ...view('Prąd'), reminder: { beforeCount: 0, beforeUnit: 'DAY', important: false } },
    ]);

    expect(organizerService.taskOf('Tabletki')?.reminder).toEqual({
      before: { count: 0, unit: 'DAY' },
      every: null,
      important: true,
    });
    expect(organizerService.taskOf('Prąd')?.reminder).toEqual({
      before: { count: 0, unit: 'DAY' },
      every: null,
    });
  });

  it('does not let an older slower read bring back what has changed', () => {
    organizerService.reload();
    answerSettings();
    const olderTasks = backend.expectOne(`${API}/tasks`);
    const olderCompletions = backend.expectOne(`${API}/completions`);
    const olderTrash = backend.expectOne(`${API}/trash`);

    organizerService.moveToTrash('Prąd').subscribe();
    backend.expectOne(`${API}/trash/Prąd`).flush(null);
    answerContents([]);
    olderTasks.flush([view('Prąd')]);
    olderCompletions.flush([]);
    olderTrash.flush([]);

    expect(organizerService.waitingTasks()).toEqual([]);
  });

  it('sends the chosen next date of a done task', () => {
    const completion = {
      id: 'done',
      taskId: 'Prąd',
      doneOn: '2026-12-17',
      due: null,
      forgotten: false,
    };
    organizerService
      .complete(completion, { choice: 'CHOSEN', due: { date: '2027-01-02', time: '18:00' } })
      .subscribe();

    const completing = backend.expectOne(`${API}/tasks/Prąd/completions/done`);
    expect(completing.request.body).toEqual({
      doneOn: '2026-12-17',
      next: 'CHOSEN',
      nextDue: { date: '2027-01-02', time: '18:00' },
    });
    completing.flush(null);
    answerContents([]);
  });

  it.each([
    [{ count: 3, unit: 'HOUR' }, { count: 1, unit: 'HOUR' }, 180, 60],
    [{ count: 45, unit: 'MINUTE' }, { count: 10, unit: 'MINUTE' }, 45, 10],
  ] as const)('sends and reads a reminder by the clock %#', (before, every, minutes, repeat) => {
    const due = { date: '2026-12-18', time: '18:00' };
    organizerService
      .saveTask({
        id: 'mechanic',
        title: 'Mechanik',
        description: '',
        due,
        recurrence: null,
        reminder: { before, every },
      })
      .subscribe();
    const reminder = {
      beforeCount: 0,
      beforeUnit: 'DAY',
      beforeMinutes: minutes,
      repeatEveryMinutes: repeat,
    };

    const saving = backend.expectOne(`${API}/tasks/mechanic`);
    expect(saving.request.body.reminder).toEqual(reminder);
    saving.flush({});
    backend.expectOne(`${API}/tasks`).flush([
      {
        id: 'mechanic',
        title: 'Mechanik',
        description: '',
        due: { date: '2026-12-18', time: '18:00:00' },
        recurrence: { kind: 'NONE' },
        reminder,
        finished: false,
      },
    ]);
    backend.expectOne(`${API}/completions`).flush([]);
    backend.expectOne(`${API}/trash`).flush([]);

    expect(organizerService.taskOf('mechanic')?.reminder).toEqual({ before, every });
  });

  it('forgets an entry of the history but still knows when the task was last done', () => {
    const completion = {
      id: 'done',
      taskId: 'bedding',
      doneOn: '2026-12-12',
      due: null,
      forgotten: false,
    };
    const answerWith = (forgotten: boolean) => {
      backend.expectOne(`${API}/tasks`).flush([]);
      backend
        .expectOne(`${API}/completions`)
        .flush([{ id: 'done', taskId: 'bedding', doneOn: '2026-12-12', forgotten }]);
      backend.expectOne(`${API}/trash`).flush([]);
    };

    organizerService.forgetCompletion(completion).subscribe();
    const forgetting = backend.expectOne(`${API}/tasks/bedding/completions/done`);
    expect(forgetting.request.method).toBe('PATCH');
    expect(forgetting.request.body).toEqual({ forgotten: true });
    forgetting.flush({});
    answerWith(true);
    expect(organizerService.history()).toEqual([]);
    expect(organizerService.newestCompletionOf('bedding')?.doneOn).toBe('2026-12-12');

    organizerService.recallCompletion(completion).subscribe();
    const recalling = backend.expectOne(`${API}/tasks/bedding/completions/done`);
    expect(recalling.request.body).toEqual({ forgotten: false });
    recalling.flush({});
    answerWith(false);
    expect(organizerService.history()).toHaveLength(1);
  });

  it('clears the history before a day', () => {
    organizerService.clearHistory('2026-06-19').subscribe();

    const clearing = backend.expectOne(`${API}/completions?doneBefore=2026-06-19`);
    expect(clearing.request.method).toBe('DELETE');
    clearing.flush(null);
    backend.expectOne(`${API}/tasks`).flush([]);
    backend.expectOne(`${API}/completions`).flush([]);
    backend.expectOne(`${API}/trash`).flush([]);
  });
});
