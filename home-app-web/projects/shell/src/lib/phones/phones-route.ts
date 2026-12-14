import { Route } from '@angular/router';

export const PHONES_ROUTE: Route = {
  path: 'phones',
  loadComponent: () => import('./phones-page').then((module) => module.PhonesPage),
};
