import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { GenreReadingFactorView, ReadingTimeSettingsView } from '../../api/books';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { ToastService } from '../../core/toast/toast.service';
import { AppIcon } from '../../shared/app-icon';
import { messageKeyOf } from '../data/problem-message';
import { StatisticsApiService } from '../statistics/statistics-api.service';
import { PendingChangesService } from './pending-changes.service';

type Pace = 'SLOW' | 'AVERAGE' | 'FAST';

interface SettingsDraft {
  readonly pace: Pace;
  readonly factors: Readonly<Record<string, string>>;
}

const PACES: readonly Pace[] = ['SLOW', 'AVERAGE', 'FAST'];
const MINUTES_PER_PAGE: Readonly<Record<Pace, number>> = { SLOW: 2, AVERAGE: 1.5, FAST: 1 };
const EXAMPLE_PAGES = 300;
const MIN_FACTOR = 0.1;
const MAX_FACTOR = 3;

@Component({
  selector: 'app-library-settings-page',
  imports: [AppIcon, RouterLink, TranslocoDirective],
  templateUrl: './library-settings-page.html',
  styleUrl: './library-settings-page.css',
  host: { '(window:beforeunload)': 'warnBeforeUnload($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LibrarySettingsPage implements OnInit, OnDestroy {
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly statisticsApiService = inject(StatisticsApiService);
  private readonly pendingChangesService = inject(PendingChangesService);
  private readonly toastService = inject(ToastService);

  protected readonly paces = PACES;
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly problem = signal<string | null>(null);
  private readonly saved = signal<ReadingTimeSettingsView | null>(null);
  protected readonly draft = signal<SettingsDraft | null>(null);

  protected readonly genres = computed(() => this.saved()?.genres ?? []);
  protected readonly changed = computed(() => {
    const draft = this.draft();
    const saved = this.saved();
    return draft !== null && saved !== null && !this.sameAs(draft, this.draftOf(saved));
  });
  protected readonly invalid = computed(() =>
    Object.values(this.draft()?.factors ?? {}).some((factor) => !this.validFactor(factor)),
  );
  protected readonly exampleHours = computed(() => {
    const pace = this.draft()?.pace ?? 'AVERAGE';
    return this.localFormatService.number((EXAMPLE_PAGES * MINUTES_PER_PAGE[pace]) / 60, 1);
  });

  ngOnInit(): void {
    this.statisticsApiService.readingTimeSettings().subscribe({
      next: (settings) => {
        this.saved.set(settings);
        this.draft.set(this.draftOf(settings));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  ngOnDestroy(): void {
    this.pendingChangesService.mark(null);
  }

  protected choosePace(pace: Pace): void {
    this.update((draft) => ({ ...draft, pace }));
  }

  protected editFactor(genre: GenreReadingFactorView, event: Event): void {
    const value = (event.target as HTMLInputElement).value.trim().replace(',', '.');
    this.update((draft) => ({ ...draft, factors: { ...draft.factors, [genre.id ?? '']: value } }));
  }

  protected resetFactor(genre: GenreReadingFactorView): void {
    const value = this.factorText(genre.defaultFactor);
    this.update((draft) => ({ ...draft, factors: { ...draft.factors, [genre.id ?? '']: value } }));
  }

  protected factorOf(genre: GenreReadingFactorView): string {
    return this.draft()?.factors[genre.id ?? ''] ?? '';
  }

  protected isDefault(genre: GenreReadingFactorView): boolean {
    return Number(this.factorOf(genre)) === genre.defaultFactor;
  }

  protected validFactor(value: string): boolean {
    const factor = Number(value);
    return value !== '' && !Number.isNaN(factor) && factor >= MIN_FACTOR && factor <= MAX_FACTOR;
  }

  protected defaultText(genre: GenreReadingFactorView): string {
    return this.localFormatService.number(genre.defaultFactor ?? 1, 1);
  }

  protected save(): void {
    const draft = this.draft();
    if (draft === null || this.invalid()) {
      return;
    }
    const genres = this.genres().map((genre) => ({
      genreId: genre.id,
      factor: Number(draft.factors[genre.id ?? '']),
    }));
    this.saving.set(true);
    this.problem.set(null);
    this.statisticsApiService.changeReadingTime({ pace: draft.pace, genres }).subscribe({
      next: () => {
        this.saving.set(false);
        this.pendingChangesService.mark(null);
        this.toastService.show({ messageKey: 'books.settings.readingTime.saved' });
        this.ngOnInit();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.changed()) {
      event.preventDefault();
    }
  }

  private update(change: (draft: SettingsDraft) => SettingsDraft): void {
    const draft = this.draft();
    if (draft === null) {
      return;
    }
    this.draft.set(change(draft));
    this.pendingChangesService.mark(
      this.changed()
        ? {
            textKey: 'books.settings.readingTime.discard',
            backKey: 'books.settings.readingTime.back',
            discard: () => this.discard(),
          }
        : null,
    );
  }

  private discard(): void {
    const saved = this.saved();
    this.draft.set(saved === null ? null : this.draftOf(saved));
  }

  private draftOf(settings: ReadingTimeSettingsView): SettingsDraft {
    const factors: Record<string, string> = {};
    (settings.genres ?? []).forEach((genre) => {
      factors[genre.id ?? ''] = this.factorText(genre.factor);
    });
    return { pace: settings.pace ?? 'AVERAGE', factors };
  }

  private factorText(factor: number | undefined): string {
    return (factor ?? 1).toFixed(1);
  }

  private sameAs(draft: SettingsDraft, saved: SettingsDraft): boolean {
    return (
      draft.pace === saved.pace &&
      Object.keys(saved.factors).every(
        (id) => Number(draft.factors[id]) === Number(saved.factors[id]),
      )
    );
  }
}
