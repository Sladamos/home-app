import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { BookApiService } from '../data/book-api.service';
import { AppIcon } from '@home-app/shell';
import { pictureOfData } from './picture-data';

type PasteState = 'idle' | 'loading' | 'failed';

const IMAGE_SEARCH = 'https://www.google.com/search?tbm=isch&q=';
const WEB_LINK = /^https?:\/\/\S+$/i;
const PICTURE_DATA = /^data:image\/[a-z+.-]+;base64,/i;

@Component({
  selector: 'app-cover-paste',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslocoDirective, AppIcon],
  templateUrl: './cover-paste.html',
})
export class CoverPaste {
  private readonly bookApiService = inject(BookApiService);
  private readonly translocoService = inject(TranslocoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly pasteField = viewChild<ElementRef<HTMLInputElement>>('pasteField');

  readonly searchWords = input.required<readonly (string | undefined)[]>();
  readonly picked = output<Blob>();

  protected readonly pasteState = signal<PasteState>('idle');
  protected readonly searchUrl = computed(() => {
    const coverWord = this.translocoService.translate('books.lookup.coverWord');
    const words = [...this.searchWords(), coverWord];
    const query = words.filter((word) => word && word.trim()).join(' ');
    return IMAGE_SEARCH + encodeURIComponent(query);
  });

  protected pasteCover(event: ClipboardEvent): void {
    const picture = Array.from(event.clipboardData?.files ?? []).find((file) =>
      file.type.startsWith('image/'),
    );
    if (picture) {
      event.preventDefault();
      this.use(picture);
      return;
    }
    const text = event.clipboardData?.getData('text/plain').trim() ?? '';
    if (WEB_LINK.test(text) || PICTURE_DATA.test(text)) {
      event.preventDefault();
      this.useLink(text);
    }
  }

  protected dropCover(event: DragEvent): void {
    event.preventDefault();
    const picture = Array.from(event.dataTransfer?.files ?? []).find((file) =>
      file.type.startsWith('image/'),
    );
    if (picture) {
      this.use(picture);
      return;
    }
    const link = event.dataTransfer?.getData('text/uri-list').split(/\r?\n/)[0]?.trim() ?? '';
    if (link) {
      this.useLink(link);
    }
  }

  protected submitLink(event: Event): void {
    event.preventDefault();
    const field = event.target as HTMLInputElement;
    this.useLink(field.value.trim());
  }

  private useLink(link: string): void {
    if (PICTURE_DATA.test(link)) {
      const picture = pictureOfData(link);
      if (picture) {
        this.use(picture);
      } else {
        this.pasteState.set('failed');
      }
      return;
    }
    if (!WEB_LINK.test(link)) {
      this.pasteState.set('failed');
      return;
    }
    this.pasteState.set('loading');
    this.bookApiService
      .linkedCover(link)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (picture) => this.use(picture),
        error: () => this.pasteState.set('failed'),
      });
  }

  private use(picture: Blob): void {
    this.pasteState.set('idle');
    const field = this.pasteField();
    if (field) {
      field.nativeElement.value = '';
    }
    this.picked.emit(picture);
  }
}
