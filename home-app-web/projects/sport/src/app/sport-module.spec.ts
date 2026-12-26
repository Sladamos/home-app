import { SPORT_MODULE } from './sport-module';

describe('SPORT_MODULE', () => {
  it('describes sport the same way the server lists it', () => {
    expect(SPORT_MODULE).toEqual({
      id: 'sport',
      path: '/sport',
      icon: 'pulse',
      accent: 'green',
      names: { pl: 'Sport', en: 'Sport' },
    });
  });
});
