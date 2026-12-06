import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { PhoneScannerService } from './books/scanner/phone-scanner.service';
import { ShelfService } from './books/shelf/shelf.service';
import { PendingChangesService } from './books/settings/pending-changes.service';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'books' },
  {
    path: 'books',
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
        canDeactivate: [() => inject(PhoneScannerService).leave()],
      },
      {
        path: 'statistics',
        loadComponent: () =>
          import('./books/statistics/statistics-page').then((module) => module.StatisticsPage),
        canDeactivate: [() => inject(PendingChangesService).leave()],
      },
      {
        path: 'settings',
        loadComponent: () =>
          import('./books/settings/library-settings-page').then(
            (module) => module.LibrarySettingsPage,
          ),
        canDeactivate: [() => inject(PendingChangesService).leave()],
      },
      {
        path: 'genres',
        loadComponent: () =>
          import('./books/genres/genres-page').then((module) => module.GenresPage),
      },
    ],
  },
  { path: '**', redirectTo: 'books' },
];
