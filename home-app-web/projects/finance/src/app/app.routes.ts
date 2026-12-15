import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./finance/finance-layout').then((module) => module.FinanceLayout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./finance/operations/operations-page').then((module) => module.OperationsPage),
      },
      {
        path: 'to-check',
        loadComponent: () =>
          import('./finance/phone/phone-expenses-page').then((module) => module.PhoneExpensesPage),
      },
      {
        path: 'debts',
        loadComponent: () =>
          import('./finance/debts/debts-page').then((module) => module.DebtsPage),
      },
      {
        path: 'recurring',
        loadComponent: () =>
          import('./finance/recurring/recurring-operations-page').then(
            (module) => module.RecurringOperationsPage,
          ),
      },
      {
        path: 'templates',
        loadComponent: () =>
          import('./finance/templates/expense-templates-page').then(
            (module) => module.ExpenseTemplatesPage,
          ),
      },
      {
        path: 'goals',
        loadComponent: () =>
          import('./finance/goals/goals-page').then((module) => module.GoalsPage),
      },
      {
        path: 'purchases',
        loadComponent: () =>
          import('./finance/purchases/purchases-page').then((module) => module.PurchasesPage),
      },
      {
        path: 'summary',
        loadComponent: () =>
          import('./finance/summary/summary-page').then((module) => module.SummaryPage),
      },
      {
        path: 'accounts',
        loadComponent: () =>
          import('./finance/accounts/accounts-page').then((module) => module.AccountsPage),
      },
      {
        path: 'kinds',
        loadComponent: () =>
          import('./finance/kinds/kinds-page').then((module) => module.KindsPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
