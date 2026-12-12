import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_MARKERS, ExpenseMarker } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { DraftEdit, OperationDraft } from './operation-draft.service';

@Component({
  selector: 'app-expense-extras',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="f">
        <label for="shop">{{ t('finance.field.shop') }}</label>
        <input
          id="shop"
          maxlength="100"
          list="known-shops"
          autocomplete="off"
          data-testid="shop"
          [attr.placeholder]="t('finance.optional')"
          [value]="draft().shop"
          (input)="changeShop($event)"
        />
        <datalist id="known-shops">
          @for (shop of financeService.shops(); track shop) {
            <option [value]="shop"></option>
          }
        </datalist>
      </div>
      <div class="f">
        <span class="f-label">{{ t('finance.field.markers') }}</span>
        <div class="purpose-chips" role="group" [attr.aria-label]="t('finance.field.markers')">
          @for (marker of markers; track marker) {
            <button
              type="button"
              class="purpose-chip"
              [attr.data-testid]="'marker-' + marker"
              [attr.aria-pressed]="draft().markers.includes(marker)"
              (click)="toggleMarker(marker)"
            >
              {{ t('finance.marker.' + marker) }}
            </button>
          }
        </div>
      </div>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExpenseExtras {
  protected readonly financeService = inject(FinanceService);

  readonly draft = input.required<OperationDraft>();
  readonly draftEdit = output<DraftEdit>();
  protected readonly markers = EXPENSE_MARKERS;

  protected changeShop(event: Event): void {
    const shop = (event.target as HTMLInputElement).value;
    this.draftEdit.emit((draft) => ({ ...draft, shop }));
  }

  protected toggleMarker(marker: ExpenseMarker): void {
    this.draftEdit.emit((draft) => {
      const markers = this.markers.filter(
        (candidate) => draft.markers.includes(candidate) !== (candidate === marker),
      );
      return { ...draft, markers };
    });
  }
}
