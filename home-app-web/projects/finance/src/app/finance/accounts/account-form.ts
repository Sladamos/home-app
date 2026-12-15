import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { ACCOUNT_TYPES, Account } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { ACCOUNT_ICONS } from '../shared/finance-icon';
import { IconField } from '../shared/icon-field';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

@Component({
  selector: 'app-account-form',
  imports: [AppIcon, FinanceModal, IconField, TranslocoDirective],
  templateUrl: './account-form.html',
  styles: `
    .problem {
      margin: 0;
      color: var(--danger);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AccountForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly accountId = input<string | null>(null);
  protected readonly types = ACCOUNT_TYPES;
  protected readonly icons = ACCOUNT_ICONS;
  protected readonly draft = signal<Account>({
    id: crypto.randomUUID(),
    name: '',
    icon: 'bank',
    type: 'CURRENT',
    archived: false,
  });
  private readonly start = signal<Account>(this.draft());
  protected readonly submitted = signal(false);
  protected readonly error = computed(() => {
    const name = this.draft().name.trim().toLocaleLowerCase();
    if (!name) {
      return 'finance.error.name';
    }
    const others = this.financeService
      .accounts()
      .filter((account) => account.id !== this.draft().id);
    const taken = others.some((account) => account.name.toLocaleLowerCase() === name);
    return taken ? 'finance.error.nameTaken' : null;
  });
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );
  protected readonly used = computed(
    () => this.financeService.accountUses(this.accountId() ?? '') > 0,
  );
  protected readonly archiving = signal(false);
  protected readonly recurringTitles = computed(() =>
    [...this.financePlanService.recurringExpenses(), ...this.financePlanService.recurringIncomes()]
      .filter((recurring) => recurring.accountId === this.accountId())
      .map((recurring) => recurring.title)
      .join(', '),
  );

  ngOnInit(): void {
    const edited = this.financeService.accountOf(this.accountId());
    if (edited) {
      this.draft.set(edited);
      this.start.set(edited);
    }
  }

  protected change(change: Partial<Account>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeName(event: Event): void {
    this.change({ name: (event.target as HTMLInputElement).value });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (this.error()) {
      return;
    }
    const draft = this.draft();
    const saving = this.financeService.saveAccount({ ...draft, name: draft.name.trim() });
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected archive(): void {
    this.archiving.set(true);
    if (this.recurringTitles()) {
      return;
    }
    const before = this.start();
    const archiving = this.financeService.saveAccount({ ...before, archived: true });
    this.financeSavingService.save(archiving, () =>
      this.closeWithUndo('finance.toast.archived', () => this.financeService.saveAccount(before)),
    );
  }

  protected remove(): void {
    const before = this.start();
    const order = this.financeService.accounts().map((account) => account.id);
    const removing = this.financeService.removeAccount(before.id);
    this.financeSavingService.save(removing, () =>
      this.closeWithUndo('finance.toast.removedItem', () =>
        this.financeService.bringBackAccount(before, order),
      ),
    );
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private closeWithUndo(messageKey: string, undo: () => Observable<unknown>): void {
    this.financeDialogService.close();
    this.toastService.show({
      messageKey,
      params: { name: this.start().name },
      undo: () => this.financeSavingService.save(undo(), () => undefined),
    });
  }
}
