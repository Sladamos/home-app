import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  model,
  signal,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceService } from '../data/finance.service';
import { FinanceIcon } from './finance-icon';
import { OwnIconService } from './own-icon.service';

@Component({
  selector: 'app-icon-field',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  template: `
    <div class="icons" role="group" *transloco="let t" [attr.aria-label]="t('finance.field.icon')">
      @for (icon of icons(); track icon) {
        <button
          type="button"
          [attr.data-testid]="'icon-' + icon"
          [attr.aria-label]="t('finance.icon.' + icon)"
          [attr.title]="t('finance.icon.' + icon)"
          [attr.aria-pressed]="chosen() === icon"
          (click)="chosen.set(icon)"
        >
          <app-finance-icon [name]="icon" />
        </button>
      }
      @for (icon of ownIcons(); track icon) {
        <button
          type="button"
          class="own"
          data-testid="own-icon"
          [attr.aria-label]="t('finance.ownIcon.name', { number: $index + 1 })"
          [attr.aria-pressed]="chosen() === icon"
          (click)="chosen.set(icon)"
        >
          <app-finance-icon [name]="icon" />
        </button>
      }
      <button type="button" class="upload" data-testid="icon-upload" (click)="file.click()">
        <app-icon name="plus" />{{ t('finance.ownIcon.upload') }}
      </button>
      <input
        #file
        type="file"
        accept="image/*"
        hidden
        data-testid="icon-file"
        (change)="upload(file)"
      />
      @if (unreadable()) {
        <span class="icon-problem" role="alert">{{ t('finance.ownIcon.unreadable') }}</span>
      }
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IconField {
  private readonly financeService = inject(FinanceService);
  private readonly ownIconService = inject(OwnIconService);

  readonly icons = input.required<readonly string[]>();
  readonly chosen = model.required<string>();
  private readonly uploaded = signal<readonly string[]>([]);
  protected readonly unreadable = signal(false);
  protected readonly ownIcons = computed(() => [
    ...new Set([...this.financeService.ownIcons(), ...this.uploaded()]),
  ]);

  protected async upload(field: HTMLInputElement): Promise<void> {
    const [file] = Array.from(field.files ?? []);
    field.value = '';
    if (!file) {
      return;
    }
    this.unreadable.set(false);
    try {
      const icon = await this.ownIconService.read(file);
      this.uploaded.update((icons) => [...icons, icon]);
      this.chosen.set(icon);
    } catch {
      this.unreadable.set(true);
    }
  }
}
