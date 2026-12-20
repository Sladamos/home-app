import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  afterNextRender,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChecklistActionService } from './checklist-action.service';
import { ChecklistChangesService } from './checklist-changes.service';
import { Checklist, LONGEST_ITEM } from './checklist-models';

@Component({
  selector: 'app-checklist-add-field',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <label class="add-item" *transloco="let t">
      <app-icon name="plus" />
      <input
        #field
        data-testid="add-item"
        autocomplete="off"
        [maxLength]="longest"
        [value]="written()"
        [attr.placeholder]="t('organizer.checklist.addItem')"
        [attr.aria-label]="t('organizer.checklist.addItemTo', { name: list().name })"
        (input)="written.set(field.value)"
        (keydown.enter)="add()"
        (keydown.escape)="giveUp($event)"
        (paste)="paste($event)"
        (blur)="add()"
      />
    </label>
  `,
  host: { '(window:beforeunload)': 'warnBeforeUnload($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistAddField implements OnInit, OnDestroy {
  private readonly checklistActionService = inject(ChecklistActionService);
  private readonly checklistChangesService = inject(ChecklistChangesService);
  private readonly field = viewChild<ElementRef<HTMLInputElement>>('field');

  readonly list = input.required<Checklist>();
  protected readonly longest = LONGEST_ITEM;
  protected readonly written = signal('');
  private awaited = false;

  constructor() {
    afterNextRender(() => {
      if (this.awaited) {
        this.field()?.nativeElement.focus();
      }
    });
  }

  ngOnInit(): void {
    this.awaited = this.checklistActionService.justAddedId() === this.list().id;
    if (this.awaited) {
      this.checklistActionService.justAddedId.set('');
    }
  }

  ngOnDestroy(): void {
    this.add();
  }

  protected add(): void {
    const lines = this.checklistChangesService.linesOf(this.written());
    if (!lines.length || this.checklistActionService.addItems(this.list(), lines)) {
      this.clear();
    }
  }

  protected paste(event: ClipboardEvent): void {
    const text = event.clipboardData?.getData('text') ?? '';
    const lines = this.checklistChangesService.linesOf(text);
    if (lines.length > 1) {
      event.preventDefault();
      this.checklistActionService.addItems(this.list(), lines);
    }
  }

  protected giveUp(event: Event): void {
    event.preventDefault();
    this.clear();
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.written().trim()) {
      event.preventDefault();
    }
  }

  private clear(): void {
    this.written.set('');
    const field = this.field()?.nativeElement;
    if (field) {
      field.value = '';
    }
  }
}
