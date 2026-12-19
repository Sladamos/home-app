import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { MODULE_SETTINGS, provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { ORGANIZER_MODULE } from './organizer-module';
import { ReminderSettingsBox } from './organizer/settings/reminder-settings-box';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    ...provideHomeAppShell(ORGANIZER_MODULE),
    { provide: MODULE_SETTINGS, useValue: [ReminderSettingsBox] },
  ],
};
