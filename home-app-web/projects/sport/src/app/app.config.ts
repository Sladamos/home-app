import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { MODULE_SETTINGS, provideHomeAppShell } from '@home-app/shell';
import { routes } from './app.routes';
import { ChessSettings } from './sport/chess/chess-settings';
import { GamesSettings } from './sport/games/games-settings';
import { SPORT_MODULE } from './sport-module';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    ...provideHomeAppShell(SPORT_MODULE),
    { provide: MODULE_SETTINGS, useValue: [ChessSettings, GamesSettings] },
  ],
};
