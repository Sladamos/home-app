import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./trips/trips-layout').then((module) => module.TripsLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'planned' },
      {
        path: 'planned',
        data: { status: 'PLANNED' },
        loadComponent: () => import('./trips/list/trips-page').then((module) => module.TripsPage),
      },
      {
        path: 'ideas',
        data: { status: 'IDEA' },
        loadComponent: () => import('./trips/list/trips-page').then((module) => module.TripsPage),
      },
      {
        path: 'past',
        data: { status: 'PAST' },
        loadComponent: () => import('./trips/list/trips-page').then((module) => module.TripsPage),
      },
      {
        path: 'trip/:id',
        loadComponent: () => import('./trips/trip/trip-page').then((module) => module.TripPage),
      },
      {
        path: 'trash',
        loadComponent: () => import('./trips/trash/trash-page').then((module) => module.TrashPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
