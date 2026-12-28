import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { SportTextService } from './sport-text.service';

describe('SportTextService', () => {
  let sportTextService: SportTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    sportTextService = TestBed.inject(SportTextService);
  });

  it('shows a time as minutes or hours', () => {
    expect(sportTextService.clock(1950)).toBe('32:30');
    expect(sportTextService.clock(65)).toBe('1:05');
    expect(sportTextService.clock(3910)).toBe('1:05:10');
    expect(sportTextService.clock(0)).toBe('0:00');
  });

  it.each([
    ['32:30', 1950],
    [' 1:05:10 ', 3910],
    ['45', 2700],
    ['90:00', 5400],
    ['0:59', 59],
  ])('reads the time %s', (text, seconds) => {
    expect(sportTextService.readClock(text)).toBe(seconds);
  });

  it.each(['', '32:60', '1:60:00', '32.30', 'abc', '1:2:3', '-5'])(
    'refuses the time %o',
    (text) => {
      expect(sportTextService.readClock(text)).toBeNull();
    },
  );

  it('reads kilograms with a comma or a dot', () => {
    expect(sportTextService.readKilograms('84,3')).toBe(84300);
    expect(sportTextService.readKilograms('84.35')).toBe(84350);
    expect(sportTextService.readKilograms(' 90 ')).toBe(90000);
  });

  it.each(['', '84,', ',5', '1000', 'kg', '84,3,1'])('refuses the weight %o', (text) => {
    expect(sportTextService.readKilograms(text)).toBeNull();
  });

  it('shows kilograms in the language of the app', () => {
    expect(sportTextService.kilograms(84300)).toBe('84,3');
    expect(sportTextService.kilogramsToType(84350)).toBe('84,35');
    expect(sportTextService.kilometres(1500)).toBe('1,5');
  });
});
