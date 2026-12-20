import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { PHONES_ROUTE, SETTINGS_ROUTE } from '@home-app/shell';
import { NoteWritingService } from './organizer/note/note-writing.service';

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
        path: 'notes',
        loadChildren: () =>
          import('./organizer/page/note-page.routes').then((module) => module.NOTE_PAGE_ROUTES),
      },
      {
        path: 'sticky-notes',
        loadComponent: () =>
          import('./organizer/note/sticky-note-page').then((module) => module.StickyNotePage),
        canDeactivate: [() => inject(NoteWritingService).mayLeave()],
      },
      {
        path: 'checklists',
        loadComponent: () =>
          import('./organizer/checklist/checklist-page').then((module) => module.ChecklistPage),
      },
      {
        path: 'checklist-archive',
        loadComponent: () =>
          import('./organizer/checklist/checklist-archive-page').then(
            (module) => module.ChecklistArchivePage,
          ),
      },
      {
        path: 'warranties',
        loadComponent: () =>
          import('./organizer/warranty/warranty-page').then((module) => module.WarrantyPage),
      },
      {
        path: 'equipment',
        loadComponent: () =>
          import('./organizer/equipment/equipment-page').then((module) => module.EquipmentPage),
      },
      SETTINGS_ROUTE,
      PHONES_ROUTE,
    ],
  },
  { path: '**', redirectTo: '' },
];
