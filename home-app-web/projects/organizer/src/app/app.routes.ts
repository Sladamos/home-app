import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./organizer/organizer-layout').then((module) => module.OrganizerLayout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./organizer/calendar/calendar-page').then((module) => module.CalendarPage),
      },
      {
        path: 'to-check',
        loadComponent: () =>
          import('./organizer/phone/phone-tasks-page').then((module) => module.PhoneTasksPage),
      },
      {
        path: 'history',
        loadComponent: () =>
          import('./organizer/history/history-page').then((module) => module.HistoryPage),
      },
      {
        path: 'trash',
        loadComponent: () =>
          import('./organizer/trash/trash-page').then((module) => module.TrashPage),
      },
      {
        path: 'warranties',
        loadComponent: () =>
          import('./organizer/warranty/warranty-page').then((module) => module.WarrantyPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
