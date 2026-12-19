import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TaskSearchService } from '../shared/task-search.service';

@Component({
  selector: 'app-marked-text',
  template: `{{ parts().before }}<mark [hidden]="!parts().found">{{ parts().found }}</mark
    >{{ parts().after }}`,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MarkedText {
  private readonly taskSearchService = inject(TaskSearchService);

  readonly text = input.required<string>();
  protected readonly parts = computed(() => {
    const text = this.text();
    const start = Math.max(0, this.taskSearchService.placeIn(text));
    const end = start + this.taskSearchService.lengthIn(text);
    return { before: text.slice(0, start), found: text.slice(start, end), after: text.slice(end) };
  });
}
