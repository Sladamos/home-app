import { FLAT_MODULE } from './flat-module';

describe('FLAT_MODULE', () => {
  it('describes the module the same way the server lists it', () => {
    expect(FLAT_MODULE).toEqual({
      id: 'flat',
      path: '/flat',
      icon: 'home',
      accent: 'blue',
      names: { pl: 'Mieszkanie', en: 'Flat' },
    });
  });
});
