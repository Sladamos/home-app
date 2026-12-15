import { Injectable, computed, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { Observable, concat, forkJoin } from 'rxjs';
import { last, map, switchMap } from 'rxjs/operators';
import { FinanceApiService } from './finance-api.service';
import {
  ExpenseTemplate,
  Goal,
  GoalEntry,
  RecurringExpense,
  RecurringIncome,
  WaitingMonth,
} from './finance-models';

@Injectable({ providedIn: 'root' })
export class FinancePlanService {
  private readonly financeApiService = inject(FinanceApiService);
  private readonly clockService = inject(ClockService);
  private readonly storedRecurringExpenses = signal<readonly RecurringExpense[]>([]);
  private readonly storedRecurringIncomes = signal<readonly RecurringIncome[]>([]);
  private readonly storedGoals = signal<readonly Goal[]>([]);
  private readonly storedExpenseTemplates = signal<readonly ExpenseTemplate[]>([]);

  readonly recurringExpenses = this.storedRecurringExpenses.asReadonly();
  readonly recurringIncomes = this.storedRecurringIncomes.asReadonly();
  readonly waitingMonths = computed(() => {
    const today = this.clockService.today();
    const expenses = this.recurringExpenses().map(
      ({ id, title, amount, accountId, nextDate }): WaitingMonth => ({
        type: 'EXPENSE',
        id,
        title,
        amount,
        accountId,
        date: nextDate,
      }),
    );
    const incomes = this.recurringIncomes().map(
      ({ id, title, amount, accountId, nextDate }): WaitingMonth => ({
        type: 'INCOME',
        id,
        title,
        amount,
        accountId,
        date: nextDate,
      }),
    );
    return [...incomes, ...expenses]
      .filter((waiting) => waiting.date <= today)
      .sort((first, second) => first.date.localeCompare(second.date));
  });
  readonly goals = this.storedGoals.asReadonly();
  readonly expenseTemplates = this.storedExpenseTemplates.asReadonly();

  refresh(): Observable<void> {
    return forkJoin({
      recurringExpenses: this.financeApiService.recurringExpenses(),
      recurringIncomes: this.financeApiService.recurringIncomes(),
      goals: this.financeApiService.goals(),
      expenseTemplates: this.financeApiService.expenseTemplates(),
    }).pipe(
      map(({ recurringExpenses, recurringIncomes, goals, expenseTemplates }) => {
        this.storedRecurringExpenses.set(recurringExpenses);
        this.storedRecurringIncomes.set(recurringIncomes);
        this.storedGoals.set(goals);
        this.storedExpenseTemplates.set(expenseTemplates);
      }),
    );
  }

  recurringExpenseOf(id: string | null): RecurringExpense | undefined {
    return this.recurringExpenses().find((recurringExpense) => recurringExpense.id === id);
  }

  removeRecurringExpense(id: string): Observable<void> {
    const removing = this.financeApiService.removeRecurringExpense(id);
    return this.refreshedAfter(removing);
  }

  recurringIncomeOf(id: string | null): RecurringIncome | undefined {
    return this.recurringIncomes().find((recurringIncome) => recurringIncome.id === id);
  }

  removeRecurringIncome(id: string): Observable<void> {
    const removing = this.financeApiService.removeRecurringIncome(id);
    return this.refreshedAfter(removing);
  }

  waitingMonthOf(id: string | null): WaitingMonth | undefined {
    return this.waitingMonths().find((waiting) => waiting.id === id);
  }

  expenseTemplateOf(id: string | null): ExpenseTemplate | undefined {
    return this.expenseTemplates().find((template) => template.id === id);
  }

  saveExpenseTemplate(template: ExpenseTemplate): Observable<void> {
    const saving = this.financeApiService.saveExpenseTemplate(template);
    return this.refreshedAfter(saving);
  }

  removeExpenseTemplate(id: string): Observable<void> {
    const removing = this.financeApiService.removeExpenseTemplate(id);
    return this.refreshedAfter(removing);
  }

  goalOf(id: string | null): Goal | undefined {
    return this.goals().find((goal) => goal.id === id);
  }

  saveGoal(goal: Goal): Observable<void> {
    const saving = this.financeApiService.saveGoal(goal);
    return this.refreshedAfter(saving);
  }

  removeGoal(id: string): Observable<void> {
    const removing = this.financeApiService.removeGoal(id);
    return this.refreshedAfter(removing);
  }

  bringBackGoal(goal: Goal): Observable<void> {
    const saving = this.financeApiService.saveGoal(goal);
    const entries = goal.entries.map((entry) =>
      this.financeApiService.saveGoalEntry(goal.id, entry),
    );
    return this.refreshedAfter(concat(saving, ...entries).pipe(last()));
  }

  saveGoalEntry(goalId: string, entry: GoalEntry): Observable<void> {
    const saving = this.financeApiService.saveGoalEntry(goalId, entry);
    return this.refreshedAfter(saving);
  }

  removeGoalEntry(goalId: string, entryId: string): Observable<void> {
    const removing = this.financeApiService.removeGoalEntry(goalId, entryId);
    return this.refreshedAfter(removing);
  }

  private refreshedAfter(change: Observable<void>): Observable<void> {
    return change.pipe(switchMap(() => this.refresh()));
  }
}
