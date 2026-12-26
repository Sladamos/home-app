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
import { SWIM_STYLES } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { SportTextService } from '../shared/sport-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { SwimDraft, SwimDraftErrors, SwimDraftService } from './swim-draft.service';
import { SwimService } from './swim.service';

const USUAL_POOLS = [25, 50];

type TextField = 'place' | 'distance' | 'time' | 'note';

@Component({
  selector: 'app-swim-form',
  imports: [A11yModule, DateField, SportModal, TranslocoDirective],
  templateUrl: './swim-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SwimForm implements OnInit {
  private readonly swimService = inject(SwimService);
  private readonly swimDraftService = inject(SwimDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly swimId = input<string | null>(null);
  private readonly newSwimId = crypto.randomUUID();

  protected readonly styles = SWIM_STYLES;
  protected readonly draft = signal<SwimDraft>(
    this.swimDraftService.empty(this.clockService.today(), this.swimService.swims()[0]),
  );
  private readonly saved = signal<SwimDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<SwimDraftErrors>(() =>
    this.submitted() ? this.swimDraftService.errorsOf(this.draft()) : {},
  );
  protected readonly places = computed(() => [
    ...new Set(
      this.swimService
        .swims()
        .map((swim) => swim.place)
        .filter(Boolean),
    ),
  ]);
  protected readonly pools = computed(() => {
    const length = this.saved().poolLength;
    const known = length === null || USUAL_POOLS.includes(length);
    return known ? USUAL_POOLS : [...USUAL_POOLS, length].sort((first, second) => first - second);
  });
  protected readonly live = computed(() => {
    const draft = this.draft();
    const distance = this.swimDraftService.distanceOf(draft);
    const seconds = this.swimDraftService.secondsOf(draft);
    if (distance === null || seconds === null) {
      return null;
    }
    const lengths = draft.poolLength ? Math.round(distance / draft.poolLength) : null;
    const speed = distance / 1000 / (seconds / 3600);
    return { pace: (seconds / distance) * 100, lengths, speed };
  });

  ngOnInit(): void {
    const swim = this.swimService.swimOf(this.swimId());
    if (swim) {
      const draft = this.swimDraftService.draftOf(swim);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<SwimDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: TextField, event: Event): void {
    const { value } = event.target as HTMLInputElement | HTMLTextAreaElement;
    this.change({ [field]: value });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const swimId = this.swimId();
    const plan = this.swimDraftService.planOf(this.draft());
    const saving = swimId
      ? this.swimService.change(swimId, plan)
      : this.swimService.add(this.newSwimId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = swimId ? 'sport.toast.saved' : 'sport.swim.added';
      this.toastService.show({ messageKey });
    });
  }

  protected moveToTrash(): void {
    const swimId = this.swimId();
    if (!swimId) {
      return;
    }
    const moving = this.swimService.moveToTrash(swimId);
    this.sportSavingService.save(moving, () => {
      this.sportDialogService.close();
      this.toastService.show({
        messageKey: 'sport.swim.trashed',
        undo: () => this.sportSavingService.save(this.swimService.restore(swimId), () => undefined),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }
}
