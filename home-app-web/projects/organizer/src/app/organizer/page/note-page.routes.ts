import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { StylesheetService } from '../shared/stylesheet.service';
import { NotePageWritingService } from './note-page-writing.service';
import { NotePagesPage } from './note-pages-page';

export const NOTE_PAGE_ROUTES: Routes = [
  {
    path: '',
    component: NotePagesPage,
    resolve: { styles: () => inject(StylesheetService).load('note-pages.css') },
    canDeactivate: [() => inject(NotePageWritingService).mayLeave()],
    runGuardsAndResolvers: 'pathParamsOrQueryParamsChange',
  },
];
