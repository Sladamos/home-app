import {
  ChangeDetectionStrategy,
  Component,
  DOCUMENT,
  OnDestroy,
  computed,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { NoteIcon } from './note-icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { map } from 'rxjs';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { TOP } from './note-page-models';
import { NotePageView } from './note-page-view';
import { NotePageWritingService } from './note-page-writing.service';
import { NoteSearchResults } from './note-search-results';
import { NoteTree } from './note-tree';
import { NoteTreeService } from './note-tree.service';

const ROOM_FOR_TREE = '(min-width: 901px)';

@Component({
  selector: 'app-note-pages-page',
  imports: [NoteIcon, NotePageView, NoteSearchResults, NoteTree, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search labelKey="organizer.page.search" />
    <div
      class="note-pages"
      [class.with-tree]="treeShown()"
      [class.searching]="taskSearchService.searched()"
    >
      @if (treeShown()) {
        <app-note-tree [openId]="taskSearchService.searched() ? '' : (openPage()?.id ?? '')" />
      }
      <div class="note-page">
        @if (taskSearchService.searched()) {
          <app-note-search-results />
        }
        @if (openPage(); as page) {
          <div class="open-page" [hidden]="taskSearchService.searched()">
            <app-note-page-view
              [page]="page"
              [treeShown]="treeShown()"
              (treeToggled)="toggleTree()"
            />
          </div>
        } @else if (!taskSearchService.searched()) {
          <ng-container *transloco="let t">
            <div class="page-bar">
              <button
                type="button"
                class="icon-btn"
                data-testid="toggle-tree"
                [attr.aria-expanded]="treeShown()"
                [attr.aria-label]="t('organizer.page.list')"
                [attr.title]="t('organizer.page.list')"
                (click)="toggleTree()"
              >
                <app-note-icon name="panel" />
              </button>
            </div>
            <div class="empty" data-testid="no-pages">{{ t('organizer.page.none') }}</div>
          </ng-container>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotePagesPage implements OnDestroy {
  private readonly noteTreeService = inject(NoteTreeService);
  private readonly notePageWritingService = inject(NotePageWritingService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);
  protected readonly taskSearchService = inject(TaskSearchService);

  private readonly askedId = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(map((params) => params.get('page') ?? '')),
    { initialValue: '' },
  );

  protected readonly treeShown = signal(this.hasRoomForTree());
  protected readonly openPage = computed(() => this.noteTreeService.pageOf(this.askedId()));
  private readonly openId = computed(() => this.openPage()?.id ?? '');
  private readonly firstId = computed(() => this.noteTreeService.subpagesOf(TOP).at(0)?.id ?? '');

  constructor() {
    effect(() => {
      const openId = this.openId();
      const firstId = this.firstId();
      untracked(() => this.show(openId, firstId));
    });
  }

  ngOnDestroy(): void {
    this.notePageWritingService.close();
  }

  protected toggleTree(): void {
    this.treeShown.update((shown) => !shown);
  }

  private show(openId: string, firstId: string): void {
    if (!openId) {
      this.notePageWritingService.close();
      if (firstId && !this.router.currentNavigation()) {
        const queryParams = { page: firstId };
        void this.router.navigate(['/notes'], { queryParams, replaceUrl: true });
      }
      return;
    }
    if (openId !== this.notePageWritingService.written()?.id) {
      this.noteTreeService.reveal(openId);
      this.treeShown.update((shown) => shown && this.hasRoomForTree());
      void this.notePageWritingService.open(openId);
    }
  }

  private hasRoomForTree(): boolean {
    return !!this.document.defaultView?.matchMedia(ROOM_FOR_TREE).matches;
  }
}
