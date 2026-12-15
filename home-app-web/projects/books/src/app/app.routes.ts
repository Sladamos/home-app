import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';
import { ShelfService } from './books/shelf/shelf.service';
import { PendingChangesService } from './books/shared/pending-changes.service';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./books/books-layout').then((module) => module.BooksLayout),
    children: [
      {
        path: '',
        loadComponent: () => import('./books/shelf/shelf-page').then((module) => module.ShelfPage),
        canDeactivate: [() => inject(ShelfService).leaveSeries()],
      },
      {
        path: 'trash',
        loadComponent: () => import('./books/trash/trash-page').then((module) => module.TrashPage),
      },
      {
        path: 'scanner',
        loadComponent: () =>
          import('./books/scanner/scanner-page').then((module) => module.ScannerPage),
      },
      {
        path: 'statistics',
        loadComponent: () =>
          import('./books/statistics/statistics-page').then((module) => module.StatisticsPage),
        canDeactivate: [() => inject(PendingChangesService).leave()],
      },
      {
        path: 'complete',
        loadComponent: () =>
          import('./books/complete/complete-data-page').then((module) => module.CompleteDataPage),
      },
      {
        path: 'genres',
        loadComponent: () =>
          import('./books/genres/genres-page').then((module) => module.GenresPage),
      },
      {
        path: 'publishers',
        loadComponent: () =>
          import('./books/publishers/publishers-page').then((module) => module.PublishersPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
