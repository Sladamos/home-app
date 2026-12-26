import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  FinanceAccountView,
  FinanceAssignmentView,
  FinanceBackupSummaryView,
  FinanceExpenseKindView,
  FinanceHighlightedKindsView,
  FinanceMoneyFlowRequest,
  FinanceMonthlyLimitsView,
  FinanceExpenseTemplateView,
  FinanceGoalView,
  FinancePhoneExpenseView,
  FinanceRecurringExpenseView,
  FinanceRecurringIncomeView,
  FinanceOperationView,
  PutFinanceDepositEndRequest,
  PutFinanceOperationRequest,
} from '../../api/finance';
import {
  Account,
  Assignment,
  BackupSummary,
  ExpenseKind,
  ExpenseTemplate,
  HeroKinds,
  MonthlyLimits,
  BookedMonth,
  RecurringExpense,
  RecurringIncome,
  RecurringType,
  WaitingMonth,
  Goal,
  GoalEntry,
  Operation,
  PhoneExpense,
} from './finance-models';

const API = '/api/finance';
const BINARY = { 'Content-Type': 'application/octet-stream' };

export interface FinanceBackupFile {
  readonly name: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class FinanceApiService {
  private readonly httpClient = inject(HttpClient);

  accounts(): Observable<readonly Account[]> {
    return this.httpClient.get<FinanceAccountView[]>(`${API}/accounts`);
  }

  insertAccount({ id, name, icon, type }: Account): Observable<Account> {
    return this.httpClient.put<FinanceAccountView>(`${API}/accounts/${id}`, { name, icon, type });
  }

  updateAccount({ id, ...changes }: Account): Observable<Account> {
    return this.httpClient.patch<FinanceAccountView>(`${API}/accounts/${id}`, changes);
  }

  removeAccount(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/accounts/${id}`);
  }

  saveAccountOrder(accountIds: readonly string[]): Observable<void> {
    return this.httpClient.put<void>(`${API}/accounts/order`, { accountIds });
  }

  endDeposit(depositId: string, ending: PutFinanceDepositEndRequest): Observable<void> {
    return this.httpClient.put<void>(`${API}/accounts/${depositId}/deposit-end`, ending);
  }

  kinds(): Observable<readonly ExpenseKind[]> {
    return this.httpClient.get<FinanceExpenseKindView[]>(`${API}/kinds`);
  }

  insertKind({ id, name, icon, purpose }: ExpenseKind): Observable<ExpenseKind> {
    return this.httpClient.put<FinanceExpenseKindView>(`${API}/kinds/${id}`, {
      name,
      icon,
      purpose,
    });
  }

  updateKind({ id, ...changes }: ExpenseKind): Observable<ExpenseKind> {
    return this.httpClient.patch<FinanceExpenseKindView>(`${API}/kinds/${id}`, changes);
  }

  removeKind(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/kinds/${id}`);
  }

  heroKinds(): Observable<HeroKinds> {
    return this.httpClient.get<FinanceHighlightedKindsView>(`${API}/highlighted-kinds`);
  }

  saveHeroKinds(heroKinds: HeroKinds): Observable<void> {
    return this.httpClient.put<void>(`${API}/highlighted-kinds`, heroKinds);
  }

  operations(): Observable<readonly Operation[]> {
    return this.httpClient
      .get<FinanceOperationView[]>(`${API}/operations`)
      .pipe(map((views) => views.map((view) => this.operationOf(view))));
  }

  insertOperation(operation: Operation): Observable<Operation> {
    return this.httpClient
      .put<FinanceOperationView>(`${API}/operations/${operation.id}`, this.requestOf(operation))
      .pipe(map((view) => this.operationOf(view)));
  }

  updateOperation(operation: Operation): Observable<Operation> {
    return this.httpClient
      .patch<FinanceOperationView>(`${API}/operations/${operation.id}`, this.requestOf(operation))
      .pipe(map((view) => this.operationOf(view)));
  }

