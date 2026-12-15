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
import { FinanceApiService } from '../data/finance-api.service';
import { FinanceService } from '../data/finance.service';
import { FinanceIcon } from './finance-icon';
import { OwnIconService } from './own-icon.service';
import { PictureDataService } from './picture-data.service';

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
      <input
        class="icon-paste"
        autocomplete="off"
        data-testid="icon-paste"
        [attr.aria-label]="t('finance.ownIcon.paste')"
        [attr.placeholder]="t('finance.ownIcon.paste')"
        (paste)="paste($event)"
        (drop)="drop($event)"
        (dragover)="$event.preventDefault()"
        (keydown.enter)="submitLink($event)"
      />
      @if (loading()) {
        <span class="icon-note" role="status">{{ t('finance.ownIcon.loading') }}</span>
      }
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
  private readonly financeApiService = inject(FinanceApiService);
  private readonly pictureDataService = inject(PictureDataService);

  readonly icons = input.required<readonly string[]>();
  readonly chosen = model.required<string>();
  private readonly uploaded = signal<readonly string[]>([]);
  protected readonly unreadable = signal(false);
  protected readonly loading = signal(false);
  protected readonly ownIcons = computed(() => [
    ...new Set([...this.financeService.ownIcons(), ...this.uploaded()]),
  ]);

  protected async upload(field: HTMLInputElement): Promise<void> {
    const [file] = Array.from(field.files ?? []);
    field.value = '';
    if (file) {
      await this.use(file);
    }
  }

  protected paste(event: ClipboardEvent): void {
    const picture = this.pictureIn(event.clipboardData?.files);
    if (picture) {
      event.preventDefault();
      this.useAndClear(event, picture);
      return;
    }
    const text = event.clipboardData?.getData('text/plain').trim() ?? '';
    if (text) {
      event.preventDefault();
      this.useLink(event, text);
    }
  }

  protected drop(event: DragEvent): void {
    event.preventDefault();
    const picture = this.pictureIn(event.dataTransfer?.files);
    if (picture) {
      this.useAndClear(event, picture);
      return;
    }
    const link = event.dataTransfer?.getData('text/uri-list').split(/\r?\n/)[0]?.trim() ?? '';
    this.useLink(event, link);
  }

  protected submitLink(event: Event): void {
    event.preventDefault();
    this.useLink(event, (event.target as HTMLInputElement).value.trim());
  }

  private pictureIn(files: FileList | undefined): File | undefined {
    return Array.from(files ?? []).find((file) => file.type.startsWith('image/'));
  }

  private useLink(event: Event, link: string): void {
    const written = this.pictureDataService.pictureOf(link);
    if (written) {
      this.useAndClear(event, written);
      return;
    }
    if (!this.pictureDataService.isWebLink(link)) {
      this.unreadable.set(true);
      return;
    }
    this.unreadable.set(false);
    this.loading.set(true);
    this.financeApiService.linkedPicture(link).subscribe({
      next: (picture) => {
        this.loading.set(false);
        this.useAndClear(event, picture);
      },
      error: () => {
        this.loading.set(false);
        this.unreadable.set(true);
      },
    });
  }

  private useAndClear(event: Event, picture: Blob): void {
    (event.target as HTMLInputElement).value = '';
    void this.use(picture);
  }

  private async use(picture: Blob): Promise<void> {
    this.unreadable.set(false);
    try {
      const icon = await this.ownIconService.read(picture);
      this.uploaded.update((icons) => [...icons, icon]);
      this.chosen.set(icon);
    } catch {
      this.unreadable.set(true);
    }
  }
}
