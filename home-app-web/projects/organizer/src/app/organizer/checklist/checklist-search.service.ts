import { Injectable, inject } from '@angular/core';
import { TaskSearchService } from '../shared/task-search.service';
import { Checklist } from './checklist-models';

@Injectable({ providedIn: 'root' })
export class ChecklistSearchService {
  private readonly taskSearchService = inject(TaskSearchService);

  found(lists: readonly Checklist[]): readonly Checklist[] {
    return lists.filter(({ name, items }) =>
      [name, ...items.map(({ text }) => text)].some((text) => this.taskSearchService.matches(text)),
    );
  }
}
