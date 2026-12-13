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
import { EXPENSE_PURPOSES, ExpenseKind } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { KIND_ICONS } from '../shared/finance-icon';
import { IconField } from '../shared/icon-field';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

@Component({
  selector: 'app-kind-form',
  imports: [AppIcon, FinanceModal, IconField, PurposeChips, TranslocoDirective],
  templateUrl: './kind-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class KindForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly kindId = input<string | null>(null);
  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly icons = KIND_ICONS;
  protected readonly draft = signal<ExpenseKind>({
    id: crypto.randomUUID(),
    name: '',
    icon: 'bag',
    purpose: 'MUST',
    archived: false,
  });
  private readonly start = signal<ExpenseKind>(this.draft());
  protected readonly submitted = signal(false);
  protected readonly error = computed(() => {
    const name = this.draft().name.trim().toLocaleLowerCase();
    if (!name) {
      return 'finance.error.name';
    }
    const others = this.financeService.kinds().filter((kind) => kind.id !== this.draft().id);
    const taken = others.some((kind) => kind.name.toLocaleLowerCase() === name);
    return taken ? 'finance.error.nameTaken' : null;
  });
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );
  protected readonly used = computed(() => this.financeService.kindUses(this.kindId() ?? '') > 0);

  ngOnInit(): void {
    const edited = this.financeService.kindOf(this.kindId() ?? '');
    if (edited) {
      this.draft.set(edited);
      this.start.set(edited);
    }
  }

  protected change(change: Partial<ExpenseKind>): void {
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
    const saving = this.financeService.saveKind({ ...draft, name: draft.name.trim() });
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected archive(): void {
    const before = this.start();
    const archiving = this.financeService.saveKind({ ...before, archived: true });
    this.financeSavingService.save(archiving, () =>
      this.closeWithUndo('finance.toast.archived', () => this.financeService.saveKind(before)),
    );
  }

  protected remove(): void {
    const before = this.start();
    const settings = {
      heroKinds: this.financeService.heroKinds(),
      monthlyLimits: this.financeService.monthlyLimits(),
    };
    const removing = this.financeService.removeKind(before.id);
    this.financeSavingService.save(removing, () =>
      this.closeWithUndo('finance.toast.removedItem', () =>
        this.financeService.bringBackKind(before, settings),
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
