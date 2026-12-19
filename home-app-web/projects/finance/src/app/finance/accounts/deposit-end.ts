import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { ClockService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceModal } from '../shared/finance-modal';
import { MoneyService } from '../shared/money.service';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { AmountSum } from '../shared/amount-sum';

@Component({
  selector: 'app-deposit-end',
  imports: [AmountSum, DateField, FinanceModal, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (deposit(); as ended) {
        <app-finance-modal
          testId="deposit-end"
          [heading]="t('finance.deposit.title', { name: ended.name })"
          [changed]="changed()"
          (closed)="leave()"
        >
          <form class="form" novalidate (submit)="save($event)">
            <div class="f" [class.err]="submitted() && amountError()">
              <label for="returned">{{ t('finance.deposit.returned') }}</label>
              <div class="amount-field">
                <input
                  id="returned"
                  appAmountSum
                  inputmode="decimal"
                  autocomplete="off"
                  cdkFocusInitial
                  data-testid="returned"
                  [value]="amount()"
                  (input)="changeAmount($event)"
                />
                <span aria-hidden="true">{{ t('finance.currency') }}</span>
              </div>
              @if (submitted() && amountError(); as problem) {
                <span class="msg">{{ t(problem) }}</span>
              }
            </div>
            <div class="f">
              <span class="f-label" id="deposit-date-label">{{ t('finance.field.date') }}</span>
              <app-date-field labelledBy="deposit-date-label" testId="date" [(value)]="date" />
            </div>
            <div class="f">
              <label for="deposit-to">{{ t('finance.field.to') }}</label>
              <select id="deposit-to" data-testid="to" (change)="changeTarget($event)">
                @for (account of targets(); track account.id) {
                  <option [value]="account.id" [selected]="toId() === account.id">
                    {{ account.name }}
                  </option>
                }
              </select>
            </div>
            <div class="f" [class.err]="submitted() && interestError()">
              <label for="interest">{{ t('finance.deposit.interestPart') }}</label>
              <div class="amount-field">
                <input
                  id="interest"
                  appAmountSum
                  inputmode="decimal"
                  autocomplete="off"
                  data-testid="interest"
                  [value]="interest()"
                  (input)="changeInterest($event)"
                />
                <span aria-hidden="true">{{ t('finance.currency') }}</span>
              </div>
              @if (submitted() && interestError(); as problem) {
                <span class="msg">{{ t(problem) }}</span>
              }
            </div>
            <div class="d-footer full">
              <button type="button" class="btn" data-testid="cancel" (click)="leave()">
                {{ t('app.cancel') }}
              </button>
              <button
                type="submit"
                class="btn primary"
                data-testid="save"
                [disabled]="financeSavingService.saving()"
              >
                {{ t('finance.deposit.end') }}
              </button>
            </div>
          </form>
        </app-finance-modal>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DepositEnd {
  private readonly financeService = inject(FinanceService);
  private readonly moneyService = inject(MoneyService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);
  private readonly translocoService = inject(TranslocoService);
  private readonly today = inject(ClockService).today();

  readonly accountId = input.required<string>();
  private readonly transferId = crypto.randomUUID();
  private readonly interestId = crypto.randomUUID();
  protected readonly deposit = computed(() => this.financeService.accountOf(this.accountId()));
  protected readonly targets = computed(() =>
    this.financeService.activeAccounts().filter((account) => account.id !== this.accountId()),
  );
  private readonly mainTarget = computed(
    () => this.targets().find((account) => account.type === 'CURRENT') ?? this.targets()[0],
  );
  private readonly chosenTarget = signal<string | null>(null);
  protected readonly toId = computed(() => this.chosenTarget() ?? this.mainTarget()?.id ?? '');
  protected readonly amount = signal('');
  private readonly typedInterest = signal<string | null>(null);
  private readonly countedInterest = computed(() => {
    const paid = this.financeService.paidInto(this.accountId());
    const earned = (this.moneyService.centsOf(this.amount()) ?? 0) - paid;
    return paid > 0 && earned > 0 ? this.moneyService.fieldText(earned) : '';
  });
  protected readonly interest = computed(() => this.typedInterest() ?? this.countedInterest());
  protected readonly date = signal(this.today);
  protected readonly submitted = signal(false);
  protected readonly amountError = computed(() =>
    this.moneyService.centsOf(this.amount()) ? null : 'finance.error.amount',
  );
  private readonly interestCents = computed(() =>
    this.interest().trim() ? this.moneyService.centsOf(this.interest()) : 0,
  );
  protected readonly interestError = computed(() => {
    const interest = this.interestCents();
    const amount = this.moneyService.centsOf(this.amount());
    if (interest === null) {
      return 'finance.error.interest';
    }
    return amount && interest >= amount ? 'finance.error.interestTooMuch' : null;
  });
  private readonly changed = computed(
    () =>
      this.amount() !== '' ||
      this.typedInterest() !== null ||
      this.date() !== this.today ||
      this.chosenTarget() !== null,
  );

  protected changeAmount(event: Event): void {
    this.amount.set((event.target as HTMLInputElement).value);
  }

  protected changeInterest(event: Event): void {
    this.typedInterest.set((event.target as HTMLInputElement).value);
  }

  protected changeTarget(event: Event): void {
    this.chosenTarget.set((event.target as HTMLSelectElement).value);
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const deposit = this.deposit();
    if (this.amountError() || this.interestError() || !deposit) {
      return;
    }
    const interestTitle = this.translocoService.translate<string>('finance.deposit.interestTitle', {
      name: deposit.name,
    });
    const ending = this.financeService.endDeposit({
      depositId: deposit.id,
      transferId: this.transferId,
      interestId: this.interestId,
      toId: this.toId(),
      amount: this.moneyService.centsOf(this.amount()) ?? 0,
      interest: this.interestCents() ?? 0,
      date: this.date(),
      interestTitle,
    });
    this.financeSavingService.save(ending, () => {
      this.financeDialogService.close();
      this.toastService.show({
        messageKey: 'finance.toast.depositEnded',
        params: { name: deposit.name },
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }
}
