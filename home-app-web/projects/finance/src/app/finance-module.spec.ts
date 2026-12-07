import { FINANCE_MODULE } from './finance-module';

describe('FINANCE_MODULE', () => {
  it('describes finance the same way the server lists it', () => {
    expect(FINANCE_MODULE).toEqual({
      id: 'finance',
      path: '/finance',
      icon: 'dollar',
      accent: 'teal',
      names: { pl: 'Finanse', en: 'Finance' },
    });
  });
});
