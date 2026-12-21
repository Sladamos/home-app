import { ApplicationConfig } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { MODULE_SETTINGS, provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { FLAT_MODULE } from './flat-module';
import { FlatSettings } from './flat/sharing/flat-settings';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes, withComponentInputBinding()),
    ...provideHomeAppShell(FLAT_MODULE),
    { provide: MODULE_SETTINGS, useValue: [FlatSettings] },
  ],
};
