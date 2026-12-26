import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./sport/sport-layout').then((module) => module.SportLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'swimming' },
      {
        path: 'swimming',
        loadComponent: () => import('./sport/swim/swim-page').then((module) => module.SwimPage),
      },
      {
        path: 'weight',
        loadComponent: () =>
          import('./sport/health/weight-page').then((module) => module.WeightPage),
      },
      {
        path: 'blood-pressure',
        loadComponent: () =>
          import('./sport/health/blood-pressure-page').then((module) => module.BloodPressurePage),
      },
      {
        path: 'trash',
        loadComponent: () => import('./sport/trash/trash-page').then((module) => module.TrashPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
