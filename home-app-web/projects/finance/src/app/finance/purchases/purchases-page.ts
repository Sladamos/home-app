import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';
import { Purchase, PurchaseService } from './purchase.service';

const SHOWN_AT_ONCE = 50;

@Component({
  selector: 'app-purchases-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  templateUrl: './purchases-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PurchasesPage {
  private readonly purchaseService = inject(PurchaseService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly moneyService = inject(MoneyService);

  protected readonly searched = signal('');
  protected readonly searching = computed(() => this.searched().trim() !== '');
  private readonly limit = signal(SHOWN_AT_ONCE);
  protected readonly matching = computed(() => this.purchaseService.matching(this.searched()));
  protected readonly shown = computed(() => this.matching().slice(0, this.limit()));
  protected readonly sums = computed(() => this.purchaseService.sumsOf(this.matching()));

  protected search(text: string): void {
    this.searched.set(text);
    this.limit.set(SHOWN_AT_ONCE);
  }

  protected write(event: Event): void {
    this.search((event.target as HTMLInputElement).value);
  }

  protected clear(field: HTMLInputElement): void {
    this.search('');
    field.focus();
  }

  protected showMore(): void {
    this.limit.update((limit) => limit + SHOWN_AT_ONCE);
  }

  protected detailsOf({ name, kind, expense }: Purchase): string {
    const details = [expense.shop, expense.title, kind?.name];
    return [...new Set(details)].filter((detail) => detail && detail !== name).join(' · ');
  }
}
