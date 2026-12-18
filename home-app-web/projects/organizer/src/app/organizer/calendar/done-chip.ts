import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { TaskTextService } from '../shared/task-text.service';
import { DoneTask } from './shown-task.service';

@Component({
  selector: 'app-done-chip',
  template: `
    <button
      type="button"
      class="task-chip done"
      data-testid="done-chip"
      [attr.title]="title()"
      (click)="opened.emit()"
    >
      <span class="name">{{ done().title }}</span>
      @if (note()) {
        <span class="note">{{ note() }}</span>
      }
    </button>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DoneChip {
  private readonly translocoService = inject(TranslocoService);
  private readonly taskTextService = inject(TaskTextService);

  readonly done = input.required<DoneTask>();
  readonly note = input('');
  readonly opened = output();

  protected readonly title = computed(() => {
    const { title, doneOn } = this.done();
    const when = this.taskTextService.day(doneOn);
    return this.translocoService.translate('organizer.calendar.doneTitle', { title, when });
  });
}
