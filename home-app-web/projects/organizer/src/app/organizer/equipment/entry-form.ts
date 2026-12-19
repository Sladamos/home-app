import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, ElementRef, inject, viewChild } from '@angular/core';
import { DateField } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { EntryWritingService } from './entry-writing.service';

@Component({
  selector: 'app-entry-form',
  imports: [A11yModule, DateField, TranslocoDirective],
  template: `
    <form class="entry-form" data-testid="entry-form" (submit)="save($event)" *transloco="let t">
      <app-date-field
        testId="entry-day"
        [value]="entryWritingService.written().day"
        (valueChange)="entryWritingService.change({ day: $event })"
      />
      <textarea
        #text
        class="in"
        rows="1"
        maxlength="2000"
        data-testid="entry-text"
        [value]="entryWritingService.written().text"
        [attr.placeholder]="t('organizer.entry.example')"
        [attr.aria-label]="t('organizer.entry.text')"
        (input)="entryWritingService.change({ text: text.value })"
      ></textarea>
      <span class="line">
        @if (entryWritingService.edited()) {
          <button
            type="button"
            class="btn"
            data-testid="entry-cancel"
            (click)="entryWritingService.cancel()"
          >
            {{ t('app.cancel') }}
          </button>
        }
        <button
          type="submit"
          class="btn primary"
          data-testid="entry-save"
          [disabled]="organizerSavingService.saving()"
        >
          {{ entryWritingService.edited() ? t('organizer.save') : t('organizer.add') }}
        </button>
      </span>
    </form>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EntryForm {
  protected readonly entryWritingService = inject(EntryWritingService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly text = viewChild.required<ElementRef<HTMLTextAreaElement>>('text');

  protected save(event: Event): void {
    event.preventDefault();
    if (!this.entryWritingService.written().text.trim()) {
      this.text().nativeElement.focus();
      return;
    }
    this.entryWritingService.save();
  }
}
