import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon, DateField, LocalFormatService, ToastService } from '@home-app/shell';
import { concat, forkJoin } from 'rxjs';
import { last } from 'rxjs/operators';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_PURPOSES, ExpensePart, ExpensePurpose, Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { DraftErrors } from '../dialog/operation-draft.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { QuickEntryService, QuickGroup } from './quick-entry.service';
import { TemplateSearchService } from './template-search.service';
import { AmountSum } from '../shared/amount-sum';

const MOST_USED_SHOWN = 6;

type QuickTextField = 'amount' | 'title' | 'shop' | 'fromId';

@Component({
  selector: 'app-quick-entry',
  imports: [AmountSum, AppIcon, DateField, FinanceIcon, PurposeChips, TranslocoDirective],
  templateUrl: './quick-entry.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class QuickEntry {
  private readonly financeService = inject(FinanceService);
  private readonly templateSearchService = inject(TemplateSearchService);
  protected readonly quickEntryService = inject(QuickEntryService);
  protected readonly financeSavingService = inject(FinanceSavingService);
  protected readonly moneyService = inject(MoneyService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly localFormatService = inject(LocalFormatService);

  private readonly line = viewChild<ElementRef<HTMLInputElement>>('line');
  private readonly submitted = signal(false);
  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly accounts = this.financeService.activeAccounts;
  protected readonly shops = this.financeService.shops;
  protected readonly kinds = computed(() =>
    [...this.financeService.activeKinds()].sort((first, second) =>
      first.name.localeCompare(second.name),
    ),
  );
  protected readonly errors = computed<DraftErrors>(() =>
    this.submitted() ? this.quickEntryService.errors() : {},
  );
  protected readonly allTemplatesShown = signal(false);
  protected readonly templateCount = computed(() => this.templateSearchService.mostUsed().length);
  protected readonly manySummary = computed(() => {
    const groups = this.quickEntryService.groups();
    const dates = new Set(groups.map(({ operation }) => operation.date));
    const [date] = [...dates];
    return {
      count: groups.length,
      date: dates.size === 1 ? this.localFormatService.longDate(date) : '',
      toFix: groups.filter(({ errors }) => Object.keys(errors).length > 0).length,
      total: groups.reduce((sum, { operation }) => sum + operation.amount, 0),
    };
  });
  protected readonly typing = computed(
    () => this.quickEntryService.started() && !this.quickEntryService.template(),
  );
  protected readonly manyTemplates = computed(
    () => !this.typing() && this.templateCount() > MOST_USED_SHOWN,
  );
  private readonly shownTemplates = computed(() => {
    if (this.typing()) {
      return this.templateSearchService.matching(this.quickEntryService.text());
    }
    const templates = this.templateSearchService.mostUsed();
    const chosen = this.quickEntryService.template();
    return templates.filter(
      (template, index) =>
        this.allTemplatesShown() || index < MOST_USED_SHOWN || template.id === chosen?.id,
    );
  });
  protected readonly templates = computed(() =>
    this.shownTemplates().map((template) => ({
      ...template,
      icon: this.financeService.kindOf(template.kindId)?.icon ?? 'bag',
    })),
  );

  protected write(event: Event): void {
    this.submitted.set(false);
    this.quickEntryService.write(this.valueOf(event));
  }

  protected correct(field: QuickTextField, event: Event): void {
    this.quickEntryService.correct({ [field]: this.valueOf(event) });
  }

  protected correctKind(event: Event): void {
    const kind = this.financeService.kindOf(this.valueOf(event));
    if (kind) {
      this.quickEntryService.correct({ kindId: kind.id, purpose: kind.purpose });
    }
  }

  protected use(templateId: string): void {
    this.unsavedChangesService.leave(this.quickEntryService.corrected(), () => {
      this.submitted.set(false);
      this.quickEntryService.use(templateId);
      this.focusLine();
    });
  }

  protected useFirst(event: Event): void {
    const [first] = this.templates();
    if (this.typing() && first) {
      event.preventDefault();
      this.use(first.id);
    }
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.quickEntryService.changed(), () => this.startAgain());
  }

  protected save(event: Event): void {
    event.preventDefault();
    if (!this.quickEntryService.started()) {
      this.focusLine();
      return;
    }
    if (this.quickEntryService.many()) {
      this.saveMany();
      return;
    }
    this.submitted.set(true);
    if (Object.keys(this.quickEntryService.errors()).length > 0) {
      return;
    }
    const operation = this.quickEntryService.operation();
    const saving = this.financeService.saveOperation(operation);
    this.financeSavingService.save(saving, () => {
      this.startAgain();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected problemOf(group: QuickGroup): string {
    const [field] = Object.keys(group.errors);
    return field ? `finance.quick.missing.${field}` : '';
  }

  protected detailsOf(group: QuickGroup): string {
    const { operation } = group;
    const kinds = [...new Set(operation.parts.map((part) => this.kindName(part.kindId)))];
    const account = this.financeService.accountOf(operation.fromId)?.name ?? '';
    const date = this.localFormatService.shortDate(operation.date);
    return [kinds.join(', '), account, date].filter((detail) => detail).join(' · ');
  }

  protected titleOf(group: QuickGroup): string {
    const { operation } = group;
    return operation.title || operation.shop || this.kindName(operation.parts[0]?.kindId ?? '');
  }

  protected iconOf(group: QuickGroup): string {
    const [first] = group.items;
    return this.financeService.kindOf(first.expense.kindId)?.icon ?? 'bag';
  }

  protected purposesOf(group: QuickGroup): readonly ExpensePurpose[] {
    return [
      ...new Set(
        group.items.map(({ expense }) => expense.purpose).filter((purpose) => purpose !== ''),
      ),
    ];
  }

  protected partText(part: ExpensePart): string {
    const name = part.name || this.kindName(part.kindId);
    return `${name} ${this.moneyService.text(part.amount)}`;
  }

  private kindName(kindId: string): string {
    return this.financeService.kindOf(kindId)?.name ?? '';
  }

  protected countText(count: number): string {
    return this.localFormatService.pluralKey('finance.quick.expenses', count);
  }

  private saveMany(): void {
    const { count, toFix } = this.manySummary();
    if (count === 0 || toFix > 0) {
      return;
    }
    const operations = this.quickEntryService.groups().map(({ operation }) => operation);
    const saving = concat(
      ...operations.map((operation) => this.financeService.saveOperation(operation)),
    ).pipe(last());
    this.financeSavingService.save(saving, () => {
      this.startAgain();
      this.toastService.show({
        messageKey: this.localFormatService.pluralKey('finance.quick.saved', count),
        params: { count },
        undo: () => this.removeAll(operations),
      });
    });
  }

  private removeAll(operations: readonly Operation[]): void {
    const removing = forkJoin(
      operations.map((operation) => this.financeService.removeOperation(operation.id)),
    );
    this.financeSavingService.save(removing, () => undefined);
  }

  private startAgain(): void {
    this.submitted.set(false);
    this.quickEntryService.clear();
    this.focusLine();
  }

  private focusLine(): void {
    this.line()?.nativeElement.focus();
  }

  private valueOf(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }
}
