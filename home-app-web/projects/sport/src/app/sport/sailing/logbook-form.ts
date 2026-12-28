import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { ConfirmService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { WIND_DIRECTIONS, WindDirection } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { LogbookDraft, LogbookDraftErrors, LogbookDraftService } from './logbook-draft.service';
import { SailingService } from './sailing.service';

const WIND_FORCES = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9] as const;

@Component({
  selector: 'app-logbook-form',
  imports: [A11yModule, DateField, SportModal, TranslocoDirective],
  templateUrl: './logbook-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LogbookForm implements OnInit {
  private readonly sailingService = inject(SailingService);
  private readonly logbookDraftService = inject(LogbookDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly cruiseId = input.required<string>();
  readonly entryId = input<string | null>(null);

  protected readonly forces = WIND_FORCES;
  protected readonly directions = WIND_DIRECTIONS;
  private readonly id = crypto.randomUUID();
  protected readonly draft = signal<LogbookDraft>(this.logbookDraftService.empty(''));
  private readonly saved = signal<LogbookDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<LogbookDraftErrors>(() =>
    this.submitted() ? this.logbookDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const cruise = this.sailingService.cruiseOf(this.cruiseId());
    const entry = cruise?.logbook.find((known) => known.id === this.entryId());
    const lastDay = cruise?.logbook.at(-1)?.at.slice(0, 10);
    const draft = entry
      ? this.logbookDraftService.draftOf(entry)
      : this.logbookDraftService.empty(lastDay ?? cruise?.from ?? '');
    this.draft.set(draft);
    this.saved.set(draft);
  }

  protected change(change: Partial<LogbookDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: 'time' | 'course' | 'text', event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected changeForce(event: Event): void {
    this.change({ windForce: Number((event.target as HTMLSelectElement).value) });
  }

  protected changeDirection(event: Event): void {
    this.change({ windDirection: (event.target as HTMLSelectElement).value as WindDirection });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const plan = this.logbookDraftService.planOf(this.draft());
    const entryId = this.entryId() ?? this.id;
    const saving = this.sailingService.saveEntry(this.cruiseId(), entryId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = this.entryId() ? 'sport.toast.saved' : 'sport.sailing.logbook.added';
      this.toastService.show({ messageKey });
    });
  }

  protected askToRemove(): void {
    const entryId = this.entryId();
    if (!entryId) {
      return;
    }
    this.confirmService.ask({
      titleKey: 'sport.sailing.logbook.remove.title',
      textKey: 'sport.sailing.logbook.remove.text',
      cancelKey: 'app.cancel',
      confirmKey: 'sport.sailing.logbook.remove.ok',
      danger: true,
      onConfirm: () =>
        this.sportSavingService.save(
          this.sailingService.removeEntry(this.cruiseId(), entryId),
          () => {
            this.sportDialogService.close();
            this.toastService.show({ messageKey: 'sport.sailing.logbook.removed' });
          },
        ),
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }
}
