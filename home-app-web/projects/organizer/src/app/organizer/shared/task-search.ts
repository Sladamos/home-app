import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  TemplateRef,
  afterNextRender,
  inject,
  input,
  viewChild,
} from '@angular/core';
import { AppIcon, HeaderToolsService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TaskSearchService } from './task-search.service';

@Component({
  selector: 'app-task-search',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-template #tools>
      <div class="tools shelf-tools" *transloco="let t">
        <div class="field-wrap">
          <app-icon name="search" />
          <input
            #searchField
            class="search"
            type="search"
            data-testid="search"
            [value]="taskSearchService.query()"
            [attr.placeholder]="t(labelKey())"
            [attr.aria-label]="t(labelKey())"
            (input)="taskSearchService.query.set(searchField.value)"
          />
          <button
            type="button"
            class="search-clear"
            data-testid="search-clear"
            [attr.aria-label]="t('organizer.clearSearch')"
            [attr.title]="t('organizer.clearSearch')"
            (click)="clear(searchField)"
          >
            <app-icon name="close" />
          </button>
        </div>
      </div>
    </ng-template>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TaskSearch implements OnDestroy {
  readonly labelKey = input('organizer.search');
  protected readonly taskSearchService = inject(TaskSearchService);
  private readonly headerToolsService = inject(HeaderToolsService);
  private readonly tools = viewChild.required<TemplateRef<unknown>>('tools');

  constructor() {
    afterNextRender(() => this.headerToolsService.show(this.tools()));
  }

  ngOnDestroy(): void {
    this.headerToolsService.hide(this.tools());
  }

  protected clear(searchField: HTMLInputElement): void {
    this.taskSearchService.query.set('');
    searchField.focus();
  }
}
