import { Route } from '@angular/router';

export const SETTINGS_ROUTE: Route = {
  path: 'settings',
  loadComponent: () => import('./settings-page').then((module) => module.SettingsPage),
};
