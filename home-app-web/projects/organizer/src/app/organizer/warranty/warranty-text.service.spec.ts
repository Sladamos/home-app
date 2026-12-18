import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { warrantyOf } from './warranty-testing';
import { WarrantyTextService } from './warranty-text.service';

describe('WarrantyTextService', () => {
  let warrantyTextService: WarrantyTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ClockService, useValue: { today: () => '2026-12-18' } },
      ],
    });
    warrantyTextService = TestBed.inject(WarrantyTextService);
  });

  it.each([
    ['2026-12-18', 'kończy się dziś'],
    ['2026-12-19', 'kończy się jutro'],
    ['2027-01-05', 'kończy się za 18 dni'],
    ['2027-02-17', 'kończy się za 61 dni'],
    ['2027-02-18', 'jeszcze 2 miesiące'],
    ['2028-12-17', 'jeszcze 23 miesiące'],
    ['2028-12-18', 'jeszcze 2 lata'],
    ['2031-12-18', 'jeszcze 5 lat'],
    ['2026-12-17', 'skończyła się wczoraj'],
    ['2026-12-01', 'skończyła się 17 dni temu'],
    ['2026-09-10', 'skończyła się 3 miesiące temu'],
    ['2024-12-18', 'skończyła się 2 lata temu'],
  ])('tells how much is left until %s', (validUntil, expected) => {
    expect(warrantyTextService.left(validUntil)).toBe(expected);
  });

  it('tells how early and on which day it reminds', () => {
    const reminder = { before: { count: 1, unit: 'MONTH' }, day: '2026-12-05' } as const;

    expect(warrantyTextService.reminder(warrantyOf('Pralka', '2027-01-05', { reminder }))).toBe(
      '1 miesiąc wcześniej, 5 grudnia 2026',
    );
    expect(warrantyTextService.reminder(warrantyOf('Pralka', '2027-01-05'))).toBe(
      'bez przypomnienia',
    );
  });
});
