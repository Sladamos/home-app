import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-finance-page',
  template: `<section class="finance-page" data-testid="finance-page"></section>`,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FinancePage {}
