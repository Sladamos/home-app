import { TestBed } from '@angular/core/testing';
import { CsHabit } from '../data/games-models';
import { CsHabitAxisService } from './cs-habit-axis.service';

function habit(more: Partial<CsHabit> = {}): CsHabit {
  return {
    habit: 'REFRAGS',
    you: 38,
    level: 49,
    pro: 61,
    lowest: 0,
    highest: 100,
    lowerIsBetter: false,
    trend: 'IMPROVING',
    recent: [30, 40],
    ...more,
  };
}

describe('CsHabitAxisService', () => {
  let csHabitAxisService: CsHabitAxisService;

  beforeEach(() => {
    csHabitAxisService = TestBed.inject(CsHabitAxisService);
  });

  it('places every mark on the real scale of the habit', () => {
    const row = csHabitAxisService.rowOf(habit());

    expect(row.marks.map((mark) => [mark.kind, mark.position])).toEqual([
      ['you', 38],
      ['level', 49],
      ['pro', 61],
    ]);
  });

  it('puts the labels of neighbouring marks on opposite sides of the axis', () => {
    const row = csHabitAxisService.rowOf(habit({ you: 71, level: 79, pro: 88 }));

    expect(row.marks.map((mark) => mark.above)).toEqual([false, true, false]);
  });

  it('tells whether the player is behind the own level where less is better', () => {
    expect(csHabitAxisService.rowOf(habit()).behind).toBe(true);
    expect(
      csHabitAxisService.rowOf(habit({ lowerIsBetter: true, you: 9.8, level: 8.1, highest: 20 }))
        .behind,
    ).toBe(true);
    expect(
      csHabitAxisService.rowOf(habit({ lowerIsBetter: true, you: 450, level: 600, highest: 1000 }))
        .behind,
    ).toBe(false);
  });

  it('leaves the pro mark out while there are too few pros', () => {
    const row = csHabitAxisService.rowOf(habit({ pro: null }));

    expect(row.marks.map((mark) => mark.kind)).toEqual(['you', 'level']);
  });

  it('keeps marks beyond the scale at its ends', () => {
    const row = csHabitAxisService.rowOf(
      habit({ habit: 'UTILITY_ON_DEATH', you: 900, highest: 600, level: -5 }),
    );

    expect(row.marks.map((mark) => mark.position)).toEqual([0, 10.17, 100]);
  });
});
