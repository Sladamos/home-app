import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { BOOKS_MODULE } from './books-module';

export const appConfig: ApplicationConfig = {
  providers: [provideRouter(routes), ...provideHomeAppShell(BOOKS_MODULE, [BOOKS_MODULE])],
};
