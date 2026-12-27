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
import { ClockService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { CREW_ROLES, CrewRole } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { CruiseDraft, CruiseDraftErrors, CruiseDraftService } from './cruise-draft.service';
import { SailingService } from './sailing.service';

type CruiseText = 'name' | 'yacht' | 'skipper' | 'crew' | 'hours' | 'nightHours';

@Component({
  selector: 'app-cruise-form',
  imports: [A11yModule, DateField, SportModal, TranslocoDirective],
  templateUrl: './cruise-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CruiseForm implements OnInit {
  private readonly sailingService = inject(SailingService);
  private readonly cruiseDraftService = inject(CruiseDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly cruiseId = input<string | null>(null);

  protected readonly roles = CREW_ROLES;
  private readonly id = crypto.randomUUID();
  protected readonly draft = signal<CruiseDraft>(
    this.cruiseDraftService.empty(this.clockService.today()),
  );
  private readonly saved = signal<CruiseDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<CruiseDraftErrors>(() =>
    this.submitted() ? this.cruiseDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const cruise = this.sailingService.cruiseOf(this.cruiseId());
    if (cruise) {
      const draft = this.cruiseDraftService.draftOf(cruise);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<CruiseDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: CruiseText, event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected changeRole(event: Event): void {
    this.change({ role: (event.target as HTMLSelectElement).value as CrewRole });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const cruiseId = this.cruiseId() ?? this.id;
    const plan = this.cruiseDraftService.planOf(this.draft());
    const saving = this.sailingService.saveCruise(cruiseId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      if (!this.cruiseId()) {
        this.sailingService.choose(cruiseId);
      }
      const messageKey = this.cruiseId() ? 'sport.toast.saved' : 'sport.sailing.added';
      this.toastService.show({ messageKey });
    });
  }

  protected moveToTrash(): void {
    const cruiseId = this.cruiseId();
    if (!cruiseId) {
      return;
    }
    const moving = this.sailingService.moveToTrash(cruiseId);
    this.sportSavingService.save(moving, () => {
      this.sportDialogService.close();
      this.toastService.show({
        messageKey: 'sport.sailing.trashed',
        undo: () =>
          this.sportSavingService.save(this.sailingService.restore(cruiseId), () => undefined),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }
}
