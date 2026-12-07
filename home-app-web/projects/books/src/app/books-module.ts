import { HomeAppModule } from '@home-app/shell';

export const BOOKS_MODULE: HomeAppModule = {
  id: 'books',
  path: '/books',
  icon: 'book',
  accent: 'violet',
  names: { pl: 'Biblioteka', en: 'Library' },
};
