import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  OnDestroy,
  afterNextRender,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { MarkedText } from '../page/marked-text';
import { ChecklistActionService } from './checklist-action.service';
import { Checklist, ChecklistItem, LONGEST_ITEM } from './checklist-models';

@Component({
  selector: 'app-checklist-row',
  imports: [AppIcon, MarkedText, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-icon class="item-grip" name="grip" />
      <button
        type="button"
        class="tick"
        role="checkbox"
        [attr.aria-checked]="item().checked"
        [attr.aria-label]="item().text"
        (click)="checklistActionService.tick(list(), item())"
      >
        <i><app-icon name="check" /></i>
      </button>
      @if (written() === null) {
        <button type="button" class="item-text" data-testid="item-text" (click)="edit()">
          <app-marked-text [text]="item().text" />
        </button>
        <button
          type="button"
          class="item-remove"
          data-testid="remove-item"
          [attr.title]="t('organizer.checklist.removeItem')"
          [attr.aria-label]="t('organizer.checklist.removeNamed', { text: item().text })"
          (click)="checklistActionService.removeItem(list(), item())"
        >
          <app-icon name="close" />
        </button>
      } @else {
        <input
          #field
          data-testid="item-field"
          autocomplete="off"
          [maxLength]="longest"
          [value]="written()"
          [attr.aria-label]="t('organizer.checklist.itemText')"
          (input)="written.set(field.value)"
          (keydown.enter)="save()"
          (keydown.escape)="giveUp($event)"
          (blur)="save()"
        />
      }
    </ng-container>
  `,
  host: {
    '[class.checked]': 'item().checked',
    '(window:beforeunload)': 'warnBeforeUnload($event)',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistRow implements OnDestroy {
  protected readonly checklistActionService = inject(ChecklistActionService);
  private readonly injector = inject(Injector);
  private readonly field = viewChild<ElementRef<HTMLInputElement>>('field');

  readonly list = input.required<Checklist>();
  readonly item = input.required<ChecklistItem>();
  protected readonly longest = LONGEST_ITEM;
  readonly written = signal<string | null>(null);

  ngOnDestroy(): void {
    this.save();
  }

  protected edit(): void {
    this.written.set(this.item().text);
    afterNextRender(() => this.field()?.nativeElement.focus(), { injector: this.injector });
  }

  protected save(): void {
    const written = this.written();
    this.written.set(null);
    if (written !== null) {
      this.checklistActionService.rename(this.list(), this.item(), written);
    }
  }

  protected giveUp(event: Event): void {
    event.preventDefault();
    this.written.set(null);
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.written() !== null && this.written() !== this.item().text) {
      event.preventDefault();
    }
  }
}
