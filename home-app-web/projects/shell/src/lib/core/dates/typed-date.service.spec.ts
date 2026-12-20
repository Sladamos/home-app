import { TestBed } from '@angular/core/testing';
import { ClockService } from '../clock.service';
import { TypedDateService } from './typed-date.service';

const TODAY = '2026-12-20';
const FAR_DAY = '2046-12-31';

describe('TypedDateService', () => {
  const typedDateService = () => {
    TestBed.configureTestingModule({
      providers: [{ provide: ClockService, useValue: { today: () => TODAY } }],
    });
    return TestBed.inject(TypedDateService);
  };

  it.each([
    ['25082026', '2026-08-25'],
    ['25.08.2026', '2026-08-25'],
    ['5.8.2026', '2026-08-05'],
    ['25/08/2026', '2026-08-25'],
    ['25-08-2026', '2026-08-25'],
    [' 25 08 2026 ', '2026-08-25'],
    ['2026-08-25', '2026-08-25'],
    ['20260825', '2026-08-25'],
    ['250826', '2026-08-25'],
    ['25.08.95', '1995-08-25'],
    ['29022028', '2028-02-29'],
  ])('reads %s', (text, expected) => {
    expect(typedDateService().read(text, FAR_DAY)).toBe(expected);
  });

  it.each([
    ['2508', '2026-08-25'],
    ['25.8', '2026-08-25'],
    ['0501', '2027-01-05'],
    ['0112', '2026-12-01'],
  ])('takes the nearest year for %s', (text, expected) => {
    expect(typedDateService().read(text, FAR_DAY)).toBe(expected);
  });

  it('never goes past the last allowed day', () => {
    const service = typedDateService();

    expect(service.read('0501', TODAY)).toBe('2026-01-05');
    expect(service.read('21122026', TODAY)).toBeNull();
    expect(service.read('20122026', TODAY)).toBe(TODAY);
    expect(service.read('250830', TODAY)).toBe('1930-08-25');
  });

  it.each(['', '2', '250', '25082', '2508202', '31022026', '29022027', '32.01.2026', '1.13.2026'])(
    'refuses %s',
    (text) => {
      expect(typedDateService().read(text, FAR_DAY)).toBeNull();
    },
  );

  it.each(['jutro', '25.08.202', '1.1.1.2026', '25.08.1899', '250826201'])(
    'also refuses %s',
    (text) => {
      expect(typedDateService().read(text, FAR_DAY)).toBeNull();
    },
  );

  it('writes a day the way it is typed', () => {
    const service = typedDateService();

    expect(service.write('2026-08-05')).toBe('05.08.2026');
    expect(service.write('')).toBe('');
  });
});
