import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { IsbnCandidates, IsbnCandidatesQuery } from '../data/book-models';
import { BookDraft, splitList } from '../dialog/book-draft';

type CandidatesState = 'loading' | 'ready' | 'failed';

const YEAR = /^\d{4}$/;

@Component({
  selector: 'app-isbn-candidates-panel',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  templateUrl: './isbn-candidates-panel.html',
  host: { '(click)': 'onScrimClick($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IsbnCandidatesPanel implements OnInit {
  readonly draft = input.required<BookDraft>();
  readonly chosen = output<string>();
  readonly closed = output();

  private readonly bookApiService = inject(BookApiService);

  protected readonly state = signal<CandidatesState>('loading');
  protected readonly found = signal<IsbnCandidates | null>(null);
  protected readonly candidates = computed(() => this.found()?.candidates ?? []);
  protected readonly sources = computed(() => this.found()?.sources ?? []);

  ngOnInit(): void {
    const query = this.queryOf(this.draft());
    this.bookApiService.isbnCandidates(query).subscribe({
      next: (found) => {
        this.found.set(found);
        this.state.set('ready');
      },
      error: () => this.state.set('failed'),
    });
  }

  protected choose(isbn: string | undefined): void {
    if (isbn) {
      this.chosen.emit(isbn);
    }
  }

  protected close(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();
    this.closed.emit();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('lookup-scrim')) {
      this.close(event);
    }
  }

  private queryOf(draft: BookDraft): IsbnCandidatesQuery {
    const author = draft.authorship === 'NAMED' ? splitList(draft.authors)[0] : undefined;
    const year = draft.publicationYear.trim();
    return {
      title: draft.title.trim(),
      author,
      publisher: draft.publisher.trim(),
      year: YEAR.test(year) ? Number(year) : undefined,
    };
  }
}
