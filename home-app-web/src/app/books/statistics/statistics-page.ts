import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  OnInit,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { A11yModule } from '@angular/cdk/a11y';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import {
  AwardView,
  MonthAwardsView,
  ReadBookView,
  ReadingStatisticsView,
  ReadingTimelinePoint,
} from '../../api/books';
import { ClockService } from '../../core/clock.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { BookApiService } from '../data/book-api.service';
import { BookDialogService } from '../dialog/book-dialog.service';
import { messageKeyOf } from '../data/problem-message';
import { AppIcon } from '../../shared/app-icon';
import { BookCover } from '../shared/book-cover';
import { BookLoader } from '../shared/book-loader';
import { PendingChangesService } from '../shared/pending-changes.service';
import { ReadingPace, StatisticsApiService } from './statistics-api.service';

type Period = number | 'all';
type BarMode = 'books' | 'pages' | 'hours';
type Choosing = { readonly month: number } | { readonly year: number };

interface Bar {
  readonly label: string;
  readonly value: number;
  readonly period: number;
}

interface Slice {
  readonly key: string;
  readonly name: string | null;
  readonly other: boolean;
  readonly count: number;
  readonly color: string;
  readonly path: string;
}

interface MonthPick {
  readonly month: number;
  readonly award: AwardView | undefined;
  readonly books: ReadBookView[];
  readonly tied: number;
  readonly topRating: number;
  readonly future: boolean;
}

interface ChallengeDraft {
  readonly books: string;
  readonly pages: string;
}

const SERIES_COLORS = ['#338ced', '#e76624', '#00a888', '#d28e05', '#e24d8b', '#0aac23'];
const OTHER_COLOR = '#5d5670';
const OTHER_KEY = '\u0000other';
const MONTHS = Array.from({ length: 12 }, (_, index) => index + 1);
const STARS = [1, 2, 3, 4, 5];
const WHOLE_NUMBER = /^\d+$/;

