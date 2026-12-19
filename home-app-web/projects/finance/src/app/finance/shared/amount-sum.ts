import { Directive, ElementRef, inject } from '@angular/core';
import { MoneyService } from './money.service';

@Directive({
  selector: 'input[appAmountSum]',
  host: { '(change)': 'addUp()' },
})
export class AmountSum {
  private readonly moneyService = inject(MoneyService);
  private readonly field = inject<ElementRef<HTMLInputElement>>(ElementRef).nativeElement;

  protected addUp(): void {
    const summed = this.moneyService.summedText(this.field.value);
    if (summed !== this.field.value) {
      this.field.value = summed;
      this.field.dispatchEvent(new Event('input', { bubbles: true }));
    }
  }
}
