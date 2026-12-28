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
import { SportTextService } from '../shared/sport-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { WeightDraft, WeightDraftErrors, WeightDraftService } from './weight-draft.service';
import { WeightService } from './weight.service';

@Component({
  selector: 'app-weight-form',
  imports: [A11yModule, DateField, SportModal, TranslocoDirective],
  templateUrl: './weight-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WeightForm implements OnInit {
  private readonly weightService = inject(WeightService);
  private readonly weightDraftService = inject(WeightDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);
  private readonly sportTextService = inject(SportTextService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly weightId = input<string | null>(null);

  protected readonly draft = signal<WeightDraft>(
    this.weightDraftService.empty(crypto.randomUUID(), this.clockService.today()),
  );
  private readonly saved = signal<WeightDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<WeightDraftErrors>(() =>
    this.submitted()
      ? this.weightDraftService.errorsOf(this.draft(), this.weightService.weights())
      : {},
  );
  protected readonly lastKilograms = computed(() => {
    const last = this.weightService.weights()[0];
    return last ? this.sportTextService.kilogramsToType(last.grams) : '';
  });

  ngOnInit(): void {
    const weight = this.weightService.weightOf(this.weightId());
    if (weight) {
      const draft = this.weightDraftService.draftOf(weight);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<WeightDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeKilograms(event: Event): void {
    this.change({ kilograms: (event.target as HTMLInputElement).value });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const draft = this.draft();
    const plan = this.weightDraftService.planOf(draft);
    const saving = this.weightId()
      ? this.weightService.change(draft.id, plan)
      : this.weightService.add(draft.id, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = this.weightId() ? 'sport.toast.saved' : 'sport.weight.added';
      this.toastService.show({ messageKey });
    });
  }

  protected moveToTrash(): void {
    const weightId = this.weightId();
    if (!weightId) {
      return;
    }
    const moving = this.weightService.moveToTrash(weightId);
    this.sportSavingService.save(moving, () => {
      this.sportDialogService.close();
      this.toastService.show({
        messageKey: 'sport.weight.trashed',
        undo: () =>
          this.sportSavingService.save(this.weightService.restore(weightId), () => undefined),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }
}
