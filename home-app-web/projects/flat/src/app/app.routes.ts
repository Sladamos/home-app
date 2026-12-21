import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';
import type { FlatPage } from './flat/flat/flat-page';
import type { PlanPage } from './flat/plan/plan-page';

const visitsPage = () => import('./flat/visits/visits-page').then((module) => module.VisitsPage);
const planPage = () => import('./flat/plan/plan-page').then((module) => module.PlanPage);
const mayLeave = (page: FlatPage | PlanPage) => page.mayLeave();

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./flat/flat-layout').then((module) => module.FlatLayout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./flat/list/flats-page').then((module) => module.FlatsPage),
      },
      {
        path: 'flats/:id',
        loadComponent: () => import('./flat/flat/flat-page').then((module) => module.FlatPage),
        canDeactivate: [mayLeave],
      },
      {
        path: 'compare',
        loadComponent: () =>
          import('./flat/compare/compare-page').then((module) => module.ComparePage),
      },
      {
        path: 'requirements',
        loadComponent: () =>
          import('./flat/requirements/requirements-page').then((module) => module.RequirementsPage),
      },
      { path: 'visits', pathMatch: 'full', loadComponent: visitsPage },
      { path: 'visits/:id', loadComponent: visitsPage },
      {
        path: 'plan',
        pathMatch: 'full',
        loadComponent: planPage,
        canDeactivate: [mayLeave],
      },
      { path: 'plan/:id', loadComponent: planPage, canDeactivate: [mayLeave] },
      {
        path: 'purchase',
        loadComponent: () =>
          import('./flat/purchase/purchase-page').then((module) => module.PurchasePage),
      },
      {
        path: 'trash',
        loadComponent: () => import('./flat/trash/trash-page').then((module) => module.TrashPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