@Component({
  selector: 'app-statistics-page',
  imports: [A11yModule, AppIcon, BookCover, BookLoader, RouterLink, TranslocoDirective],
  templateUrl: './statistics-page.html',
  host: {
    '(window:beforeunload)': 'warnBeforeUnload($event)',
    '(click)': 'onScrimClick($event)',
    '(document:keydown.escape)': 'onEscape($event)',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StatisticsPage implements OnInit, OnDestroy {
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly statisticsApiService = inject(StatisticsApiService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookDialogService = inject(BookDialogService);
  private readonly translocoService = inject(TranslocoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly pendingChangesService = inject(PendingChangesService);
  private readonly today = inject(ClockService).now();

  protected readonly months = MONTHS;
  protected readonly barModes: readonly BarMode[] = ['books', 'pages', 'hours'];
  protected readonly paces: readonly ReadingPace[] = ['SLOW', 'AVERAGE', 'FAST'];
  protected readonly choosingPace = signal(false);
  protected readonly currentYear = this.today.getFullYear();
  private readonly currentMonth = this.today.getMonth() + 1;

  protected readonly period = signal<Period>(this.currentYear);
  protected readonly statistics = signal<ReadingStatisticsView | null>(null);
  protected readonly loading = signal(true);
  protected readonly problem = signal<string | null>(null);
  protected readonly barMode = signal<BarMode>('books');
  protected readonly chosenMonth = signal(this.currentMonth);
  protected readonly hoveredSlice = signal<string | null>(null);
  protected readonly choosing = signal<Choosing | null>(null);
  protected readonly saving = signal(false);
  protected readonly challengeDraft = signal<ChallengeDraft | null>(null);
  protected readonly challengeProblem = signal<string | null>(null);

  protected readonly years = computed(() => this.statistics()?.years ?? [this.currentYear]);
  protected readonly shownYear = computed(() => {
    const period = this.period();
    return period === 'all' ? this.currentYear : period;
  });
  protected readonly totals = computed(() => {
    const totals = this.statistics()?.totals;
    const minutes = totals?.minutes ?? 0;
    return {
      books: totals?.books ?? 0,
      pages: totals?.pages ?? 0,
      hours: Math.round(minutes / 60),
      perDay: totals?.minutesPerDay ?? 0,
    };
  });
  protected readonly previous = computed(() => this.statistics()?.previousYear ?? null);
  protected readonly perYear = computed(
    () => this.totals().books / Math.max(1, this.years().length),
  );
  protected readonly highlights = computed(() => this.statistics()?.highlights ?? []);
  protected readonly recent = computed(() => this.statistics()?.recent ?? []);

  protected readonly bars = computed<Bar[]>(() => {
    const timeline = this.statistics()?.timeline ?? [];
    const byYear = this.period() === 'all';
    return timeline.map((point) => ({
      period: point.period ?? 0,
      label: byYear
        ? String(point.period)
        : this.localFormatService.shortMonthName(point.period ?? 1),
      value: this.valueOf(point),
    }));
  });
  protected readonly barMax = computed(() => Math.max(1, ...this.bars().map((bar) => bar.value)));
  protected readonly barTicks = computed(() => {
    const max = this.barMax();
    const step = this.niceStep(max / 4);
    return [0, 1, 2, 3, 4].map((tick) => tick * step).filter((tick) => tick <= max * 1.15);
  });
  protected readonly barScale = computed(() => {
    const ticks = this.barTicks();
    return Math.max(ticks[ticks.length - 1], this.barMax()) * 1.12;
  });

  protected readonly slices = computed<Slice[]>(() => {
    const genres = this.statistics()?.genres ?? [];
    const total = genres.reduce((sum, genre) => sum + (genre.books ?? 0), 0);
    const top = genres.slice(0, SERIES_COLORS.length);
    const rest = genres
      .slice(SERIES_COLORS.length)
      .reduce((sum, genre) => sum + (genre.books ?? 0), 0);
    const named = top.map((genre, index) => ({
      key: genre.genre ?? '',
      name: genre.genre ?? null,
      other: false,
      count: genre.books ?? 0,
      color: genre.genre ? SERIES_COLORS[index] : OTHER_COLOR,
    }));
    const all = rest
      ? [...named, { key: OTHER_KEY, name: null, other: true, count: rest, color: OTHER_COLOR }]
      : named;
    let angle = 0;
    return all.map((slice) => {
      const sweep = (slice.count / Math.max(1, total)) * Math.PI * 2;
      const path = this.arc(angle, angle + sweep);
      angle += sweep;
      return { ...slice, path };
    });
  });
  protected readonly hovered = computed(() =>
    this.slices().find((slice) => slice.key === this.hoveredSlice()),
  );

  protected readonly challenge = computed(() => {
    const challenge = this.statistics()?.challenge;
    const goal = challenge?.goalBooks ?? null;
    const done = challenge?.books ?? 0;
    const planned = challenge?.plannedBooks ?? 0;
    return {
      year: challenge?.year ?? this.shownYear(),
      goal,
      pageGoal: challenge?.goalPages ?? null,
      done,
      pages: challenge?.pages ?? 0,
      running: challenge?.running ?? false,
      planned,
      plannedShare: goal ? Math.min(1, planned / goal) : 0,
      doneShare: goal ? Math.min(1, done / goal) : 0,
      ahead: done - planned,
      forecast: challenge?.forecastBooks ?? 0,
      left: Math.max(0, (goal ?? 0) - done),
      past: (challenge?.past ?? []).map((past) => ({
        year: past.year ?? 0,
        goal: past.goalBooks ?? null,
        done: past.books ?? 0,
        won: !!past.goalBooks && (past.books ?? 0) >= past.goalBooks,
      })),
    };
  });
  protected readonly streak = computed(() => this.statistics()?.streak?.current ?? 0);

  protected readonly monthPicks = computed<MonthPick[]>(() => {
    const months = this.statistics()?.awards?.months ?? [];
    return months.map((month) => this.monthPick(month));
  });
  protected readonly bookOfYear = computed(() => this.statistics()?.awards?.bookOfYear);
  protected readonly yearCandidates = computed(() =>
    this.monthPicks().flatMap((pick) =>
      pick.books.filter((book) => book.id === pick.award?.bookId),
    ),
  );
  protected readonly candidates = computed(() => {
    const choosing = this.choosing();
    if (choosing === null) {
      return [];
    }
    if ('year' in choosing) {
      return this.yearCandidates();
    }
    return this.monthPicks()[choosing.month - 1]?.books ?? [];
  });
  protected readonly chosenId = computed(() => {
    const choosing = this.choosing();
    if (choosing === null) {
      return undefined;
    }
    if ('year' in choosing) {
      return this.bookOfYear()?.bookId;
    }
    return this.monthPicks()[choosing.month - 1]?.award?.bookId;
  });

  protected readonly monthSummary = computed(() => {
    const pick = this.monthPicks()[this.chosenMonth() - 1];
    const books = pick?.books ?? [];
    const minutes = books.reduce((sum, book) => sum + (book.minutes ?? 0), 0);
    return {
      pick,
      books,
      count: books.length,
      pages: books.reduce((sum, book) => sum + (book.pages ?? 0), 0),
      hours: Math.round(minutes / 60),
    };
  });

  protected readonly ratings = computed(() => {
    const summary = this.statistics()?.ratings;
    const rows = (summary?.counts ?? []).map((row) => ({
      stars: row.stars ?? 0,
      count: row.books ?? 0,
    }));
    return {
      rows,
      max: Math.max(1, ...rows.map((row) => row.count)),
      average: summary?.average ?? null,
    };
  });
  protected readonly authors = computed(() => {
    const authors = this.statistics()?.authors ?? [];
    const max = Math.max(1, authors[0]?.books ?? 1);
    return authors.map((author) => ({
      name: author.author ?? '',
      count: author.books ?? 0,
      share: (author.books ?? 0) / max,
    }));
  });

  ngOnInit(): void {
    this.load();
    this.bookDialogService.closings
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.load());
  }

  ngOnDestroy(): void {
    this.pendingChangesService.mark(null);
  }

  protected choose(period: Period): void {
    if (this.period() === period) {
      return;
    }
    this.period.set(period);
    this.load();
  }

  protected chooseMonth(month: number): void {
    if (month >= 1 && month <= 12) {
      this.chosenMonth.set(month);
    }
  }

  protected chooseMonthOf(event: Event): void {
    this.chooseMonth(Number((event.target as HTMLSelectElement).value));
  }

  protected openMonthChooser(month: number): void {
    this.chooseMonth(month);
    this.choosing.set({ month });
  }

  protected openYearChooser(): void {
    this.choosing.set({ year: this.shownYear() });
  }

  protected closeChooser(): void {
    this.choosing.set(null);
  }

  protected chooserMonth(): number | null {
    const choosing = this.choosing();
    return choosing !== null && 'month' in choosing ? choosing.month : null;
  }

  protected pick(book: ReadBookView): void {
    const choosing = this.choosing();
    if (choosing === null) {
      return;
    }
    if ('year' in choosing) {
      this.save(this.statisticsApiService.chooseYearBook(choosing.year, book.id ?? ''));
      return;
    }
    this.chooseForMonth(choosing.month, book);
  }

  protected chooseForMonth(month: number, book: ReadBookView): void {
    this.save(this.statisticsApiService.chooseMonthBook(this.monthKeyOf(month), book.id ?? ''));
  }

  protected monthTitleOf(month: number): string {
    return this.localFormatService.monthTitle(this.monthKeyOf(month));
  }

  protected choosePace(pace: ReadingPace): void {
    this.saving.set(true);
    this.statisticsApiService.changePace(pace).subscribe({
      next: () => {
        this.saving.set(false);
        this.choosingPace.set(false);
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.choosingPace.set(false);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  protected openChallenge(): void {
    const challenge = this.challenge();
    this.challengeProblem.set(null);
    this.challengeDraft.set({
      books: challenge.goal === null ? '' : String(challenge.goal),
      pages: challenge.pageGoal === null ? '' : String(challenge.pageGoal),
    });
  }

  protected editChallenge(field: keyof ChallengeDraft, event: Event): void {
    const value = (event.target as HTMLInputElement).value.trim();
    const draft = this.challengeDraft();
    if (draft === null) {
      return;
    }
    const changed = { ...draft, [field]: value };
    this.challengeDraft.set(changed);
    this.pendingChangesService.mark(
      this.challengeChanged(changed)
        ? {
            textKey: 'books.statistics.challenge.discard',
            backKey: 'books.statistics.challenge.back',
            discard: () => this.challengeDraft.set(null),
          }
        : null,
    );
  }

  protected closeChallenge(): void {
    void this.pendingChangesService.leave().then((left) => {
      if (left) {
        this.challengeDraft.set(null);
      }
    });
  }

  protected saveChallenge(): void {
    const draft = this.challengeDraft();
    if (draft === null) {
      return;
    }
    const pagesGiven = draft.pages !== '';
    if (!WHOLE_NUMBER.test(draft.books) || (pagesGiven && !WHOLE_NUMBER.test(draft.pages))) {
      this.challengeProblem.set('book.validation.challenge');
      return;
    }
    const request = {
      books: Number(draft.books),
      pages: pagesGiven ? Number(draft.pages) : undefined,
    };
    this.saving.set(true);
    this.statisticsApiService.setChallenge(this.challenge().year, request).subscribe({
      next: () => {
        this.saving.set(false);
        this.pendingChangesService.mark(null);
        this.challengeDraft.set(null);
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.challengeProblem.set(messageKeyOf(error));
      },
    });
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('chooser-scrim')) {
      this.closeDialogs();
    }
  }

  protected onEscape(event: Event): void {
    const open = this.challengeDraft() !== null || this.choosing() !== null || this.choosingPace();
    if (event.defaultPrevented || !open) {
      return;
    }
    event.preventDefault();
    this.closeDialogs();
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.pendingChangesService.hasPending()) {
      event.preventDefault();
    }
  }

  protected load(): void {
    const period = this.period();
    this.loading.set(true);
    this.problem.set(null);
    this.statisticsApiService.statistics(period === 'all' ? null : period).subscribe({
      next: (statistics) => {
        this.statistics.set(statistics);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  protected barHeight(value: number): number {
    return (value / this.barScale()) * 100;
  }

  protected barValue(value: number): string {
    const number = this.localFormatService.number(value);
    return this.barMode() === 'hours' ? `${number} h` : number;
  }

  protected percent(count: number): number {
    return Math.round((count / Math.max(1, this.totals().books)) * 100);
  }

  protected stars(count: number): number[] {
    return STARS.map((star) => (star <= count ? 1 : 0));
  }

  protected coverOf(coverId: string | undefined): string | null {
    return coverId ? this.bookApiService.fullCoverUrl(coverId) : null;
  }

  protected thumbnailOf(coverId: string | undefined): string | null {
    return coverId ? this.bookApiService.coverThumbnailUrl(coverId) : null;
  }

  protected titleOf(book: ReadBookView): string {
    if (!book.volumeCount) {
      return book.title ?? '';
    }
    const volume = this.translocoService.translate('books.series.volumeShort', {
      number: book.volumeNumber,
      count: book.volumeCount,
    });
    return `${book.title} · ${volume}`;
  }

  protected openBook(book: ReadBookView): void {
    this.bookDialogService.openBook(book.id ?? '');
  }

  protected dayOf(book: ReadBookView): string {
    return this.localFormatService.dayAndMonth(book.finishedOn ?? '');
  }

  protected abs(value: number): number {
    return Math.abs(value);
  }

  private closeDialogs(): void {
    if (this.choosingPace()) {
      this.choosingPace.set(false);
      return;
    }
    if (this.challengeDraft() !== null) {
      this.closeChallenge();
      return;
    }
    this.closeChooser();
  }

  private monthKeyOf(month: number): string {
    return `${this.shownYear()}-${String(month).padStart(2, '0')}`;
  }

  private monthPick(month: MonthAwardsView): MonthPick {
    const books = month.books ?? [];
    const topRating = books[0]?.rating ?? 0;
    const sharingTop = books.filter((book) => (book.rating ?? 0) === topRating).length;
    const number = month.month ?? 1;
    return {
      month: number,
      award: month.award,
      books,
      tied: month.tie ? sharingTop : 0,
      topRating,
      future: this.shownYear() === this.currentYear && number > this.currentMonth,
    };
  }

  private save(request: ReturnType<StatisticsApiService['chooseMonthBook']>): void {
    this.saving.set(true);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.choosing.set(null);
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.choosing.set(null);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  private challengeChanged(draft: ChallengeDraft): boolean {
    const challenge = this.challenge();
    const books = challenge.goal === null ? '' : String(challenge.goal);
    const pages = challenge.pageGoal === null ? '' : String(challenge.pageGoal);
    return draft.books !== books || draft.pages !== pages;
  }

  private valueOf(point: ReadingTimelinePoint): number {
    const mode = this.barMode();
    if (mode === 'books') {
      return point.books ?? 0;
    }
    if (mode === 'pages') {
      return point.pages ?? 0;
    }
    return Math.round((point.minutes ?? 0) / 60);
  }

  private niceStep(raw: number): number {
    const power = Math.pow(10, Math.floor(Math.log10(Math.max(1, raw))));
    const scaled = raw / power;
    const nice = scaled <= 1 ? 1 : scaled <= 2 ? 2 : scaled <= 5 ? 5 : 10;
    return Math.max(1, nice * power);
  }

  private arc(start: number, end: number): string {
    const outer = 100;
    const inner = 66;
    const sweep = end - start;
    if (sweep >= Math.PI * 2 - 0.0001) {
      return `M110 10 A100 100 0 1 1 109.99 10 L109.99 44 A66 66 0 1 0 110 44Z`;
    }
    const gap = Math.min(0.012, sweep / 4);
    const from = start + gap;
    const to = Math.max(from + 0.001, end - gap);
    const point = (radius: number, angle: number) =>
      `${110 + radius * Math.sin(angle)} ${110 - radius * Math.cos(angle)}`;
    const large = to - from > Math.PI ? 1 : 0;
    return `M${point(outer, from)} A${outer} ${outer} 0 ${large} 1 ${point(outer, to)} L${point(inner, to)} A${inner} ${inner} 0 ${large} 0 ${point(inner, from)}Z`;
  }
}
