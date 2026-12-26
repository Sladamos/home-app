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
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import {
  BloodPressureDraft,
  BloodPressureDraftErrors,
  BloodPressureDraftService,
} from './blood-pressure-draft.service';
import { BloodPressureService } from './blood-pressure.service';

type ReadingField = 'time' | 'systolic' | 'diastolic' | 'pulse';

@Component({
  selector: 'app-blood-pressure-form',
  imports: [A11yModule, DateField, SportModal, TranslocoDirective],
  templateUrl: './blood-pressure-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BloodPressureForm implements OnInit {
  private readonly bloodPressureService = inject(BloodPressureService);
  private readonly bloodPressureDraftService = inject(BloodPressureDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly bloodPressureId = input<string | null>(null);
  private readonly newBloodPressureId = crypto.randomUUID();

  protected readonly draft = signal<BloodPressureDraft>(
    this.bloodPressureDraftService.empty(this.clockService.now(), this.clockService.today()),
  );
  private readonly saved = signal<BloodPressureDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<BloodPressureDraftErrors>(() =>
    this.submitted() ? this.bloodPressureDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const reading = this.bloodPressureService.bloodPressureOf(this.bloodPressureId());
    if (reading) {
      const draft = this.bloodPressureDraftService.draftOf(reading);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<BloodPressureDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: ReadingField, event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const bloodPressureId = this.bloodPressureId();
    const plan = this.bloodPressureDraftService.planOf(this.draft());
    const saving = bloodPressureId
      ? this.bloodPressureService.change(bloodPressureId, plan)
      : this.bloodPressureService.add(this.newBloodPressureId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = bloodPressureId ? 'sport.toast.saved' : 'sport.bloodPressure.added';
      this.toastService.show({ messageKey });
    });
  }

  protected moveToTrash(): void {
    const bloodPressureId = this.bloodPressureId();
    if (!bloodPressureId) {
      return;
    }
    const moving = this.bloodPressureService.moveToTrash(bloodPressureId);
    this.sportSavingService.save(moving, () => {
      this.sportDialogService.close();
      this.toastService.show({
        messageKey: 'sport.bloodPressure.trashed',
        undo: () => {
          const restoring = this.bloodPressureService.restore(bloodPressureId);
          this.sportSavingService.save(restoring, () => undefined);
        },
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }
}
