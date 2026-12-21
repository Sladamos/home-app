import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal } from '@angular/core';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { PURCHASE_STEPS, Purchase, PurchaseStep } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatTextService } from '../score/flat-text.service';
import { CreditService } from './credit.service';

type PurchaseAmount = Exclude<keyof Purchase, 'doneSteps'>;

interface PurchaseSlider {
  readonly name: PurchaseAmount;
  readonly from: number;
  readonly to: number;
  readonly step: number;
}

const SLIDERS: readonly PurchaseSlider[] = [
  { name: 'price', from: 100_000, to: 2_000_000, step: 5000 },
  { name: 'contribution', from: 0, to: 1_000_000, step: 5000 },
  { name: 'saved', from: 0, to: 1_000_000, step: 1000 },
  { name: 'monthlySaving', from: 0, to: 20_000, step: 100 },
  { name: 'interest', from: 0, to: 15, step: 0.1 },
  { name: 'years', from: 5, to: 35, step: 1 },
  { name: 'extraCosts', from: 0, to: 15, step: 0.5 },
];
const CHART_HEIGHT = 40;
const BAR_GAP = 0.12;
const MONTHS_IN_YEAR = 12;
const WHOLE = 100;

@Component({
  selector: 'app-purchase-page',
  imports: [TranslocoDirective],
  templateUrl: './purchase-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PurchasePage {
  private readonly flatService = inject(FlatService);
  private readonly creditService = inject(CreditService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly clockService = inject(ClockService);
  private readonly translocoService = inject(TranslocoService);
  protected readonly flatTextService = inject(FlatTextService);

  protected readonly sliders = SLIDERS;
  protected readonly steps = PURCHASE_STEPS;
  protected readonly purchase = linkedSignal(() => this.flatService.purchase());
  protected readonly plan = computed(() => this.creditService.planOf(this.purchase()));
  protected readonly bars = computed(() => {
    const { payment, years } = this.plan();
    const scale = (CHART_HEIGHT - 2) / (payment * MONTHS_IN_YEAR || 1);
    const width = WHOLE / years.length;
    return years.map(({ capital, interest }, position) => ({
      year: position + 1,
      x: (position + BAR_GAP) * width,
      width: width * (1 - 2 * BAR_GAP),
      capital: capital * scale,
      interest: interest * scale,
      top: CHART_HEIGHT - (capital + interest) * scale,
      capitalText: this.flatTextService.money(capital),
      interestText: this.flatTextService.money(interest),
    }));
  });
  protected readonly savedPercent = computed(() => {
    const { cash } = this.plan();
    return cash > 0 ? Math.min(WHOLE, (this.purchase().saved / cash) * WHOLE) : WHOLE;
  });
  protected readonly readyOn = computed(() => {
    const { monthsToSave } = this.plan();
    if (monthsToSave === null) {
      return this.translocoService.translate('flat.purchase.never');
    }
    if (monthsToSave === 0) {
      return this.translocoService.translate('flat.purchase.now');
    }
    const [year, month] = this.clockService.today().split('-').map(Number);
    const ready = new Date(year, month - 1 + monthsToSave, 1);
    const readyMonth = String(ready.getMonth() + 1).padStart(2, '0');
    return this.localFormatService.monthTitle(`${ready.getFullYear()}-${readyMonth}`);
  });
  protected readonly contributionPercent = computed(() =>
    this.localFormatService.number(this.plan().contributionPercent),
  );

  protected textOf(name: PurchaseAmount): string {
    const purchase = this.purchase();
    const value = purchase[name];
    switch (name) {
      case 'interest':
        return this.percent(value);
      case 'years':
        return this.translocoService.translate(
          this.localFormatService.pluralKey('flat.purchase.yearCount', value),
          { count: value },
        );
      case 'extraCosts': {
        const amount = this.flatTextService.money(this.creditService.extraCosts(purchase));
        return `${this.percent(value)}, ${amount}`;
      }
      default:
        return this.flatTextService.money(value);
    }
  }

  protected slide(name: PurchaseAmount, event: Event): void {
    const value = (event.target as HTMLInputElement).valueAsNumber;
    this.purchase.update((purchase) => {
      const changed = { ...purchase, [name]: value };
      return { ...changed, contribution: Math.min(changed.contribution, changed.price) };
    });
  }

  protected save(): void {
    this.flatService.changePurchase(this.purchase());
  }

  protected toggle(step: PurchaseStep): void {
    const purchase = this.purchase();
    const { doneSteps } = purchase;
    const wanted = PURCHASE_STEPS.filter((known) =>
      known === step ? !doneSteps.includes(known) : doneSteps.includes(known),
    );
    this.flatService.changePurchase({ ...purchase, doneSteps: wanted });
  }

  private percent(value: number): string {
    return this.translocoService.translate('flat.percent', {
      value: this.localFormatService.number(value, 1),
    });
  }
}
