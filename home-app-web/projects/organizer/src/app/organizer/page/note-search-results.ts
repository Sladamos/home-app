import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { catchError, debounceTime, map, of, switchMap } from 'rxjs';
import { TaskSearchService } from '../shared/task-search.service';
import { MarkedText } from './marked-text';
import { NotePageActionService } from './note-page-action.service';
import { NotePageApiService } from './note-page-api.service';
import { FoundNotePage } from './note-page-models';
import { NoteTreeService } from './note-tree.service';

const PAUSE_IN_TYPING_MILLIS = 200;

interface SearchAnswer {
  readonly found: readonly FoundNotePage[];
  readonly failed: boolean;
}

@Component({
  selector: 'app-note-search-results',
  imports: [MarkedText, TranslocoDirective],
  template: `
    @if (answer(); as answer) {
      <div class="note-results" *transloco="let t">
        @for (result of results(); track result.page.id) {
          <button
            type="button"
            class="note-result"
            data-testid="note-result"
            (click)="notePageActionService.open(result.page.id)"
          >
            @if (result.path) {
              <small>{{ result.path }}</small>
            }
            <b><app-marked-text [text]="notePageActionService.titleOf(result.page)" /></b>
            @if (result.excerpt) {
              <span><app-marked-text [text]="result.excerpt" /></span>
            }
          </button>
        } @empty {
          <div class="empty" role="status" data-testid="no-note-results">
            {{
              answer.failed
                ? t('organizer.error.offline')
                : t('organizer.calendar.nothingFound', { query: taskSearchService.searched() })
            }}
          </div>
        }
      </div>
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteSearchResults {
  private readonly notePageApiService = inject(NotePageApiService);
  private readonly noteTreeService = inject(NoteTreeService);
  protected readonly notePageActionService = inject(NotePageActionService);
  protected readonly taskSearchService = inject(TaskSearchService);

  protected readonly answer = toSignal<SearchAnswer>(
    toObservable(this.taskSearchService.searched).pipe(
      debounceTime(PAUSE_IN_TYPING_MILLIS),
      switchMap((text) =>
        this.notePageApiService.search(text).pipe(
          map((found) => ({ found, failed: false })),
          catchError(() => of({ found: [], failed: true })),
        ),
      ),
    ),
  );
  protected readonly results = computed(() =>
    (this.answer()?.found ?? []).flatMap(({ id, excerpt }) => {
      const page = this.noteTreeService.pageOf(id);
      const path = this.noteTreeService
        .pathOf(id)
        .map((parent) => this.notePageActionService.titleOf(parent))
        .join(' / ');
      return page ? [{ page, excerpt, path }] : [];
    }),
  );
}
