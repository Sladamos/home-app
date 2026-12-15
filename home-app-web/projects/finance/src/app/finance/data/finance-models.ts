export interface Assignment {
  readonly id: string;
  readonly accountId: string;
  readonly purpose: ExpensePurpose;
  readonly amount: number;
  readonly date: string;
}

export interface KindLimit {
  readonly kindId: string;
  readonly amount: number;
}

export interface MonthlyLimits {
  readonly want: number | null;
  readonly kinds: readonly KindLimit[];
}

export interface RecurringExpense {
  readonly id: string;
  readonly title: string;
  readonly amount: number;
  readonly accountId: string;
  readonly kindId: string;
  readonly purpose: ExpensePurpose;
  readonly startDate: string;
  readonly dayOfMonth: number;
  readonly nextDate: string;
}

export interface RecurringIncome {
  readonly id: string;
  readonly title: string;
  readonly amount: number;
  readonly accountId: string;
  readonly source: IncomeSource;
  readonly startDate: string;
  readonly dayOfMonth: number;
  readonly nextDate: string;
  readonly steps: readonly IncomeStep[];
}

export type IncomeStepType = 'TRANSFER' | 'ASSIGNMENT';

export const INCOME_STEP_TYPES: readonly IncomeStepType[] = ['TRANSFER', 'ASSIGNMENT'];

export interface IncomeStep {
  readonly type: IncomeStepType;
  readonly amount: number;
  readonly accountId?: string;
  readonly purpose?: ExpensePurpose;
}

export type RecurringType = 'EXPENSE' | 'INCOME';

export interface WaitingMonth {
  readonly type: RecurringType;
  readonly id: string;
  readonly title: string;
  readonly amount: number;
  readonly accountId: string;
  readonly date: string;
}

export interface BookedMonth {
  readonly date: string;
  readonly amount: number;
  readonly steps?: readonly IncomeStep[];
}

export interface ExpenseTemplate {
  readonly id: string;
  readonly title: string;
  readonly shop: string;
  readonly amount: number;
  readonly accountId: string;
  readonly kindId: string;
  readonly purpose: ExpensePurpose;
}

export interface PhoneExpense {
  readonly id: string;
  readonly text: string;
  readonly writtenOn: string;
}

export interface GoalEntry {
  readonly id: string;
  readonly amount: number;
  readonly date: string;
}

export interface Goal {
  readonly id: string;
  readonly name: string;
  readonly target: number;
  readonly startDate: string;
  readonly deadline: string;
  readonly entries: readonly GoalEntry[];
}

export interface BackupSummary {
  readonly createdAt: string;
  readonly operations: number;
}

export type LoanType = 'LENT' | 'BORROWED';
export type DebtRole = LoanType | 'RETURNED' | 'PAID_BACK';
export type OperationType = 'EXPENSE' | 'INCOME' | 'TRANSFER' | 'REFUND' | DebtRole;
export type AccountType = 'CASH' | 'CURRENT' | 'SAVINGS' | 'DEPOSIT' | 'INVESTMENT';
export type ExpensePurpose = 'MUST' | 'WANT';
export type Purpose = ExpensePurpose | 'UNKNOWN';
export type IncomeSource = 'SALARY' | 'INTEREST' | 'GIFT' | 'SALE' | 'OTHER';
export type HeroKindsMode = 'BIGGEST' | 'EXCEPT' | 'CHOSEN';
export type ExpenseMarker = 'UNEXPECTED' | 'BIG';

export const LOAN_TYPES: readonly LoanType[] = ['LENT', 'BORROWED'];
export const DEBT_ROLES: readonly DebtRole[] = [...LOAN_TYPES, 'RETURNED', 'PAID_BACK'];
export const OPERATION_TYPES: readonly OperationType[] = [
  'EXPENSE',
  'INCOME',
  'TRANSFER',
  'REFUND',
  ...DEBT_ROLES,
];
export const ACCOUNT_TYPES: readonly AccountType[] = [
  'CURRENT',
  'SAVINGS',
  'DEPOSIT',
  'INVESTMENT',
];
export const EXPENSE_PURPOSES: readonly ExpensePurpose[] = ['MUST', 'WANT'];
export const PURPOSES: readonly Purpose[] = ['MUST', 'WANT', 'UNKNOWN'];
export const INCOME_SOURCES: readonly IncomeSource[] = [
  'SALARY',
  'INTEREST',
  'GIFT',
  'SALE',
  'OTHER',
];
export const HERO_KINDS_MODES: readonly HeroKindsMode[] = ['BIGGEST', 'EXCEPT', 'CHOSEN'];
export const MAX_HERO_KINDS = 3;
export const EXPENSE_MARKERS: readonly ExpenseMarker[] = ['UNEXPECTED', 'BIG'];
export const EVERYDAY_ACCOUNT_TYPES: readonly AccountType[] = ['CASH', 'CURRENT'];

export interface Account {
  readonly id: string;
  readonly name: string;
  readonly icon: string;
  readonly type: AccountType;
  readonly archived: boolean;
}

export interface ExpenseKind {
  readonly id: string;
  readonly name: string;
  readonly icon: string;
  readonly purpose: ExpensePurpose;
  readonly archived: boolean;
}

export interface HeroKinds {
  readonly mode: HeroKindsMode;
  readonly kindIds: readonly string[];
}

export interface ExpensePart {
  readonly kindId: string;
  readonly name: string;
  readonly purpose: ExpensePurpose;
  readonly amount: number;
}

export interface Operation {
  readonly id: string;
  readonly type: OperationType;
  readonly date: string;
  readonly title: string;
  readonly description: string;
  readonly amount: number;
  readonly fromId: string | null;
  readonly toId: string | null;
  readonly purpose: Purpose;
  readonly source: IncomeSource;
  readonly shop: string;
  readonly markers: readonly ExpenseMarker[];
  readonly parts: readonly ExpensePart[];
  readonly person: string;
  readonly dueDate: string;
  readonly debtId: string | null;
  readonly expenseId: string | null;
}
