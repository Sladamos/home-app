import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { TRIPS_MODULE } from './trips-module';

export const appConfig: ApplicationConfig = {
  providers: [provideRouter(routes), ...provideHomeAppShell(TRIPS_MODULE)],
};
