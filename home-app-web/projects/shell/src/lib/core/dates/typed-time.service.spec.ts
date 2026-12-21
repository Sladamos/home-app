import { TestBed } from '@angular/core/testing';
import { TypedTimeService } from './typed-time.service';

describe('TypedTimeService', () => {
  const read = (text: string) => TestBed.inject(TypedTimeService).read(text);

  it.each([
    ['18:00', '18:00'],
    ['1800', '18:00'],
    ['18.07', '18:07'],
    ['18 30', '18:30'],
    ['18', '18:00'],
    ['9', '09:00'],
    ['930', '09:30'],
    ['9:30', '09:30'],
    ['0:00', '00:00'],
    [' 23:59 ', '23:59'],
  ])('reads %s', (text, expected) => {
    expect(read(text)).toBe(expected);
  });

  it.each(['', '24', '24:00', '18:60', '1860', '18:5', '18:000', '18000', 'rano', '1:2:3'])(
    'refuses %s',
    (text) => {
      expect(read(text)).toBeNull();
    },
  );
});
