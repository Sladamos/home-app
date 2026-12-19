import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type NoteIconName =
  | 'arrowDown'
  | 'forward'
  | 'pin'
  | 'more'
  | 'grip'
  | 'panel'
  | 'offline'
  | 'list'
  | 'numbers'
  | 'toDo'
  | 'quote'
  | 'code'
  | 'formula'
  | 'table'
  | 'link'
  | 'text'
  | 'picture'
  | 'line'
  | 'info';

@Component({
  selector: 'app-note-icon',
  template: `
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
    >
      @switch (name()) {
        @case ('arrowDown') {
          <path d="M12 5v14M5 12l7 7 7-7" />
        }
        @case ('forward') {
          <path d="M5 12h14M13 6l6 6-6 6" />
        }
        @case ('pin') {
          <path d="M9 3h6l-1 6 4 4H6l4-4ZM12 13v8" />
        }
        @case ('more') {
          <path d="M5 12h.01M12 12h.01M19 12h.01" stroke-width="3" />
        }
        @case ('grip') {
          <path d="M9 6h.01M15 6h.01M9 12h.01M15 12h.01M9 18h.01M15 18h.01" stroke-width="2.8" />
        }
        @case ('panel') {
          <rect x="3" y="4" width="18" height="16" rx="3" />
          <path d="M9 4v16" />
        }
        @case ('offline') {
          <path d="M3 3l18 18M7 8a5 5 0 0 0-1 9.9h11M10 6.3A6 6 0 0 1 18 11a4 4 0 0 1 2.5 6" />
        }
        @case ('list') {
          <path d="M9 6h12M9 12h12M9 18h12M4 6h.01M4 12h.01M4 18h.01" />
        }
        @case ('numbers') {
          <path d="M10 6h11M10 12h11M10 18h11M4 4.5 5.5 4v4M4 14.5c0-2 3-2 3 0 0 1.3-3 2-3 3.5h3" />
        }
        @case ('toDo') {
          <rect x="3" y="4" width="18" height="17" rx="4" />
          <path d="M8 12.5l3 3 5.5-6" />
        }
        @case ('quote') {
          <path d="M5 5v14M10 8h10M10 12h10M10 16h6" />
        }
        @case ('code') {
          <path d="M8 7l-5 5 5 5M16 7l5 5-5 5" />
        }
        @case ('formula') {
          <path d="M18 5H7l6 7-6 7h11" />
        }
        @case ('table') {
          <rect x="3" y="4" width="18" height="16" rx="3" />
          <path d="M3 10h18M3 15h18M10 4v16" />
        }
        @case ('link') {
          <path
            d="M10 14a4 4 0 0 0 6 .5l3-3a4 4 0 0 0-6-6l-1 1M14 10a4 4 0 0 0-6-.5l-3 3a4 4 0 0 0 6 6l1-1"
          />
        }
        @case ('text') {
          <path d="M5 6h14M12 6v13" />
        }
        @case ('picture') {
          <rect x="3" y="4" width="18" height="16" rx="3" />
          <circle cx="9" cy="10" r="1.8" />
          <path d="M4 18l5-5 4 4 3-3 4 4" />
        }
        @case ('info') {
          <circle cx="12" cy="12" r="9" />
          <path d="M12 11v6" />
          <path d="M12 7.5h.01" stroke-width="3" />
        }
        @case ('line') {
          <path d="M4 12h16" />
        }
      }
    </svg>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NoteIcon {
  readonly name = input.required<NoteIconName>();
}
