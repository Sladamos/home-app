import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ClockService } from '../../core/clock.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';
import { COPY_STATUSES, CopyStatus, READING_STATUSES, ReadingStatus } from '../data/book-models';
import { hasPerson, reachableCopy } from '../shared/book-labels';
import { BookEditorService } from './book-editor.service';
import { DateField } from './date-field';

@Component({
  selector: 'app-book-state',
  imports: [AppIcon, DateField, TranslocoDirective],
  templateUrl: './book-state.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookState {
  protected readonly editor = inject(BookEditorService);
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly clockService = inject(ClockService);

  protected readonly readingStatuses = READING_STATUSES;
  protected readonly draft = this.editor.draft;
  protected readonly copyStatuses = computed(() => {
    const saved = this.editor.saved().copy.status;
    return COPY_STATUSES.filter((status) => status !== 'WISHLIST' || saved === 'WISHLIST');
  });
  protected readonly copyHasPerson = computed(() => hasPerson(this.draft().copy.status));
  protected readonly copyInputs = computed(
    () =>
      this.copyHasPerson() &&
      (this.draft().copy.status !== this.editor.saved().copy.status || this.editor.copyEditing()),
  );
  protected readonly personLocked = computed(
    () =>
      this.draft().copy.status === 'RETURNED_TO_OWNER' &&
      this.editor.saved().copy.status === 'BORROWED_FROM',
  );

  protected canChooseCopy(status: CopyStatus): boolean {
    return reachableCopy(this.editor.saved().copy.status).includes(status);
  }

  protected chooseCopy(status: CopyStatus): void {
    const saved = this.editor.saved().copy;
    this.editor.copyEditing.set(false);
    if (status === saved.status) {
      this.editor.changeCopy(saved);
      return;
    }
    const person = status === 'RETURNED_TO_OWNER' ? saved.person : '';
    const since = hasPerson(status) ? this.clockService.today() : '';
    this.editor.changeCopy({ status, person, since });
  }

  protected changePerson(person: string): void {
    this.editor.changeCopy({ ...this.draft().copy, person });
  }

  protected changeSince(since: string): void {
    this.editor.changeCopy({ ...this.draft().copy, since });
  }

  protected chooseReading(status: ReadingStatus): void {
    this.editor.changeReading({ status, finishedOn: this.finishedOnFor(status) });
  }

  protected changeFinishedOn(finishedOn: string): void {
    this.editor.changeReading({ ...this.draft().reading, finishedOn });
  }

  private finishedOnFor(status: ReadingStatus): string {
    const saved = this.editor.saved().reading;
    if (status !== 'FINISHED') {
      return '';
    }
    return saved.status === 'FINISHED' ? saved.finishedOn : this.clockService.today();
  }

  protected inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }
}
