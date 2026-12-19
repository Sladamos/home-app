import { ChangeDetectionStrategy, Component, inject, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerModal } from '../shared/organizer-modal';
import { NoteGuideService, TEXT_GUIDE } from './note-guide.service';
import { NoteIcon } from './note-icon';

@Component({
  selector: 'app-note-guide',
  imports: [NoteIcon, OrganizerModal, TranslocoDirective],
  template: `
    <app-organizer-modal
      *transloco="let t"
      testId="note-guide"
      size="narrow"
      [heading]="t('organizer.page.guide.title')"
      (closed)="closed.emit()"
    >
      <p>
        {{ t('organizer.page.guide.type') }} <kbd>/</kbd> {{ t('organizer.page.guide.inEmptyRow') }}
      </p>
      <div>
        @for (row of noteGuideService.blocks(); track row.command) {
          <div class="guide-row">
            <span class="glyph">
              @if (row.icon; as icon) {
                <app-note-icon [name]="icon" />
              } @else {
                H
              }
            </span>
            <b>{{ row.title }}</b>
            <span class="how">
              <kbd>{{ row.command }}</kbd>
              @if (row.shortcuts.length) {
                {{ t('organizer.page.guide.or') }}
                @for (shortcut of row.shortcuts; track shortcut) {
                  <kbd>{{ shortcut }}</kbd>
                }
              }
              @if (row.takesFiles) {
                {{ t('organizer.page.guide.orDrop') }}
              }
            </span>
          </div>
        }
        <h3>{{ t('organizer.page.guide.inText') }}</h3>
        @for (text of texts; track text.name) {
          <div class="guide-row">
            <span class="glyph" [attr.data-mark]="text.name">
              @if (text.icon; as icon) {
                <app-note-icon [name]="icon" />
              } @else {
                {{ t('organizer.page.markSign.' + text.name) }}
              }
            </span>
            <b>{{ t('organizer.page.guide.texts.' + text.name) }}</b>
            <span class="how">
              @if (text.shortcut) {
                <kbd>{{ text.shortcut }}</kbd>
              } @else {
                {{ t('organizer.page.guide.selectText') }}
              }
            </span>
          </div>
        }
      </div>
      <div class="d-footer">
        <button type="button" class="btn" data-testid="close" (click)="closed.emit()">
          {{ t('app.close') }}
        </button>
      </div>
    </app-organizer-modal>
  `,
  styles: `
    p {
      margin: 0;
      color: var(--muted);
    }
    h3 {
      margin: 18px 0 4px;
      font-size: 0.95rem;
      color: var(--muted);
    }
    .guide-row {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 7px 0;
      border-bottom: 1px solid var(--soft-line);
    }
    .guide-row:last-child {
      border-bottom: 0;
    }
    .glyph {
      flex: none;
      display: grid;
      place-items: center;
      width: 28px;
      color: var(--accent);
      font-weight: 700;
    }
    .glyph[data-mark='italic'] {
      font-style: italic;
    }
    .glyph[data-mark='underline'] {
      text-decoration: underline;
    }
    .how {
      margin-left: auto;
      text-align: right;
      line-height: 1.9;
      color: var(--muted);
    }
    kbd {
      padding: 2px 7px;
      border-radius: 6px;
      background: var(--chip);
      color: var(--text);
      font-family: Consolas, monospace;
      font-size: 0.9rem;
      white-space: nowrap;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteGuide {
  protected readonly noteGuideService = inject(NoteGuideService);
  protected readonly texts = TEXT_GUIDE;

  readonly closed = output();
}
