import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { ORGANIZER_MODULE } from './organizer-module';

export const appConfig: ApplicationConfig = {
  providers: [provideRouter(routes), ...provideHomeAppShell(ORGANIZER_MODULE)],
};
