import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { FINANCE_MODULE } from './finance-module';

export const appConfig: ApplicationConfig = {
  providers: [provideRouter(routes), ...provideHomeAppShell(FINANCE_MODULE)],
};
