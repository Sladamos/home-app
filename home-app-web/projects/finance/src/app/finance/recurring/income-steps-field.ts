import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_PURPOSES, INCOME_STEP_TYPES, IncomeStepType } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { PurposeChips } from '../shared/purpose-chips';
import {
  IncomeStepDraft,
  IncomeStepDraftService,
  IncomeStepProblem,
} from './income-step-draft.service';
import { AmountSum } from '../shared/amount-sum';

const PROBLEM_KEYS: Record<IncomeStepProblem, string> = {
  amount: 'finance.error.amount',
  account: 'finance.recurring.steps.otherAccount',
  purpose: 'finance.choose',
  notEveryday: 'finance.assignment.account',
};

@Component({
  selector: 'app-income-steps-field',
  imports: [AmountSum, AppIcon, PurposeChips, TranslocoDirective],
  template: `
    <div class="f full" *transloco="let t">
      <span class="f-label">{{ t('finance.recurring.steps.title') }}</span>
      @if (steps().length) {
        <div class="parts">
          @for (step of steps(); track step.id) {
            <div class="step-row" data-testid="income-step">
              <span class="step-label">{{ t('finance.recurring.steps.' + step.type) }}</span>
              <input
                class="part-amount"
                appAmountSum
                inputmode="decimal"
                autocomplete="off"
                data-testid="step-amount"
                [class.bad]="problemOf(step) === 'amount'"
                [attr.aria-label]="t('finance.field.amount')"
                [attr.placeholder]="t('finance.field.amount')"
                [value]="step.amount"
                (input)="changeAmount(step.id, $event)"
              />
              <div class="step-choice">
                @if (step.type === 'TRANSFER') {
                  <select
                    data-testid="step-account"
                    [class.bad]="problemOf(step) === 'account'"
                    [attr.aria-label]="t('finance.recurring.steps.toAccount')"
                    (change)="changeAccount(step.id, $event)"
                  >
                    <option value="" hidden [selected]="!step.accountId">
                      {{ t('finance.recurring.steps.toAccount') }}
                    </option>
                    @for (account of accountsFor(step); track account.id) {
                      <option [value]="account.id" [selected]="step.accountId === account.id">
                        {{ account.name }}
                      </option>
                    }
                  </select>
                } @else {
                  <app-purpose-chips
                    testIdPrefix="step-"
                    [label]="t('finance.field.mustOrWant')"
                    [purposes]="purposes"
                    [chosen]="step.purpose"
                    (chosenChange)="change(step.id, { purpose: $event })"
                  />
                }
              </div>
              <button
                type="button"
                class="remove"
                data-testid="step-remove"
                [attr.aria-label]="t('finance.recurring.steps.remove')"
                [attr.title]="t('finance.recurring.steps.remove')"
                (click)="remove(step.id)"
              >
                <app-icon name="close" />
              </button>
              @if (problemOf(step); as problem) {
                <span class="msg step-msg" role="alert">{{ t(problemKeys[problem]) }}</span>
              }
            </div>
          }
        </div>
      }
      @if (submitted() && tooMuch()) {
        <span class="msg rows-msg" role="alert" data-testid="steps-too-much">
          {{ t('finance.recurring.stepsAboveIncome') }}
        </span>
      }
      <div class="parts-foot">
        <span class="step-adds">
          @for (type of types; track type) {
            <button
              type="button"
              class="link-btn"
              [attr.data-testid]="'step-add-' + type"
              (click)="add(type)"
            >
              <app-icon name="plus" />{{ t('finance.recurring.steps.add.' + type) }}
            </button>
          }
        </span>
      </div>
    </div>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IncomeStepsField {
  private readonly financeService = inject(FinanceService);
  private readonly incomeStepDraftService = inject(IncomeStepDraftService);

  readonly steps = input.required<readonly IncomeStepDraft[]>();
  readonly incomeAccountId = input.required<string>();
  readonly submitted = input(false);
  readonly incomeCents = input.required<number>();
  readonly stepsChange = output<readonly IncomeStepDraft[]>();

  protected readonly types = INCOME_STEP_TYPES;
  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly problemKeys = PROBLEM_KEYS;
  protected readonly tooMuch = computed(
    () => !this.incomeStepDraftService.fitsIn(this.steps(), this.incomeCents()),
  );
  private readonly openAccounts = computed(() =>
    this.financeService.accounts().filter((account) => account.id !== this.incomeAccountId()),
  );

  protected accountsFor(step: IncomeStepDraft) {
    return this.openAccounts().filter(
      (account) => !account.archived || account.id === step.accountId,
    );
  }

  protected problemOf(step: IncomeStepDraft): IncomeStepProblem | undefined {
    return this.submitted()
      ? this.incomeStepDraftService.problemOf(step, this.incomeAccountId())
      : undefined;
  }

  protected add(type: IncomeStepType): void {
    const open = this.openAccounts().filter((account) => !account.archived);
    const target = open.find((account) => account.type === 'CASH') ?? open[0];
    const step = this.incomeStepDraftService.emptyOf(type, target?.id ?? '');
    this.stepsChange.emit([...this.steps(), step]);
  }

  protected remove(id: string): void {
    this.stepsChange.emit(this.steps().filter((step) => step.id !== id));
  }

  protected changeAmount(id: string, event: Event): void {
    this.change(id, { amount: (event.target as HTMLInputElement).value });
  }

  protected changeAccount(id: string, event: Event): void {
    this.change(id, { accountId: (event.target as HTMLSelectElement).value });
  }

  protected change(id: string, change: Partial<IncomeStepDraft>): void {
    this.stepsChange.emit(
      this.steps().map((step) => (step.id === id ? { ...step, ...change } : step)),
    );
  }
}
