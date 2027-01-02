import { Injectable } from '@angular/core';
import { CsHabit } from '../data/games-models';

export type CsHabitMarkKind = 'you' | 'level' | 'pro';

export interface CsHabitMark {
  readonly kind: CsHabitMarkKind;
  readonly value: number;
  readonly position: number;
  readonly above: boolean;
}

export interface CsHabitRow {
  readonly habit: CsHabit;
  readonly behind: boolean;
  readonly marks: readonly CsHabitMark[];
}

const PERCENT = 100;
const KEPT_DIGITS = 100;

@Injectable({ providedIn: 'root' })
export class CsHabitAxisService {
  rowOf(habit: CsHabit): CsHabitRow {
    const values: { kind: CsHabitMarkKind; value: number }[] = [
      { kind: 'you', value: habit.you },
      { kind: 'level', value: habit.level },
    ];
    if (habit.pro !== null) {
      values.push({ kind: 'pro', value: habit.pro });
    }
    const marks = values
      .map((mark) => ({ ...mark, position: this.positionOf(habit, mark.value) }))
      .sort((first, second) => first.position - second.position)
      .map((mark, index) => ({ ...mark, above: index % 2 === 1 }));
    const behind = habit.lowerIsBetter ? habit.you > habit.level : habit.you < habit.level;
    return { habit, behind, marks };
  }

  private positionOf(habit: CsHabit, value: number): number {
    const share = ((value - habit.lowest) / (habit.highest - habit.lowest)) * PERCENT;
    const inside = Math.max(0, Math.min(PERCENT, share));
    return Math.round(inside * KEPT_DIGITS) / KEPT_DIGITS;
  }
}
