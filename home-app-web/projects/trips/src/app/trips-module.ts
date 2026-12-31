import { HomeAppModule } from '@home-app/shell';

export const TRIPS_MODULE: HomeAppModule = {
  id: 'trips',
  path: '/trips',
  icon: 'map',
  accent: 'coral',
  names: { pl: 'Wycieczki', en: 'Trips' },
};
