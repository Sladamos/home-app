import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import {
  EXPENSE_MARKERS,
  EXPENSE_PURPOSES,
  ExpenseMarker,
  INCOME_SOURCES,
  IncomeSource,
  OPERATION_TYPES,
  OperationType,
  PURPOSES,
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceModal } from '../shared/finance-modal';
import { MoneyService } from '../shared/money.service';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { FinanceDialogService } from './finance-dialog.service';
import {
  DraftErrors,
  OperationDraft,
  OperationDraftService,
  PartDraft,
} from './operation-draft.service';

type TextField = 'amount' | 'title' | 'description' | 'shop' | 'fromId' | 'toId';

@Component({
  selector: 'app-operation-form',
  imports: [AppIcon, DateField, FinanceModal, TranslocoDirective],
  templateUrl: './operation-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationForm implements OnInit {
  protected readonly financeService = inject(FinanceService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly operationDraftService = inject(OperationDraftService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly operationId = input<string | null>(null);
  private readonly newOperationId = crypto.randomUUID();

  protected readonly types = OPERATION_TYPES;
  protected readonly purposes = PURPOSES;
  protected readonly expensePurposes = EXPENSE_PURPOSES;
  protected readonly sources = INCOME_SOURCES;
  protected readonly markers = EXPENSE_MARKERS;

  protected readonly draft = signal<OperationDraft>(this.operationDraftService.empty('EXPENSE'));
  private readonly start = signal<OperationDraft>(this.draft());
  protected readonly submitted = signal(false);
  private readonly allErrors = computed(() => this.operationDraftService.errors(this.draft()));
  protected readonly errors = computed<DraftErrors>(() =>
    this.submitted() ? this.allErrors() : {},
  );
  protected readonly rest = computed(() => this.operationDraftService.restOf(this.draft()));
  protected readonly restPartId = computed(() =>
    this.operationDraftService.restPartId(this.draft()),
  );
  protected readonly changed = computed(() =>
    this.operationDraftService.changed(this.draft(), this.start()),
  );
  protected readonly accounts = computed(() => {
    const chosen = [this.start().fromId, this.start().toId];
    return this.financeService
      .accounts()
      .filter((account) => !account.archived || chosen.includes(account.id));
  });
  protected readonly kinds = computed(() => {
    const chosen = this.start().parts.map((part) => part.kindId);
    return this.financeService.kinds().filter((kind) => !kind.archived || chosen.includes(kind.id));
  });
  ngOnInit(): void {
    const edited = this.financeService.operationOf(this.operationId() ?? '');
    if (edited) {
      this.draft.set(this.operationDraftService.of(edited));
      this.start.set(this.draft());
    }
  }

  protected changeType(type: OperationType): void {
    const clean = this.operationDraftService.empty(type);
    const { fromId, toId } = clean;
    this.start.set(clean);
    this.draft.update((draft) => ({ ...draft, type, fromId, toId }));
    this.submitted.set(false);
  }

  protected changeText(field: TextField, event: Event): void {
    const { value } = event.target as HTMLInputElement;
    this.draft.update((draft) => ({ ...draft, [field]: value }));
  }

  protected change(change: Partial<OperationDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeSource(event: Event): void {
    this.change({ source: (event.target as HTMLSelectElement).value as IncomeSource });
  }

  protected toggleMarker(marker: ExpenseMarker): void {
    const chosen = this.draft().markers;
    const markers = this.markers.filter((candidate) =>
      candidate === marker ? !chosen.includes(marker) : chosen.includes(candidate),
    );
    this.change({ markers });
  }

  protected changePart(id: string, change: Partial<PartDraft>): void {
    const parts = this.draft().parts.map((part) =>
      part.id === id ? { ...part, ...change } : part,
    );
    this.change({ parts });
  }

  protected changePartText(id: string, field: 'name' | 'amount', event: Event): void {
    this.changePart(id, { [field]: (event.target as HTMLInputElement).value });
  }

  protected changePartKind(id: string, event: Event): void {
    const kind = this.financeService.kindOf((event.target as HTMLSelectElement).value);
    if (kind) {
      this.changePart(id, { kindId: kind.id, purpose: kind.purpose });
    }
  }

  protected addPart(): void {
    this.change({ parts: [...this.draft().parts, this.operationDraftService.emptyPart()] });
  }

  protected removePart(id: string): void {
    const parts = this.draft().parts.filter((part) => part.id !== id);
    this.change({ parts: parts.length === 1 ? [{ ...parts[0], amount: '' }] : parts });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.allErrors()).length > 0) {
      return;
    }
    const id = this.operationId() ?? this.newOperationId;
    const operation = this.operationDraftService.operation(this.draft(), id);
    const saving = this.financeService.saveOperation(operation);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }
}
