import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./finance-page').then((module) => module.FinancePage),
  },
  { path: '**', redirectTo: '' },
];
