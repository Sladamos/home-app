import { ChangeDetectionStrategy, Component, DOCUMENT, computed, inject } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { interval } from 'rxjs';
import { filter, map } from 'rxjs/operators';
import { FlatBackupService } from './backup/flat-backup.service';
import { ComparisonService } from './compare/comparison.service';
import { FlatService } from './data/flat.service';
import { FlatNotesService } from './flat/flat-notes.service';
import { FlatDialogService } from './form/flat-dialog.service';
import { FlatForm } from './form/flat-form';
import { PlanEditorService } from './plan/plan-editor.service';

const PARTNER_CHECK_MILLIS = 30_000;
const PAGES_WITHOUT_FLATS = ['/settings', '/phones'];

@Component({
  selector: 'app-flat-layout',
  imports: [AppIcon, FlatForm, RouterOutlet, TranslocoDirective],
  templateUrl: './flat-layout.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  host: {
    '(window:beforeunload)': 'warnBeforeUnload($event)',
    '(window:focus)': 'refresh()',
    '(document:visibilitychange)': 'refreshWhenShown()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatLayout {
  protected readonly flatService = inject(FlatService);
  protected readonly flatBackupService = inject(FlatBackupService);
  protected readonly flatDialogService = inject(FlatDialogService);
  private readonly comparisonService = inject(ComparisonService);
  private readonly flatNotesService = inject(FlatNotesService);
  private readonly planEditorService = inject(PlanEditorService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );

  protected readonly pageShown = computed(
    () =>
      this.flatService.ready() || PAGES_WITHOUT_FLATS.some((page) => this.url().startsWith(page)),
  );
  protected readonly sections = computed(() => [
    {
      name: 'searching',
      pages: [
        {
          ...this.page('flats', '/', this.flatService.flats().length),
          open: this.url() === '/' || this.url().startsWith('/flats'),
        },
        this.page('compare', '/compare', this.comparisonService.flats().length),
        this.page('requirements', '/requirements', this.importantCriteria()),
      ],
    },
    { name: 'onSite', pages: [this.page('visits', '/visits', this.waitingVisits())] },
    { name: 'furnishing', pages: [this.page('plan', '/plan', null)] },
    { name: 'own', pages: [this.page('purchase', '/purchase', null)] },
    {
      name: 'other',
      pages: [this.page('trash', '/trash', this.flatService.trash().length)],
    },
  ]);
  protected readonly failure = computed(() => {
    const { state } = this.flatService.sharing();
    return state === 'OWN' ? 'flat.error.load' : `flat.sharing.state.${state}`;
  });

  private readonly importantCriteria = computed(
    () => this.flatService.requirements().filter(({ weight }) => weight > 0).length,
  );
  private readonly waitingVisits = computed(
    () => this.flatService.flats().filter(({ status }) => status === 'VISIT').length,
  );

  constructor() {
    this.flatService.load();
    interval(PARTNER_CHECK_MILLIS)
      .pipe(
        filter(() => this.document.visibilityState === 'visible' && this.flatService.shared()),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.refresh());
  }

  protected refresh(): void {
    this.flatService.reload();
    this.planEditorService.refresh();
  }

  protected refreshWhenShown(): void {
    if (this.document.visibilityState === 'visible') {
      this.refresh();
    } else {
      this.saveNow();
    }
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    const unsaved = this.flatNotesService.changed() || this.planEditorService.unsaved();
    if (unsaved || this.flatService.changing()) {
      this.saveNow();
      event.preventDefault();
    }
  }

  protected restoreBackup(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.flatBackupService.restore(file);
    }
  }

  protected open(address: string): void {
    void this.router.navigateByUrl(address);
  }

  private saveNow(): void {
    void this.flatNotesService.saveNow();
    this.planEditorService.saveNow();
  }

  private page(name: string, address: string, count: number | null) {
    return { name, address, count, open: this.url().startsWith(address) };
  }
}
