import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { CsHabit, CsHabits } from '../data/games-models';
import { CsHabitAxisService, CsHabitRow } from './cs-habit-axis.service';
import { CsHabitDialog } from './cs-habit-dialog';
import { CsHabitFormatService } from './cs-habit-format.service';

@Component({
  selector: 'app-cs-habits',
  imports: [CsHabitDialog, TranslocoDirective],
  template: `
    <section class="table-card cs-habits" data-testid="cs-habits" *transloco="let t">
      <div class="games-card-head">
        <h3>{{ t('sport.games.cs.habits.heading') }}</h3>
        <span class="hint">{{ t('sport.games.cs.habits.weakest') }}</span>
      </div>
      @for (row of rows(); track row.habit.habit; let index = $index) {
        <div class="habit" data-testid="cs-habit">
          <span class="habit-number">{{ index + 1 }}</span>
          <div class="habit-name">
            <b>{{ t('sport.games.cs.habits.' + row.habit.habit + '.name') }}</b>
            <span class="hint">{{ t('sport.games.cs.habits.' + row.habit.habit + '.desc') }}</span>
          </div>
          <div class="habit-axis">
            <span class="axis-end start">{{ end(row.habit, row.habit.lowest) }}</span>
            <div class="axis-track"></div>
            @for (mark of row.marks; track mark.kind) {
              <span
                [class]="'axis-mark ' + mark.kind + (row.behind ? ' behind' : ' ahead')"
                [style.left.%]="mark.position"
              ></span>
              <span
                [class]="
                  'axis-label ' +
                  mark.kind +
                  (mark.above ? ' above' : ' below') +
                  (row.behind ? ' behind' : ' ahead')
                "
                [style.left.%]="mark.position"
                [attr.data-testid]="'cs-habit-' + mark.kind"
                >{{ t('sport.games.cs.habits.' + mark.kind)
                }}<b>{{ value(row.habit, mark.value) }}</b></span
              >
            }
            <span class="axis-end finish">{{ end(row.habit, row.habit.highest) }}</span>
          </div>
          <div class="habit-side">
            @if (row.habit.trend !== 'UNKNOWN') {
              <span
                class="habit-trend"
                [class]="
                  row.habit.trend === 'IMPROVING'
                    ? 'up'
                    : row.habit.trend === 'WORSENING'
                      ? 'down'
                      : ''
                "
                data-testid="cs-habit-trend"
                >{{ t('sport.games.cs.habits.trend.' + row.habit.trend) }}
                <span class="hint">{{ t('sport.games.cs.habits.inMonth') }}</span></span
              >
            }
            <button
              type="button"
              class="btn small"
              data-testid="cs-habit-practise"
              (click)="opened.set(row.habit)"
            >
              {{ t('sport.games.cs.habits.practise') }}
            </button>
          </div>
        </div>
      }
      @if (habits().strengths.length) {
        <div class="habit-strengths">
          <span class="hint">{{ t('sport.games.cs.habits.strong') }}</span>
          @for (strength of habits().strengths; track strength.habit) {
            <span class="pill ok" data-testid="cs-habit-strength">{{
              t('sport.games.cs.habits.strength', {
                name: t('sport.games.cs.habits.' + strength.habit + '.name'),
                value: value(strength, strength.you),
              })
            }}</span>
          }
        </div>
      }
    </section>
    @if (opened(); as habit) {
      <app-cs-habit-dialog
        [habit]="habit"
        [proPlayers]="habits().proPlayers"
        (closed)="opened.set(null)"
      />
    }
  `,
  styles: `
    .habit {
      display: grid;
      grid-template-columns: 32px minmax(180px, 220px) minmax(280px, 660px) 1fr;
      align-items: center;
      gap: 12px;
      padding: 14px 0;
      border-top: 1px solid var(--line);
    }
    .habit:first-of-type {
      border-top: 0;
    }
    .habit-number {
      display: grid;
      place-items: center;
      width: 26px;
      height: 26px;
      border-radius: 50%;
      font-weight: 700;
      font-size: 0.85rem;
      color: var(--danger);
      background: color-mix(in srgb, var(--danger) 22%, transparent);
    }
    .habit-name {
      display: flex;
      flex-direction: column;
      gap: 2px;
      min-width: 0;
    }
    .habit-axis {
      position: relative;
      height: 96px;
      margin: 0 28px 0 32px;
    }
    .axis-track {
      position: absolute;
      left: 0;
      right: 0;
      top: 46px;
      height: 4px;
      border-radius: 3px;
      background: var(--line);
    }
    .axis-end {
      position: absolute;
      top: 41px;
      font-size: 0.7rem;
      color: var(--muted);
      white-space: nowrap;
    }
    .axis-end.start {
      right: 100%;
      margin-right: 10px;
    }
    .axis-end.finish {
      left: 100%;
      margin-left: 10px;
    }
    .axis-mark {
      position: absolute;
      transform: translateX(-50%);
    }
    .axis-mark.level,
    .axis-mark.pro {
      top: 36px;
      width: 3px;
      height: 24px;
      border-radius: 2px;
    }
    .axis-mark.level {
      background: var(--habit-level);
    }
    .axis-mark.pro {
      background: var(--habit-pro);
    }
    .axis-mark.you {
      top: 40px;
      width: 16px;
      height: 16px;
      border-radius: 50%;
      box-shadow: 0 0 0 3px var(--surface);
    }
    .axis-mark.you.behind {
      background: var(--danger);
    }
    .axis-mark.you.ahead {
      background: var(--ok);
    }
    .axis-label {
      position: absolute;
      transform: translateX(-50%);
      display: flex;
      flex-direction: column;
      align-items: center;
      font-size: 0.7rem;
      line-height: 1.15;
      white-space: nowrap;
      color: var(--muted);
    }
    .axis-label b {
      font-size: 0.86rem;
      color: var(--text);
    }
    .axis-label.above {
      bottom: 64px;
    }
    .axis-label.below {
      top: 64px;
    }
    .axis-label.pro,
    .axis-label.pro b {
      color: var(--habit-pro);
    }
    .axis-label.you.behind,
    .axis-label.you.behind b {
      color: var(--danger);
    }
    .axis-label.you.ahead,
    .axis-label.you.ahead b {
      color: var(--ok);
    }
    .habit-side {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 8px;
    }
    .habit-trend {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      font-weight: 600;
      white-space: nowrap;
    }
    .habit-strengths {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
      margin-top: 14px;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CsHabitsCard {
  private readonly csHabitFormatService = inject(CsHabitFormatService);
  private readonly csHabitAxisService = inject(CsHabitAxisService);

  readonly habits = input.required<CsHabits>();
  protected readonly opened = signal<CsHabit | null>(null);

  protected readonly rows = computed<readonly CsHabitRow[]>(() =>
    this.habits().weaknesses.map((habit) => this.csHabitAxisService.rowOf(habit)),
  );

  protected end(habit: CsHabit, value: number): string {
    return this.csHabitFormatService.endOf(habit.habit, value);
  }

  protected value(habit: CsHabit, value: number): string {
    return this.csHabitFormatService.valueOf(habit.habit, value);
  }
}
