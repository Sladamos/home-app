import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Editor, findParentNode } from '@tiptap/core';
import type {} from '@tiptap/extension-table';
import { Floating } from './floating';

export const TABLE_CHANGES = [
  'addRowAfter',
  'addColumnAfter',
  'deleteRow',
  'deleteColumn',
  'deleteTable',
] as const;
type TableChange = (typeof TABLE_CHANGES)[number];

@Component({
  selector: 'app-table-tools',
  imports: [AppIcon, Floating, TranslocoDirective],
  template: `
    @if (place(); as place) {
      <div
        class="table-tools"
        role="toolbar"
        data-testid="table-tools"
        [appFloating]="place"
        [above]="true"
        *transloco="let t"
        [attr.aria-label]="t('organizer.page.block.table')"
        (mousedown)="$event.preventDefault()"
      >
        @for (change of changes; track change) {
          <button type="button" [attr.data-testid]="change" (click)="apply(change)">
            @if (change.startsWith('add')) {
              <app-icon name="plus" />
            }
            {{ t('organizer.page.table.' + change) }}
          </button>
        }
      </div>
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TableTools {
  readonly editor = input.required<Editor>();
  readonly moment = input.required<object>();

  protected readonly changes = TABLE_CHANGES;
  protected readonly place = computed(() => {
    const { state, view, isFocused } = this.moment() && this.editor();
    const table = findParentNode(({ type }) => type.name === 'table')(state.selection);
    if (!table || !isFocused) {
      return null;
    }
    const shown = view.nodeDOM(table.pos) as HTMLElement | null;
    return shown?.getBoundingClientRect() ?? null;
  });

  protected apply(change: TableChange): void {
    this.editor().view.focus();
    this.editor().chain()[change]().run();
  }
}
