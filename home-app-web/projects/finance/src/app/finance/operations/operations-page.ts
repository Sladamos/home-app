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
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { OperationFiltersService, OperationShelf } from './operation-filters.service';
import { PeriodPicker } from '../period/period-picker';

@Component({
  selector: 'app-operations-page',
  imports: [AppIcon, CdkDrag, CdkDropList, FinanceIcon, PeriodPicker, TranslocoDirective],
  templateUrl: './operations-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationsPage implements OnDestroy {
  protected readonly financeService = inject(FinanceService);
  protected readonly operationFiltersService = inject(OperationFiltersService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  private readonly financeSavingService = inject(FinanceSavingService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly moneyService = inject(MoneyService);
  private readonly injector = inject(Injector);
  private readonly headerToolsService = inject(HeaderToolsService);
  private readonly tools = viewChild.required<TemplateRef<unknown>>('tools');

  protected readonly dragDelay = { touch: 250, mouse: 0 };
  protected readonly purposes = PURPOSES;
  protected readonly markers = EXPENSE_MARKERS;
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

  protected titleOf(operation: Operation): string {
    return operation.title || this.accountsOf(operation);
  }

  protected accountsOf(operation: Operation): string {
    const names = [operation.fromId, operation.toId]
      .map((id) => this.financeService.accountOf(id)?.name)
      .filter(Boolean);
    return names.join(' → ');
  }

  protected kindNamesOf(operation: Operation): string {
    const names = operation.parts.map((part) => this.financeService.kindOf(part.kindId)?.name);
    return [...new Set(names)].join(', ');
  }

  protected detailsOf(operation: Operation): string {
    const accounts =
      operation.type === 'TRANSFER' && !operation.title ? '' : this.accountsOf(operation);
    return [operation.shop, this.kindNamesOf(operation), accounts].filter(Boolean).join(' · ');
  }

  protected iconOf(operation: Operation): string {
    if (operation.type === 'INCOME') {
      return 'in';
    }
    if (operation.type === 'TRANSFER') {
      return 'swap';
    }
    const kinds = new Set(operation.parts.map((part) => part.kindId));
    const kind = this.financeService.kindOf(operation.parts[0].kindId);
    return kinds.size === 1 && kind ? kind.icon : 'bag';
  }

  protected purposeOf(operation: Operation): Purpose | 'MIXED' | null {
    if (operation.type === 'TRANSFER') {
      return null;
    }
    if (operation.type === 'INCOME') {
      return operation.purpose === 'UNKNOWN' ? null : operation.purpose;
    }
    const purposes = new Set(operation.parts.map((part) => part.purpose));
    return purposes.size > 1 ? 'MIXED' : operation.parts[0].purpose;
  }

  protected amountOf(operation: Operation): string {
    const text = this.moneyService.text(this.operationFiltersService.matchingAmount(operation));
    const signs = { INCOME: '+', EXPENSE: '−', TRANSFER: '' };
    return `${signs[operation.type]}${text}`;
  }

  protected partial(operation: Operation): boolean {
    return this.operationFiltersService.matchingAmount(operation) !== operation.amount;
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

  private valueOf(event: Event): string {
    return (event.target as HTMLSelectElement).value;
  }
}
