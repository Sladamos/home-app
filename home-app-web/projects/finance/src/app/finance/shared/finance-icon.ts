import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

const PATHS: Readonly<Record<string, string>> = {
  wallet: 'M4 7h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h11M16 13.5h.01',
  bank: 'M3 10 12 4l9 6M5 10v8M10 10v8M14 10v8M19 10v8M3 20h18',
  card: 'M3 7a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2ZM3 10h18M7 15h3',
  home: 'M4 11 12 4l8 7M6 9.5V20h12V9.5M10 20v-6h4v6',
  lock: 'M6 11h12v9H6ZM8 11V8a4 4 0 0 1 8 0v3',
  chart: 'M4 4v16h16M8 15l4-4 3 3 5-6',
  coins: 'M9 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10ZM15.5 10.2A6 6 0 1 1 9.6 16',
  safe: 'M4 5h16v13H4ZM7 18v2M17 18v2M12 14.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z',
  food: 'M7 3v8M4 3v5a3 3 0 0 0 6 0V3M7 11v10M17 3c-2 1-3 4-3 7v3h3M17 3v18',
  receipt: 'M6 3h12v18l-3-2-3 2-3-2-3 2ZM9 8h6M9 12h6',
  bag: 'M5 8h14l1 13H4ZM9 10V7a3 3 0 0 1 6 0v3',
  star: 'm12 3 2.7 5.7 6.3.8-4.6 4.3 1.2 6.2L12 17l-5.6 3 1.2-6.2L3 9.5l6.3-.8Z',
  shirt: 'M8 4 3 7l2 4 2-1v10h10V10l2 1 2-4-5-3a4 4 0 0 1-8 0Z',
  wrench:
    'M14.5 6.5a4 4 0 0 1 5-1l-2.6 2.6 1 2 2 .9 1-1a4.5 4.5 0 0 1-6.3 4L8 20.500a2 2 0 0 1-3-3l6.500-6.600a4.500 4.500 0 0 1 3-4.400Z',
  gift: 'M4 11h16v9H4ZM3 7h18v4H3ZM12 7v13M12 7c-5 0-5-4-2.500-4S12 7 12 7ZM12 7c5 0 5-4 2.500-4S12 7 12 7Z',
  plane: 'm3 13 18-9-6 17-3.500-6.500ZM11.500 14.500 21 4',
  film: 'M4 5h16v14H4ZM8 5v14M16 5v14M4 10h4M4 14h4M16 10h4M16 14h4',
  health: 'M9 4h6v5h5v6h-5v5H9v-5H4V9h5Z',
  bus: 'M5 5h14v12H5ZM5 11h14M8 17v3M16 17v3M8.500 14h.01M15.500 14h.01',
  cash: 'M3 7h18v10H3ZM12 14.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5ZM6.5 12h.01M17.5 12h.01',
  swap: 'M4 8h15M15 4l4 4-4 4M20 16H5M9 12l-4 4 4 4',
};

@Component({
  selector: 'app-finance-icon',
  template: `
    @if (own()) {
      <img [src]="name()" alt="" />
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
        <path [attr.d]="path()" />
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
export class FinanceIcon {
  readonly name = input.required<string>();
  protected readonly own = computed(() => this.name().startsWith('data:'));
  protected readonly path = computed(() => PATHS[this.name()] ?? PATHS['bag']);
}

export const ACCOUNT_ICONS = ['wallet', 'bank', 'card', 'home', 'lock', 'chart', 'coins', 'safe'];
export const KIND_ICONS = [
  'food',
  'receipt',
  'bag',
  'star',
  'shirt',
  'wrench',
  'gift',
  'plane',
  'film',
  'home',
  'health',
  'bus',
];
