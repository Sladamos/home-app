import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { AmountField } from '../dialog/amount-field';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

interface MonthDraft {
  readonly amount: string;
  readonly date: string;
}

@Component({
  selector: 'app-recurring-month-form',
  imports: [AmountField, DateField, FinanceModal, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-finance-modal
        testId="recurring-month-form"
        [heading]="waitingMonth()?.title ?? ''"
        [changed]="changed()"
        (closed)="leave()"
      >
        <form class="form" novalidate (submit)="save($event)">
          <app-amount-field
            [value]="draft().amount"
            [error]="submitted() && !cents() ? 'finance.error.amount' : undefined"
            (valueChange)="change({ amount: $event })"
          />
          <div class="f">
            <span class="f-label" id="month-date-label">{{ t('finance.field.date') }}</span>
            <app-date-field
              labelledBy="month-date-label"
              testId="date"
              [value]="draft().date"
              (valueChange)="change({ date: $event })"
            />
          </div>
          <div class="d-footer full" [class.dirty]="changed()">
            @if (changed()) {
              <span class="note">{{ t('finance.form.unsaved') }}</span>
            }
            <button type="button" class="btn" data-testid="cancel" (click)="leave()">
              {{ t('app.cancel') }}
            </button>
            <button
              type="submit"
              class="btn primary"
              data-testid="save"
              [disabled]="financeSavingService.saving()"
            >
              {{ t('finance.phone.approve') }}
            </button>
          </div>
        </form>
      </app-finance-modal>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RecurringMonthForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly moneyService = inject(MoneyService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly recurringId = input.required<string>();

  protected readonly waitingMonth = computed(() =>
    this.financePlanService.waitingMonthOf(this.recurringId()),
  );
  protected readonly draft = signal<MonthDraft>({ amount: '', date: '' });
  private readonly start = signal<MonthDraft>({ amount: '', date: '' });
  protected readonly submitted = signal(false);
  protected readonly cents = computed(() => this.moneyService.centsOf(this.draft().amount) ?? 0);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );

  ngOnInit(): void {
    const waitingMonth = this.waitingMonth();
    const draft = {
      amount: waitingMonth ? this.moneyService.fieldText(waitingMonth.amount) : '',
      date: waitingMonth?.date ?? '',
    };
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected change(change: Partial<MonthDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const waitingMonth = this.waitingMonth();
    const amount = this.cents();
    if (!waitingMonth || !amount) {
      return;
    }
    const booking = this.financeService.bookMonth(waitingMonth, {
      date: this.draft().date,
      amount,
    });
    this.financeSavingService.save(booking, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }
}
