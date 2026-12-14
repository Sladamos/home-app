import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_PURPOSES } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { DraftErrors } from '../dialog/operation-draft.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { QuickEntryService } from './quick-entry.service';
import { TemplateSearchService } from './template-search.service';

const MOST_USED_SHOWN = 6;

type QuickTextField = 'amount' | 'title' | 'shop' | 'fromId';

@Component({
  selector: 'app-quick-entry',
  imports: [DateField, FinanceIcon, PurposeChips, TranslocoDirective],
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
