import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { Recurrence, Task } from '../data/organizer-models';
import { TaskChip } from './task-chip';

function task(recurrence: Recurrence | null, date: string): Task {
  return {
    id: 'leki',
    title: 'Leki',
    description: '',
    due: { date, time: '08:00' },
    recurrence,
    reminder: null,
    schedule: null,
    nextDateIfDoneToday: null,
    nextTimeIfDoneNow: null,
    finished: false,
  };
}

const EVERY_12_HOURS: Recurrence = { kind: 'FIXED', every: { count: 12, unit: 'HOUR' } };

describe('TaskChip', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: ClockService, useValue: { today: () => '2026-12-29' } }],
    });
  });

  function chipOf(shown: Task): HTMLElement {
    const fixture = TestBed.createComponent(TaskChip);
    fixture.componentRef.setInput('task', shown);
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).querySelector('.task-chip') as HTMLElement;
  }

  it('marks a repeated task', () => {
    const chip = chipOf(task(EVERY_12_HOURS, '2026-12-30'));

    expect(chip.classList).toContain('repeated');
  });

  it('leaves a one-off task unmarked', () => {
    const chip = chipOf(task(null, '2026-12-30'));

    expect(chip.classList).not.toContain('repeated');
  });

  it('shows a late repeated task as late', () => {
    const chip = chipOf(task(EVERY_12_HOURS, '2026-12-27'));

    expect(chip.classList).toContain('late');
    expect(chip.classList).not.toContain('repeated');
  });
});
