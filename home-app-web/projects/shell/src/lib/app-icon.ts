import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type IconName =
  | 'search'
  | 'plus'
  | 'trash'
  | 'close'
  | 'edit'
  | 'copy'
  | 'heart'
  | 'heartFull'
  | 'back'
  | 'next'
  | 'up'
  | 'calendar'
  | 'image'
  | 'download'
  | 'upload'
  | 'phone'
  | 'dice'
  | 'gear'
  | 'book'
  | 'dollar'
  | 'check'
  | 'clock'
  | 'bell'
  | 'repeat'
  | 'text'
  | 'down'
  | 'file'
  | 'shield'
  | 'bag'
  | 'plug'
  | 'minus'
  | 'dots'
  | 'grip'
  | 'archive'
  | 'home'
  | 'plan'
  | 'room'
  | 'door'
  | 'window'
  | 'undo'
  | 'redo'
  | 'turn'
  | 'ruler'
  | 'warning';

@Component({
  selector: 'app-icon',
  template: `
    @if (name() === 'heartFull') {
      <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
        <path d="M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10Z" />
      </svg>
    } @else {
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
          @case ('search') {
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.5-3.5" />
          }
          @case ('plus') {
            <path d="M12 5v14M5 12h14" />
          }
          @case ('trash') {
            <path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3" />
          }
          @case ('close') {
            <path d="M6 6l12 12M18 6 6 18" />
          }
          @case ('edit') {
            <path d="M4 20h4L19 9l-4-4L4 16v4Z" />
          }
          @case ('dots') {
            <path d="M5 12h.01M12 12h.01M19 12h.01" stroke-width="3" />
          }
          @case ('grip') {
            <path d="M9 5h.01M9 12h.01M9 19h.01M15 5h.01M15 12h.01M15 19h.01" stroke-width="3" />
          }
          @case ('archive') {
            <rect x="3" y="4" width="18" height="5" rx="1.5" />
            <path d="M5 9v10h14V9M10 13h4" />
          }
          @case ('copy') {
            <rect x="8" y="8" width="12" height="12" rx="2" />
            <path d="M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3" />
          }
          @case ('heart') {
            <path d="M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10Z" />
          }
          @case ('back') {
            <path d="M15 6l-6 6 6 6" />
          }
          @case ('next') {
            <path d="M9 6l6 6-6 6" />
          }
          @case ('up') {
            <path d="M12 19V5M5 12l7-7 7 7" />
          }
          @case ('calendar') {
            <rect x="3" y="5" width="18" height="16" rx="2" />
            <path d="M3 10h18M8 3v4M16 3v4" />
          }
          @case ('image') {
            <rect x="3" y="4" width="18" height="16" rx="2" />
            <circle cx="9" cy="10" r="2" />
            <path d="m21 17-5-5-9 8" />
          }
          @case ('download') {
            <path d="M12 4v11M7 10l5 5 5-5M5 20h14" />
          }
          @case ('upload') {
            <path d="M12 20V9M7 14l5-5 5 5M5 4h14" />
          }
          @case ('phone') {
            <rect x="6" y="2" width="12" height="20" rx="2" />
            <path d="M11 18h2" />
          }
          @case ('gear') {
            <circle cx="12" cy="12" r="3" />
            <path
              d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z"
            />
          }
          @case ('book') {
            <path d="M4 19.5V5a2 2 0 0 1 2-2h13v16H6.5A2.5 2.5 0 0 0 4 21.5" />
            <path d="M8 7h7" />
          }
          @case ('dollar') {
            <path d="M12 2v20" />
            <path d="M17 6H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6" />
          }
          @case ('check') {
            <path d="M5 12.5l4.5 4.5L19 7.5" />
          }
          @case ('clock') {
            <circle cx="12" cy="12" r="9" />
            <path d="M12 7v5l3 2" />
          }
          @case ('bell') {
            <path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.9 1.9 0 0 0 3.4 0" />
          }
          @case ('repeat') {
            <path d="M17 2l4 4-4 4" />
            <path d="M3 11V9a3 3 0 0 1 3-3h15M7 22l-4-4 4-4" />
            <path d="M21 13v2a3 3 0 0 1-3 3H3" />
          }
          @case ('text') {
            <path d="M4 6h16M4 12h16M4 18h10" />
          }
          @case ('down') {
            <path d="M6 9l6 6 6-6" />
          }
          @case ('file') {
            <path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8l-5-5Z" />
            <path d="M14 3v5h5M9 13h6M9 17h4" />
          }
          @case ('shield') {
            <path d="M12 3l7 3v5c0 4.5-3 8-7 10-4-2-7-5.5-7-10V6l7-3Z" />
            <path d="M9 12l2 2 4-4" />
          }
          @case ('bag') {
            <path d="M5 8h14l1 12H4L5 8Z" />
            <path d="M9 8V7a3 3 0 0 1 6 0v1" />
          }
          @case ('plug') {
            <path d="M9 3v5M15 3v5M6 8h12v3a6 6 0 0 1-12 0V8ZM12 17v4" />
          }
          @case ('minus') {
            <path d="M5 12h14" />
          }
          @case ('home') {
            <path d="M3 11l9-8 9 8M5 9.5V21h14V9.5M10 21v-6h4v6" />
          }
          @case ('plan') {
            <path d="M3 3h18v18H3zM3 12h7M14 12h7M12 3v5M12 16v5" />
          }
          @case ('room') {
            <rect x="4" y="4" width="16" height="16" stroke-dasharray="4 3" />
            <path d="M12 9v6M9 12h6" />
          }
          @case ('door') {
            <path d="M4 21h16M6 21V3h12v18M14 12h.01" />
          }
          @case ('window') {
            <path d="M4 3h16v18H4zM12 3v18M4 12h16" />
          }
          @case ('undo') {
            <path d="M4 9h10a6 6 0 0 1 0 12H8M8 4 4 9l4 5" />
          }
          @case ('redo') {
            <path d="M20 9H10a6 6 0 0 0 0 12h6M16 4l4 5-4 5" />
          }
          @case ('turn') {
            <path d="M20 12a8 8 0 1 1-3-6.2M20 3v5h-5" />
          }
          @case ('ruler') {
            <path d="M3 16 16 3l5 5L8 21zM7 12l2 2M10 9l3 3M13 6l2 2" />
          }
          @case ('warning') {
            <path d="M12 5v9M12 19h.01" stroke-width="3" />
          }
          @case ('dice') {
            <rect x="3" y="3" width="18" height="18" rx="4" />
            <path d="M8 8h.01M16 8h.01M12 12h.01M8 16h.01M16 16h.01" />
          }
        }
      </svg>
    }
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppIcon {
  readonly name = input.required<IconName>();
}
