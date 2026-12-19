import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { MonthlyLimits } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { LimitService } from './limit.service';
import { AmountSum } from '../shared/amount-sum';

const WANT = 'WANT';

type LimitTexts = Readonly<Record<string, string>>;

@Component({
  selector: 'app-limits-form',
  imports: [AmountSum, FinanceIcon, FinanceModal, NgTemplateOutlet, TranslocoDirective],
  templateUrl: './limits-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LimitsForm {
  private readonly financeService = inject(FinanceService);
  private readonly limitService = inject(LimitService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly moneyService = inject(MoneyService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  protected readonly want = WANT;
  protected readonly kinds = this.financeService
    .kinds()
    .filter((kind) => !kind.archived || this.limitService.monthlyLimitOf(kind.id) !== null);
  private readonly start = this.savedTexts();
  protected readonly texts = signal<LimitTexts>(this.start);
  protected readonly submitted = signal(false);
  protected readonly wrong = computed(() =>
    Object.entries(this.texts())
      .filter(([, text]) => text.trim() !== '' && !this.moneyService.centsOf(text))
      .map(([key]) => key),
  );
  protected readonly changed = computed(() =>
    Object.entries(this.texts()).some(([key, text]) => text.trim() !== this.start[key]),
  );

  protected write(key: string, event: Event): void {
    const text = (event.target as HTMLInputElement).value;
    this.texts.update((texts) => ({ ...texts, [key]: text }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (this.wrong().length > 0) {
      return;
    }
    const limits = this.writtenLimits();
    const saving = this.financeService.saveMonthlyLimits(limits);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private writtenLimits(): MonthlyLimits {
    const texts = this.texts();
    const kinds = this.kinds.flatMap(({ id }) => {
      const amount = this.moneyService.centsOf(texts[id]);
      return amount === null ? [] : [{ kindId: id, amount }];
    });
    return { want: this.moneyService.centsOf(texts[WANT]), kinds };
  }

  private savedTexts(): LimitTexts {
    const { want } = this.financeService.monthlyLimits();
    const kindTexts = this.kinds.map(({ id }) => [
      id,
      this.textOf(this.limitService.monthlyLimitOf(id)),
    ]);
    return Object.fromEntries([[WANT, this.textOf(want)], ...kindTexts]);
  }

  private textOf(amount: number | null): string {
    return amount === null ? '' : this.moneyService.fieldText(amount);
  }
}
