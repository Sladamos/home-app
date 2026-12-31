import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { TripsTextService } from './trips-text.service';

describe('TripsTextService', () => {
  let service: TripsTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    service = TestBed.inject(TripsTextService);
  });

  it('says someday for a trip without dates', () => {
    expect(service.when(undefined, undefined)).toBe('Kiedyś');
  });

  it('writes a trip of a few days with its length', () => {
    expect(service.when('2027-05-01', '2027-05-03')).toBe('1 maja – 3 maja 2027 · 3 dni');
    expect(service.when('2027-12-30', '2028-01-02')).toBe(
      '30 grudnia 2027 – 2 stycznia 2028 · 4 dni',
    );
  });

  it('writes whole złoty without grosze', () => {
    expect(service.zloty(84_000)).toBe('840 zł');
    expect(service.zloty(1_550)).toBe('15,50 zł');
  });

  it('reads typed amounts in both ways of writing them', () => {
    expect(service.typedHundredths('12')).toBe(1200);
    expect(service.typedHundredths('12,5')).toBe(1250);
    expect(service.typedHundredths(' 1 200.05 ')).toBe(120_005);
    expect(service.typedHundredths('12,345')).toBeNull();
    expect(service.typedHundredths('abc')).toBeNull();
  });

  it('turns hundredths back into text to edit', () => {
    expect(service.hundredthsToType(120_000)).toBe('1200');
    expect(service.hundredthsToType(1_250)).toBe('12,50');
    expect(service.hundredthsToType(undefined)).toBe('');
  });
});
