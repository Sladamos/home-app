import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { SPORT_MODULE } from './sport-module';

export const appConfig: ApplicationConfig = {
  providers: [provideRouter(routes), ...provideHomeAppShell(SPORT_MODULE)],
};
