import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { Completion } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { HistoryPeriodService } from './history-period.service';

function doneOn(day: string): Completion {
  return { id: day, taskId: 'task', doneOn: day, due: null, forgotten: false };
}

describe('HistoryPeriodService', () => {
  let historyPeriodService: HistoryPeriodService;

  beforeEach(() => {
    const history = signal(
      ['2026-12-19', '2026-11-19', '2026-11-18', '2026-03-01', '2025-01-05'].map(doneOn),
    );
    TestBed.configureTestingModule({
      providers: [
        { provide: ClockService, useValue: { today: () => '2026-12-19' } },
        { provide: OrganizerService, useValue: { history } },
      ],
    });
    historyPeriodService = TestBed.inject(HistoryPeriodService);
  });

  it.each([
    ['MONTH', '2026-11-19', 3],
    ['HALF_YEAR', '2026-06-19', 2],
    ['YEAR', '2025-12-19', 1],
    ['ALL', '2026-12-20', 5],
  ] as const)('clears the period %s before %s', (period, day, count) => {
    expect(historyPeriodService.startOf(period)).toBe(day);
    expect(historyPeriodService.countBefore(day)).toBe(count);
  });

  it('keeps what was done on the chosen day itself', () => {
    expect(historyPeriodService.countBefore('2025-01-05')).toBe(0);
    expect(historyPeriodService.countBefore('2025-01-06')).toBe(1);
  });

  it('clears nothing until a day is chosen', () => {
    expect(historyPeriodService.countBefore('')).toBe(0);
  });
});
