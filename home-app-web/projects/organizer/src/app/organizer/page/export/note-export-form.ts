import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerModal } from '../../shared/organizer-modal';
import { ExportScope, NoteExportService } from './note-export.service';

@Component({
  selector: 'app-note-export-form',
  imports: [OrganizerModal, TranslocoDirective],
  template: `
    <app-organizer-modal
      *transloco="let t"
      testId="note-export-form"
      [heading]="t('organizer.page.export.title')"
      (closed)="closed.emit()"
    >
      <div class="move-targets">
        @for (option of options(); track option.scope) {
          <button
            type="button"
            [attr.data-testid]="'export-' + option.scope"
            (click)="export(option.scope)"
          >
            {{ t('organizer.page.export.scope.' + option.scope) }}
            <small>{{ t(pagesKey(option.count), { count: option.count }) }}</small>
          </button>
        }
      </div>
      <div class="d-footer">
        <button type="button" class="btn" data-testid="cancel" (click)="closed.emit()">
          {{ t('app.cancel') }}
        </button>
      </div>
    </app-organizer-modal>
  `,
  styles: `
    small {
      float: right;
      color: var(--muted);
      font-size: 0.9rem;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteExportForm {
  private readonly noteExportService = inject(NoteExportService);
  private readonly localFormatService = inject(LocalFormatService);

  readonly pageId = input.required<string>();
  readonly closed = output();

  protected readonly options = computed(() =>
    this.noteExportService.scopesOf(this.pageId()).map((scope) => {
      const pages = this.noteExportService.pagesOf(scope, this.pageId());
      return { scope, count: pages.length };
    }),
  );

  protected pagesKey(count: number): string {
    return this.localFormatService.pluralKey('organizer.page.export.pages', count);
  }

  protected export(scope: ExportScope): void {
    this.closed.emit();
    void this.noteExportService.export(scope, this.pageId());
  }
}
