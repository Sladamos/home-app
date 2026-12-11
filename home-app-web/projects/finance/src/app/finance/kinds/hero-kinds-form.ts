import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { HERO_KINDS_MODES, HeroKindsMode, MAX_HERO_KINDS } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

@Component({
  selector: 'app-hero-kinds-form',
  imports: [FinanceIcon, FinanceModal, TranslocoDirective],
  templateUrl: './hero-kinds-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HeroKindsForm {
  protected readonly financeService = inject(FinanceService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  protected readonly max = MAX_HERO_KINDS;
  protected readonly modes = HERO_KINDS_MODES;
  private readonly start = this.financeService.heroKinds();
  protected readonly mode = signal<HeroKindsMode>(this.start.mode);
  protected readonly chosen = signal<readonly string[]>(this.idsFor('CHOSEN'));
  protected readonly skipped = signal<readonly string[]>(this.idsFor('EXCEPT'));
  protected readonly submitted = signal(false);
  protected readonly marked = computed(() => {
    const marked: Record<HeroKindsMode, readonly string[]> = {
      BIGGEST: [],
      EXCEPT: this.skipped(),
      CHOSEN: this.chosen(),
    };
    return marked[this.mode()];
  });
  protected readonly full = computed(
    () => this.mode() === 'CHOSEN' && this.marked().length >= MAX_HERO_KINDS,
  );
  protected readonly missing = computed(
    () => this.mode() !== 'BIGGEST' && this.marked().length === 0,
  );
  private readonly changed = computed(() => {
    const marked = [...this.marked()].sort();
    const start = [...this.idsFor(this.start.mode)].sort();
    return this.mode() !== this.start.mode || marked.join() !== start.join();
  });

  protected toggle(id: string): void {
    const ids = this.mode() === 'CHOSEN' ? this.chosen : this.skipped;
    ids.update((marked) =>
      marked.includes(id) ? marked.filter((other) => other !== id) : [...marked, id],
    );
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (this.missing()) {
      return;
    }
    const heroKinds = { mode: this.mode(), kindIds: this.marked() };
    const saving = this.financeService.saveHeroKinds(heroKinds);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private idsFor(mode: HeroKindsMode): readonly string[] {
    const { mode: savedMode, kindIds } = this.start;
    const activeIds = this.financeService.activeKinds().map((kind) => kind.id);
    return savedMode === mode ? activeIds.filter((id) => kindIds.includes(id)) : [];
  }
}
