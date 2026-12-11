import { Routes } from '@angular/router';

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
    ],
  },
  { path: '**', redirectTo: '' },
];