  joinOperations(keptId: string, joinedId: string): Observable<Operation> {
    return this.httpClient
      .put<FinanceOperationView>(`${API}/operations/${keptId}/joined-operations/${joinedId}`, {})
      .pipe(map((view) => this.operationOf(view)));
  }

  removeOperation(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/operations/${id}`);
  }

  assignments(): Observable<readonly Assignment[]> {
    return this.httpClient.get<FinanceAssignmentView[]>(`${API}/assignments`);
  }

  saveAssignment({ id, ...assignment }: Assignment): Observable<void> {
    return this.httpClient.put<void>(`${API}/assignments/${id}`, assignment);
  }

  removeAssignment(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/assignments/${id}`);
  }

  monthlyLimits(): Observable<MonthlyLimits> {
    return this.httpClient
      .get<FinanceMonthlyLimitsView>(`${API}/limits`)
      .pipe(map(({ want, kinds }) => ({ want: want ?? null, kinds })));
  }

  saveMonthlyLimits(monthlyLimits: MonthlyLimits): Observable<void> {
    return this.httpClient.put<void>(`${API}/limits`, monthlyLimits);
  }

  recurringExpenses(): Observable<readonly RecurringExpense[]> {
    return this.httpClient.get<FinanceRecurringExpenseView[]>(`${API}/recurring-expenses`);
  }

  saveRecurringExpense({ id, nextDate, ...details }: RecurringExpense): Observable<void> {
    const request = { ...details, resumedFrom: nextDate };
    return this.httpClient.put<void>(`${API}/recurring-expenses/${id}`, request);
  }

  removeRecurringExpense(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/recurring-expenses/${id}`);
  }

  recurringIncomes(): Observable<readonly RecurringIncome[]> {
    return this.httpClient.get<FinanceRecurringIncomeView[]>(`${API}/recurring-incomes`);
  }

  saveRecurringIncome({ id, nextDate, ...details }: RecurringIncome): Observable<void> {
    const request = { ...details, resumedFrom: nextDate };
    return this.httpClient.put<void>(`${API}/recurring-incomes/${id}`, request);
  }

  removeRecurringIncome(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/recurring-incomes/${id}`);
  }

  bookMonth({ type, id, date }: WaitingMonth, bookedMonth: BookedMonth): Observable<void> {
    const month = date.slice(0, 7);
    const address = `${this.recurringAddressOf(type)}/${id}/booked-months/${month}`;
    return this.httpClient.put<void>(address, bookedMonth);
  }

  skipMonth({ type, id, date }: WaitingMonth): Observable<void> {
    const month = date.slice(0, 7);
    const address = `${this.recurringAddressOf(type)}/${id}/skipped-months/${month}`;
    return this.httpClient.put<void>(address, {});
  }

  expenseTemplates(): Observable<readonly ExpenseTemplate[]> {
    return this.httpClient.get<FinanceExpenseTemplateView[]>(`${API}/expense-templates`);
  }

  saveExpenseTemplate({ id, ...details }: ExpenseTemplate): Observable<void> {
    return this.httpClient.put<void>(`${API}/expense-templates/${id}`, details);
  }

  removeExpenseTemplate(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/expense-templates/${id}`);
  }

  phoneExpenses(): Observable<readonly PhoneExpense[]> {
    return this.httpClient.get<FinancePhoneExpenseView[]>(`${API}/phone-expenses`);
  }

  removePhoneExpense(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/phone-expenses/${id}`);
  }

  goals(): Observable<readonly Goal[]> {
    return this.httpClient
      .get<FinanceGoalView[]>(`${API}/goals`)
      .pipe(map((goals) => goals.map((goal) => ({ ...goal, deadline: goal.deadline ?? '' }))));
  }

  saveGoal({ id, name, target, startDate, deadline }: Goal): Observable<void> {
    const request = { name, target, startDate, deadline: deadline || undefined };
    return this.httpClient.put<void>(`${API}/goals/${id}`, request);
  }

  removeGoal(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/goals/${id}`);
  }

  saveGoalEntry(goalId: string, { id, amount, date }: GoalEntry): Observable<void> {
    return this.httpClient.put<void>(`${API}/goals/${goalId}/entries/${id}`, { amount, date });
  }

  removeGoalEntry(goalId: string, id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/goals/${goalId}/entries/${id}`);
  }

  downloadBackup(): Observable<FinanceBackupFile> {
    return this.httpClient.get(`${API}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => ({
        name: this.fileNameOf(response.headers.get('Content-Disposition')),
        content: response.body ?? new Blob(),
      })),
    );
  }

  backupSummary(file: Blob): Observable<BackupSummary> {
    return this.httpClient.post<FinanceBackupSummaryView>(`${API}/backup/summary`, file, {
      headers: BINARY,
    });
  }

  restoreBackup(file: Blob): Observable<void> {
    return this.httpClient.put<void>(`${API}/backup`, file, { headers: BINARY });
  }

  private fileNameOf(contentDisposition: string | null): string {
    const fileName = /filename="?([^";]+)"?/.exec(contentDisposition ?? '');
    return fileName?.[1] ?? 'finance-backup.json';
  }

  private requestOf(operation: Operation): PutFinanceOperationRequest {
    const { date, title, description } = operation;
    return { date, title, description, flow: this.flowOf(operation) };
  }

  private flowOf(operation: Operation): FinanceMoneyFlowRequest {
    const { type, amount, source, purpose, shop } = operation;
    const fromAccountId = operation.fromId ?? undefined;
    const toAccountId = operation.toId ?? undefined;
    const debtId = operation.debtId ?? undefined;
    const expenseId = operation.expenseId ?? undefined;
    const { person } = operation;
    const dueDate = operation.dueDate || undefined;
    switch (type) {
      case 'INCOME':
        return { type, amount, toAccountId, source, purpose };
      case 'TRANSFER':
        return { type, amount, fromAccountId, toAccountId };
      case 'LENT':
        return { type, amount, fromAccountId, person, dueDate };
      case 'BORROWED':
        return operation.parts.length > 0
          ? {
              type,
              amount,
              person,
              dueDate,
              shop,
              markers: [...operation.markers],
              parts: [...operation.parts],
            }
          : { type, amount, toAccountId, person, dueDate };
      case 'RETURNED':
        return { type, amount, toAccountId, debtId };
      case 'PAID_BACK':
        return { type, amount, fromAccountId, debtId };
      case 'REFUND':
        return { type, amount, toAccountId, shop, parts: [...operation.parts], expenseId };
      case 'EXPENSE':
        return {
          type,
          amount,
          fromAccountId,
          shop,
          markers: [...operation.markers],
          parts: [...operation.parts],
          debtId,
        };
    }
  }

  private operationOf({ id, date, title, description, flow }: FinanceOperationView): Operation {
    return {
      id,
      date,
      title,
      description,
      type: flow.type,
      amount: flow.amount,
      fromId: flow.fromAccountId ?? null,
      toId: flow.toAccountId ?? null,
      purpose: flow.purpose ?? 'UNKNOWN',
      source: flow.source ?? 'OTHER',
      shop: flow.shop ?? '',
      markers: flow.markers,
      parts: flow.parts,
      person: flow.person ?? '',
      dueDate: flow.dueDate ?? '',
      debtId: flow.debtId ?? null,
      expenseId: flow.expenseId ?? null,
    };
  }

  linkedPicture(link: string): Observable<Blob> {
    return this.httpClient.get(`${API}/linked-pictures`, {
      params: { link },
      responseType: 'blob',
    });
  }

  private recurringAddressOf(type: RecurringType): string {
    return type === 'INCOME' ? `${API}/recurring-incomes` : `${API}/recurring-expenses`;
  }
}
