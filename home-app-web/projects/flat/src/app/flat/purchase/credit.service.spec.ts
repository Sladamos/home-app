import { TestBed } from '@angular/core/testing';
import { Purchase } from '../data/flat-models';
import { CreditService } from './credit.service';

const PURCHASE: Purchase = {
  price: 600000,
  contribution: 120000,
  saved: 56000,
  monthlySaving: 5000,
  interest: 7.2,
  years: 25,
  extraCosts: 6,
  doneSteps: [],
};

describe('CreditService', () => {
  const plan = (change: Partial<Purchase> = {}) =>
    TestBed.inject(CreditService).planOf({ ...PURCHASE, ...change });

  it('counts an equal monthly payment', () => {
    expect(plan().payment).toBeCloseTo(3454.03, 1);
  });

  it('counts the payment of a credit without interest', () => {
    expect(plan({ interest: 0 }).payment).toBeCloseTo(1600, 5);
    expect(plan({ interest: 0 }).allInterest).toBeCloseTo(0, 5);
  });

  it('needs no credit when everything is paid at once', () => {
    const paid = plan({ contribution: 600000 });

    expect(paid.payment).toBe(0);
    expect(paid.years.every(({ capital, interest }) => capital === 0 && interest === 0)).toBe(true);
  });

  it('pays back exactly the credit', () => {
    const capital = plan().years.reduce((sum, year) => sum + year.capital, 0);

    expect(capital).toBeCloseTo(480000, 2);
  });

  it('tells how many months the saving takes', () => {
    expect(plan().cash).toBe(156000);
    expect(plan().monthsToSave).toBe(20);
  });

  it('is ready at once when enough is saved', () => {
    expect(plan({ saved: 200000 }).monthsToSave).toBe(0);
  });

  it('never gets there without saving', () => {
    expect(plan({ monthlySaving: 0 }).monthsToSave).toBeNull();
  });
});
