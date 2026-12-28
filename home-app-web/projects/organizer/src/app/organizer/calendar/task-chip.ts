import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { Task } from '../data/organizer-models';
import { ShownTaskService } from './shown-task.service';

@Component({
  selector: 'app-task-chip',
  template: `
    <button
      type="button"
      class="task-chip"
      draggable="true"
      data-testid="task-chip"
      [class.late]="late()"
      [class.repeated]="repeated()"
      [attr.title]="task().title"
      (click)="opened.emit()"
      (dragstart)="drag($event)"
    >
      <span class="name">{{ task().title }}</span>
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
export class TaskChip {
  private readonly shownTaskService = inject(ShownTaskService);

  readonly task = input.required<Task>();
  readonly note = input('');
  readonly opened = output();

  protected readonly late = computed(() => this.shownTaskService.isLate(this.task()));
  protected readonly repeated = computed(() => !!this.task().recurrence && !this.late());

  protected drag(event: DragEvent): void {
    event.dataTransfer?.setData('text/plain', this.task().id);
  }
}
