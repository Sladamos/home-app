import { Injectable } from '@angular/core';
import { Purchase } from '../data/flat-models';

const MONTHS = 12;
const PERCENT = 100;

export interface CreditYear {
  readonly capital: number;
  readonly interest: number;
}

export interface CreditPlan {
  readonly payment: number;
  readonly cash: number;
  readonly monthsToSave: number | null;
  readonly allInterest: number;
  readonly contributionPercent: number;
  readonly years: readonly CreditYear[];
}

@Injectable({ providedIn: 'root' })
export class CreditService {
  planOf(purchase: Purchase): CreditPlan {
    const { price, contribution, interest, years } = purchase;
    const credit = Math.max(0, price - contribution);
    const rate = interest / PERCENT / MONTHS;
    const months = years * MONTHS;
    const payment =
      rate > 0 ? (credit * rate) / (1 - (1 + rate) ** -months) : credit / Math.max(1, months);
    const cash = contribution + this.extraCosts(purchase);
    return {
      payment,
      cash,
      monthsToSave: this.monthsToSave(purchase, cash),
      allInterest: Math.max(0, payment * months - credit),
      contributionPercent: price > 0 ? (contribution / price) * PERCENT : 0,
      years: this.yearsOf({ credit, rate, payment, years }),
    };
  }

  extraCosts({ price, extraCosts }: Purchase): number {
    return (price * extraCosts) / PERCENT;
  }

  private monthsToSave({ saved, monthlySaving }: Purchase, cash: number): number | null {
    const missing = Math.max(0, cash - saved);
    if (missing === 0) {
      return 0;
    }
    return monthlySaving > 0 ? Math.ceil(missing / monthlySaving) : null;
  }

  private yearsOf(credit: {
    readonly credit: number;
    readonly rate: number;
    readonly payment: number;
    readonly years: number;
  }): readonly CreditYear[] {
    let left = credit.credit;
    return Array.from({ length: credit.years }, () => {
      let interest = 0;
      const before = left;
      for (let month = 0; month < MONTHS; month++) {
        const monthInterest = left * credit.rate;
        interest += monthInterest;
        left -= credit.payment - monthInterest;
      }
      return { capital: before - left, interest };
    });
  }
}
