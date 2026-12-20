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
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { ChecklistActionService } from './checklist-action.service';
import { CHECKLIST_KINDS, ChecklistPlan, LONGEST_CHECKLIST_NAME } from './checklist-models';
import { ChecklistService } from './checklist.service';

type ChecklistDraft = Omit<ChecklistPlan, 'id'>;

const EMPTY_DRAFT: ChecklistDraft = { name: '', kind: 'ONE_TIME', copyOf: null };

@Component({
  selector: 'app-checklist-form',
  imports: [A11yModule, OrganizerModal, TranslocoDirective],
  template: `
    <app-organizer-modal
      *transloco="let t"
      testId="checklist-form"
      [heading]="t(checklistId() ? 'organizer.checklist.edit' : 'organizer.checklist.new')"
      [changed]="changed()"
      (closed)="leave()"
    >
      <form class="task-form" novalidate (submit)="save($event)">
        <div class="labelled">
          <label class="label" for="checklist-name">{{ t('organizer.checklist.name') }}</label>
          <input
            #name
            class="in"
            id="checklist-name"
            autocomplete="off"
            cdkFocusInitial
            data-testid="name"
            [maxLength]="longestName"
            [value]="draft().name"
            [attr.aria-invalid]="nameMissing()"
            (input)="change({ name: name.value })"
          />
          @if (nameMissing()) {
            <span class="msg" role="alert">{{ t('organizer.validation.checklistName') }}</span>
          }
        </div>
        <div class="labelled">
          <span class="label" id="checklist-kind">{{ t('organizer.checklist.kind') }}</span>
          <div class="seg" role="group" aria-labelledby="checklist-kind">
            @for (kind of kinds; track kind) {
              <button
                type="button"
                [attr.data-testid]="'kind-' + kind"
                [attr.aria-pressed]="kind === draft().kind"
                (click)="change({ kind })"
              >
                {{ t('organizer.checklist.kinds.' + kind) }}
              </button>
            }
          </div>
        </div>
        @if (!checklistId() && copied().length) {
          <div class="labelled">
            <label class="label" for="checklist-copy">{{ t('organizer.checklist.items') }}</label>
            <select
              #copy
              class="in"
              id="checklist-copy"
              data-testid="copy-of"
              (change)="change({ copyOf: copy.value || null })"
            >
              <option value="">{{ t('organizer.checklist.empty') }}</option>
              @for (list of copied(); track list.id) {
                <option [value]="list.id" [selected]="list.id === draft().copyOf">
                  {{ t('organizer.checklist.copyFrom', { name: list.name }) }}
                </option>
              }
            </select>
          </div>
        }
        <div class="d-footer" [class.dirty]="changed()">
          @if (changed()) {
            <span class="note">{{ t('organizer.form.unsaved') }}</span>
          }
          <button type="button" class="btn" data-testid="cancel" (click)="leave()">
            {{ t('app.cancel') }}
          </button>
          <button
            type="submit"
            class="btn primary"
            data-testid="save"
            [disabled]="organizerSavingService.saving()"
          >
            {{ t(checklistId() ? 'organizer.save' : 'organizer.add') }}
          </button>
        </div>
      </form>
    </app-organizer-modal>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistForm implements OnInit {
  private readonly checklistService = inject(ChecklistService);
  private readonly checklistActionService = inject(ChecklistActionService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);

  readonly checklistId = input<string | null>(null);
  private readonly newChecklistId = crypto.randomUUID();

  protected readonly kinds = CHECKLIST_KINDS;
  protected readonly longestName = LONGEST_CHECKLIST_NAME;
  protected readonly draft = signal(EMPTY_DRAFT);
  private readonly saved = signal(EMPTY_DRAFT);
  private readonly submitted = signal(false);
  protected readonly copied = computed(() =>
    this.checklistService
      .open()
      .filter(({ kind, items }) => kind === 'REUSABLE' && items.length > 0),
  );
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly nameMissing = computed(() => this.submitted() && !this.draft().name.trim());

  ngOnInit(): void {
    const id = this.checklistId();
    const list = this.checklistService.open().find((open) => open.id === id);
    if (list) {
      const draft = { name: list.name, kind: list.kind, copyOf: null };
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<ChecklistDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (this.nameMissing()) {
      return;
    }
    const id = this.checklistId();
    const onSaved = () => this.organizerDialogService.close();
    if (id) {
      this.checklistActionService.edit({ ...this.draft(), id }, onSaved);
    } else {
      this.checklistActionService.add({ ...this.draft(), id: this.newChecklistId }, onSaved);
    }
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.organizerDialogService.close());
  }
}
