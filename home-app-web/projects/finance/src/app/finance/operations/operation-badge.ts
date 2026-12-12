import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { Operation } from '../data/finance-models';
import { FinanceIcon } from '../shared/finance-icon';
import { OperationTextService } from './operation-text.service';

@Component({
  selector: 'app-operation-badge',
  imports: [FinanceIcon],
  template: `
    @if (initial(); as letter) {
      <span class="badge initial" aria-hidden="true">{{ letter }}</span>
    } @else {
      <span class="badge"><app-finance-icon [name]="icon()" /></span>
    }
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationBadge {
  private readonly operationTextService = inject(OperationTextService);

  readonly operation = input.required<Operation>();
  protected readonly icon = computed(() => this.operationTextService.iconOf(this.operation()));
  protected readonly initial = computed(() => {
    if (!this.operationTextService.loanTypeOf(this.operation())) {
      return '';
    }
    const [letter = ''] = this.operationTextService.titleOf(this.operation());
    return letter.toLocaleUpperCase();
  });
}
