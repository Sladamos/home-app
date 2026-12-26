import { CdkDrag, CdkDragDrop, CdkDropList } from '@angular/cdk/drag-drop';
import {
  ChangeDetectionStrategy,
  Component,
  Injector,
  OnDestroy,
  TemplateRef,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon, HeaderToolsService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import {
  EXPENSE_MARKERS,
  ExpenseMarker,
  Operation,
  PURPOSES,
  Purpose,
  DebtRole,
  DEBT_ROLES,
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { SpendingService } from '../data/spending.service';
import { DebtService } from '../debts/debt.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { OperationBadge } from './operation-badge';
import { OperationJoinService } from './operation-join.service';
import { OperationTextService } from './operation-text.service';
import { OperationFiltersService, OperationShelf } from './operation-filters.service';
import { QuickEntry } from '../quick/quick-entry';
import { PeriodPicker } from '../period/period-picker';

@Component({
  selector: 'app-operations-page',
  imports: [
    AppIcon,
    CdkDrag,
    CdkDropList,
    FinanceIcon,
    OperationBadge,
    PeriodPicker,
    QuickEntry,
    TranslocoDirective,
  ],
  templateUrl: './operations-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationsPage implements OnDestroy {
  protected readonly financeService = inject(FinanceService);
  protected readonly operationFiltersService = inject(OperationFiltersService);
  protected readonly debtService = inject(DebtService);
  protected readonly operationTextService = inject(OperationTextService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  private readonly financeSavingService = inject(FinanceSavingService);
  private readonly spendingService = inject(SpendingService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly moneyService = inject(MoneyService);
  private readonly injector = inject(Injector);
  private readonly headerToolsService = inject(HeaderToolsService);
  protected readonly operationJoinService = inject(OperationJoinService);
  protected readonly dragged = signal<Operation | null>(null);
  protected readonly dropTarget = signal<string | null>(null);
  private readonly tools = viewChild.required<TemplateRef<unknown>>('tools');

  protected readonly dragDelay = { touch: 250, mouse: 0 };
  protected readonly purposes = PURPOSES;
  protected readonly markers = EXPENSE_MARKERS;
  protected readonly debtRoles = DEBT_ROLES;
  protected readonly shownAccounts = computed(() =>
    this.financeService
      .accounts()
      .filter(
        (account) =>
          !account.archived || account.id === this.operationFiltersService.filters().accountId,
      ),
  );

  protected readonly heroShelves: readonly OperationShelf[] = ['EXPENSE', 'INCOME', 'TRANSFER'];
  protected readonly tiles = computed(() =>
    this.financeService
      .accounts()
      .filter((account) => account.type !== 'DEPOSIT')
      .filter(
        (account) => !account.archived || this.operationFiltersService.usedInPeriod(account.id),
      ),
  );

  constructor() {
    afterNextRender(() => this.headerToolsService.show(this.tools()));
  }

  ngOnDestroy(): void {
    this.headerToolsService.hide(this.tools());
  }

  protected netOf(accountId: string): string {
    const incoming = this.operationFiltersService.incomingTo(accountId);
    const net = incoming - this.operationFiltersService.outgoingFrom(accountId);
    const text = this.moneyService.text(net);
    return net > 0 ? `+${text}` : text;
  }

  protected barWidth(amount: number): number {
    const [biggest] = this.operationFiltersService.kindSums();
    return biggest.amount > 0 ? (amount / biggest.amount) * 100 : 0;
  }

  protected toggleKind(kindId: string): void {
    const chosen = this.operationFiltersService.filters().kindId;
    this.operationFiltersService.change({ kindId: chosen === kindId ? '' : kindId });
  }

  protected startDrag(operation: Operation, event: DragEvent): void {
    this.dragged.set(operation);
    event.dataTransfer?.setData('text/plain', operation.id);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
    }
  }

  protected endDrag(): void {
    this.dragged.set(null);
    this.dropTarget.set(null);
  }

  protected dragOver(operation: Operation, event: DragEvent): void {
    const dragged = this.dragged();
    if (!dragged || !this.operationJoinService.canJoin(dragged, operation)) {
      return;
    }
    event.preventDefault();
    this.dropTarget.set(operation.id);
  }

  protected dragLeave(operation: Operation): void {
    if (this.dropTarget() === operation.id) {
      this.dropTarget.set(null);
    }
  }

  protected dropOn(operation: Operation, event: DragEvent): void {
    event.preventDefault();
    const dragged = this.dragged();
    this.endDrag();
    if (dragged) {
      this.operationJoinService.join(dragged, operation);
    }
  }

  protected open(operation: Operation): void {
    if (this.operationTextService.loanTypeOf(operation)) {
      this.financeDialogService.openDebt(operation.debtId ?? operation.id);
      return;
    }
    this.financeDialogService.openOperation(operation.id);
  }

  protected toneOf(operation: Operation): string {
    return this.operationTextService.loanTypeOf(operation) ?? operation.type;
  }

  protected purposeOf(operation: Operation): Purpose | 'MIXED' | null {
    if (operation.type === 'INCOME') {
      return operation.purpose === 'UNKNOWN' ? null : operation.purpose;
    }
    if (!this.spendingService.isSpending(operation)) {
      return null;
    }
    const purposes = new Set(operation.parts.map((part) => part.purpose));
    return purposes.size > 1 ? 'MIXED' : operation.parts[0].purpose;
  }

  protected debtTagKeyOf(operation: Operation, role: DebtRole): string {
    return this.spendingService.isBoughtForMe(operation)
      ? 'finance.debt.bought'
      : `finance.type.${role}`;
  }

  protected amountOf(operation: Operation): string {
    const text = this.moneyService.text(this.operationFiltersService.matchingAmount(operation));
    return `${this.operationTextService.signOf(operation)}${text}`;
  }

  protected partial(operation: Operation): boolean {
    const whole = this.financeService.movedAmountOf(operation);
    return this.operationFiltersService.matchingAmount(operation) !== whole;
  }

  protected search(event: Event): void {
    this.operationFiltersService.search.set((event.target as HTMLInputElement).value);
  }

  protected clearSearch(field: HTMLInputElement): void {
    this.operationFiltersService.search.set('');
    field.focus();
  }

  protected toggleShelf(shelf: OperationShelf): void {
    this.operationFiltersService.shelf.update((chosen) => (chosen === shelf ? 'ALL' : shelf));
  }

  protected dropAccount(event: CdkDragDrop<unknown>): void {
    this.moveAccount(event.previousIndex, event.currentIndex);
  }

  protected moveWithKeyboard(event: Event, from: number, to: number): void {
    event.preventDefault();
    const tile = event.currentTarget as HTMLElement;
    this.moveAccount(from, to);
    afterNextRender(() => tile.focus(), { injector: this.injector });
  }

  protected moveAccount(from: number, to: number): void {
    const moved = this.tiles()[from];
    const target = this.tiles()[to];
    if (target && moved !== target) {
      const moving = this.financeService.moveAccount(moved.id, target.id);
      this.financeSavingService.save(moving, () => undefined);
    }
  }

  protected toggleAccount(accountId: string): void {
    const chosen = this.operationFiltersService.filters().accountId;
    this.operationFiltersService.change({ accountId: chosen === accountId ? '' : accountId });
  }

  protected filterByAccount(event: Event): void {
    this.operationFiltersService.change({ accountId: this.valueOf(event) });
  }

  protected filterByKind(event: Event): void {
    this.operationFiltersService.change({ kindId: this.valueOf(event) });
  }

  protected filterByPurpose(event: Event): void {
    this.operationFiltersService.change({ purpose: this.valueOf(event) as Purpose | '' });
  }

  protected filterByMarker(event: Event): void {
    this.operationFiltersService.change({ marker: this.valueOf(event) as ExpenseMarker | '' });
  }

  protected filterByDebtRole(event: Event): void {
    this.operationFiltersService.change({ debtRole: this.valueOf(event) as DebtRole | '' });
  }

  private valueOf(event: Event): string {
    return (event.target as HTMLSelectElement).value;
  }
}
