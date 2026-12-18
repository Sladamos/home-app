import { ORGANIZER_MODULE } from './organizer-module';

describe('ORGANIZER_MODULE', () => {
  it('describes the organizer the same way the server lists it', () => {
    expect(ORGANIZER_MODULE).toEqual({
      id: 'organizer',
      path: '/organizer',
      icon: 'calendar',
      accent: 'amber',
      names: { pl: 'Organizer', en: 'Organizer' },
    });
  });
});
