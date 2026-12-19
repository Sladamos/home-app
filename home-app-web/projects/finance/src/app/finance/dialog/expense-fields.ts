import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  input,
  output,
  viewChildren,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_PURPOSES } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import {
  DraftEdit,
  DraftErrors,
  OperationDraft,
  OperationDraftService,
  PartDraft,
} from './operation-draft.service';
import { AmountSum } from '../shared/amount-sum';

@Component({
  selector: 'app-expense-fields',
  imports: [AmountSum, A11yModule, AppIcon, PurposeChips, TranslocoDirective],
  templateUrl: './expense-fields.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExpenseFields {
  private readonly financeService = inject(FinanceService);
  private readonly operationDraftService = inject(OperationDraftService);
  protected readonly moneyService = inject(MoneyService);
  private readonly injector = inject(Injector);

  readonly draft = input.required<OperationDraft>();
  readonly errors = input.required<DraftErrors>();
  readonly whole = input<number | null>(null);
  readonly limit = input<number | null>(null);
  readonly draftEdit = output<DraftEdit>();

  private readonly partKinds = viewChildren<ElementRef<HTMLSelectElement>>('partKind');
  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly kinds = computed(() => {
    const chosen = this.draft().parts.map((part) => part.kindId);
    return this.financeService
      .kinds()
      .filter((kind) => !kind.archived || chosen.includes(kind.id))
      .sort((first, second) => first.name.localeCompare(second.name));
  });
  protected readonly sum = computed(() => this.operationDraftService.sumOf(this.draft()));
  protected readonly errorParams = computed(() => ({
    left: this.moneyService.text(this.limit() ?? 0),
    rest: this.moneyService.text(Math.abs((this.whole() ?? 0) - this.sum())),
  }));

  protected isUsed(part: PartDraft): boolean {
    return this.operationDraftService.isUsed(part, this.draft());
  }

  protected changeMode(several: boolean): void {
    const whole = this.whole();
    this.draftEdit.emit((draft) => {
      const amount = whole === null ? draft.amount : this.moneyService.fieldText(whole);
      return this.operationDraftService.withSeveral({ ...draft, amount }, several);
    });
  }

  protected changeText(field: 'amount' | 'title', event: Event): void {
    const text = (event.target as HTMLInputElement).value;
    this.draftEdit.emit((draft) => ({ ...draft, [field]: text }));
  }

  protected changePart(id: string, change: Partial<PartDraft>): void {
    this.changeParts((parts) =>
      parts.map((part) => (part.id === id ? { ...part, ...change } : part)),
    );
  }

  protected changePartText(id: string, field: 'name' | 'amount', event: Event): void {
    this.changePart(id, { [field]: (event.target as HTMLInputElement).value });
  }

  protected changeKind(id: string, event: Event): void {
    const kind = this.financeService.kindOf((event.target as HTMLSelectElement).value);
    if (kind) {
      this.changePart(id, { kindId: kind.id, purpose: kind.purpose });
    }
  }

  protected addPart(): void {
    const added = this.operationDraftService.emptyPart();
    this.changeParts((parts) => [...parts, added]);
    afterNextRender(() => this.partKinds().at(-1)?.nativeElement.focus(), {
      injector: this.injector,
    });
  }

  protected removePart(id: string): void {
    this.changeParts((parts) => parts.filter((part) => part.id !== id));
  }

  private changeParts(change: (parts: readonly PartDraft[]) => readonly PartDraft[]): void {
    this.draftEdit.emit((draft) => ({ ...draft, parts: change(draft.parts) }));
  }
}
