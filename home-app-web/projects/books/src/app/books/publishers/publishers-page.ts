import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon, ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { BookApiService } from '../data/book-api.service';
import { PublisherView } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { ShelfService } from '../shelf/shelf.service';
import { BookPublisherService } from './book-publisher.service';
import { similarPublisherOf } from './publisher-match';

@Component({
  selector: 'app-publishers-page',
  imports: [AppIcon, RouterLink, TranslocoDirective],
  templateUrl: './publishers-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PublishersPage {
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookPublisherService = inject(BookPublisherService);
  private readonly shelfService = inject(ShelfService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly router = inject(Router);
  private readonly injector = inject(Injector);
  private readonly renameField = viewChild<ElementRef<HTMLInputElement>>('renameField');

  protected readonly publishers = signal<PublisherView[]>([]);
  protected readonly loaded = signal(false);
  protected readonly editing = signal<string | null>(null);
  protected readonly newName = signal('');
  protected readonly busy = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly canRename = computed(() => {
    const name = this.newName().trim();
    return !!name && name !== this.editing() && !this.busy();
  });

  constructor() {
    this.load();
  }

  protected similarTo(publisher: PublisherView): PublisherView | undefined {
    return similarPublisherOf(publisher, this.publishers());
  }

  protected othersThan(publisher: PublisherView): PublisherView[] {
    return this.publishers().filter((other) => other.name !== publisher.name);
  }

  protected showBooks(publisher: PublisherView): void {
    void this.router
      .navigateByUrl('/')
      .then(() => this.shelfService.changeSearch(publisher.name ?? ''));
  }

  protected startRenaming(publisher: PublisherView): void {
    this.problem.set(null);
    this.editing.set(publisher.name ?? null);
    this.newName.set(publisher.name ?? '');
    afterNextRender(() => this.renameField()?.nativeElement.focus(), { injector: this.injector });
  }

  protected cancelRenaming(): void {
    this.editing.set(null);
  }

  protected changeName(event: Event): void {
    this.newName.set((event.target as HTMLInputElement).value);
  }

  protected rename(publisher: PublisherView): void {
    if (!this.canRename()) {
      return;
    }
    this.save(publisher.name ?? '', this.newName().trim(), 'books.publishers.page.renamed');
  }

  protected chooseMergeTarget(publisher: PublisherView, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const target = this.publishers().find((other) => other.name === select.value);
    select.value = '';
    if (target) {
      this.askToMerge(publisher, target);
    }
  }

  protected askToMerge(publisher: PublisherView, into: PublisherView): void {
    const books = publisher.books ?? 0;
    this.confirmService.ask({
      titleKey: 'books.publishers.page.merge.title',
      textKey: this.localFormatService.pluralKey('books.publishers.page.merge.text', books),
      params: { count: books, from: publisher.name ?? '', into: into.name ?? '' },
      cancelKey: 'app.cancel',
      confirmKey: 'books.publishers.page.merge.ok',
      danger: false,
      onConfirm: () =>
        this.save(publisher.name ?? '', into.name ?? '', 'books.publishers.page.merged'),
    });
  }

  private save(from: string, to: string, messageKey: string): void {
    this.busy.set(true);
    this.bookApiService.renamePublisher(from, to).subscribe({
      next: () => {
        this.toastService.show({ messageKey, params: { from, to } });
        this.editing.set(null);
        this.busy.set(false);
        this.problem.set(null);
        this.load();
        this.bookPublisherService.load();
        this.shelfService.refresh();
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  private load(): void {
    this.bookApiService.publisherUsage().subscribe({
      next: (publishers) => {
        this.publishers.set(publishers);
        this.loaded.set(true);
      },
      error: (error: unknown) => {
        this.loaded.set(true);
        this.problem.set(messageKeyOf(error));
      },
    });
  }
}
