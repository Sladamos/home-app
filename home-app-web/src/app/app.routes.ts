import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { ShelfService } from './books/shelf/shelf.service';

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
        path: 'genres',
        loadComponent: () =>
          import('./books/genres/genres-page').then((module) => module.GenresPage),
      },
    ],
  },
  { path: '**', redirectTo: 'books' },
];
