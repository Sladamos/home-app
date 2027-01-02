import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./sport/sport-layout').then((module) => module.SportLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      {
        path: 'overview',
        loadComponent: () =>
          import('./sport/overview/overview-page').then((module) => module.OverviewPage),
      },
      {
        path: 'swimming',
        loadComponent: () => import('./sport/swim/swim-page').then((module) => module.SwimPage),
      },
      {
        path: 'mountains',
        data: { trailKind: 'HIKE' },
        loadComponent: () => import('./sport/trail/trail-page').then((module) => module.TrailPage),
      },
      {
        path: 'bike',
        data: { trailKind: 'RIDE' },
        loadComponent: () => import('./sport/trail/trail-page').then((module) => module.TrailPage),
      },
      {
        path: 'plan',
        loadComponent: () => import('./sport/gym/plan-page').then((module) => module.PlanPage),
      },
      {
        path: 'workouts',
        loadComponent: () =>
          import('./sport/gym/workouts-page').then((module) => module.WorkoutsPage),
      },
      {
        path: 'exercises',
        loadComponent: () =>
          import('./sport/gym/exercises-page').then((module) => module.ExercisesPage),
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
        path: 'chess',
        loadComponent: () => import('./sport/chess/chess-page').then((module) => module.ChessPage),
      },
      {
        path: 'openings',
        loadComponent: () =>
          import('./sport/chess/openings-page').then((module) => module.OpeningsPage),
      },
      {
        path: 'cs',
        loadComponent: () => import('./sport/games/cs-page').then((module) => module.CsPage),
      },
      {
        path: 'lol',
        loadComponent: () => import('./sport/games/lol-page').then((module) => module.LolPage),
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
