import { TestBed } from '@angular/core/testing';
import { APP_STORAGE } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { MoneyService } from './money.service';

describe('MoneyService', () => {
  let moneyService: MoneyService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [{ provide: APP_STORAGE, useValue: new MemoryStorage() }],
    });
    moneyService = TestBed.inject(MoneyService);
  });

  it('reads one amount', () => {
    expect(moneyService.centsOf('12,5')).toBe(1250);
    expect(moneyService.centsOf('1 200.99')).toBe(120099);
  });

  it('adds up amounts joined with a plus', () => {
    expect(moneyService.centsOf('7+8+12.50+3,20')).toBe(3070);
    expect(moneyService.centsOf(' 0,10 + 0,20 ')).toBe(30);
  });

  it('does not read an unfinished or a wrong sum', () => {
    for (const text of ['', '+', '7+', '+7', '7++8', '7+mleko', '7-2', '7+8,123']) {
      expect(moneyService.centsOf(text)).toBeNull();
    }
  });

  it('does not read a sum bigger than the biggest amount', () => {
    expect(moneyService.centsOf('999999999,99')).toBe(99999999999);
    expect(moneyService.centsOf('999999999,99+0,01')).toBeNull();
  });

  it('writes a sum as one amount and leaves other texts alone', () => {
    expect(moneyService.summedText('7+8+12.50+3,20')).toBe('30,70');
    expect(moneyService.summedText('7 + 8')).toBe('15');
    expect(moneyService.summedText('12.5')).toBe('12.5');
    expect(moneyService.summedText('7+')).toBe('7+');
  });
});
