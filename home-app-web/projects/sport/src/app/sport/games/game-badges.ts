import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { CsStatsService } from './cs-stats.service';

const PREMIER_COLOURS = [
  '#b0c3d9',
  '#8cc6ff',
  '#6a7dff',
  '#c166ff',
  '#f03cff',
  '#eb4b4b',
  '#ffd700',
];
const FACEIT_COLOURS = [
  '#eeeeee',
  '#1ce400',
  '#1ce400',
  '#ffc800',
  '#ffc800',
  '#ffc800',
  '#ffc800',
  '#ff6309',
  '#ff6309',
  '#fe1f00',
];
const FACEIT_LEVELS = 10;
const FACEIT_ARC = 0.8;

@Component({
  selector: 'app-premier-badge',
  template: `
    <svg
      [attr.width]="width()"
      [attr.height]="height()"
      [attr.viewBox]="'0 0 ' + width() + ' ' + height()"
    >
      <path
        [attr.d]="frame()"
        fill="#0d1117"
        fill-opacity="0.9"
        [attr.stroke]="colour()"
        stroke-width="2"
      />
      <path [attr.d]="stripes()" [attr.fill]="colour()" />
    </svg>
    <b>{{ localFormatService.number(rating()) }}</b>
  `,
  host: {
    class: 'premier-badge',
    role: 'img',
    '[class.big]': 'big()',
    '[style.--p]': 'colour()',
    '[style.width.px]': 'width()',
    '[style.height.px]': 'height()',
    '[attr.aria-label]': '"Premier " + rating()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PremierBadge {
  private readonly csStatsService = inject(CsStatsService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly rating = input.required<number>();
  readonly big = input(false);

  protected readonly colour = computed(
    () => PREMIER_COLOURS[this.csStatsService.premierBand(this.rating())],
  );
  protected readonly height = computed(() => (this.big() ? 44 : 32));
  protected readonly width = computed(() => (this.big() ? 150 : 112));
  protected readonly frame = computed(() => {
    const height = this.height();
    const width = this.width();
    return `M${height * 0.35} 1H${width - 1}L${width - height * 0.35} ${height - 1}H1Z`;
  });
  protected readonly stripes = computed(() => {
    const height = this.height();
    const left = height * 0.45;
    const top = height * 0.22;
    const tall = height * 0.56;
    return `M${left} ${top}h5l-4 ${tall}h-5z M${left + 8} ${top}h5l-4 ${tall}h-5z`;
  });
}

@Component({
  selector: 'app-faceit-badge',
  template: `
    <svg
      [attr.width]="size()"
      [attr.height]="size()"
      [attr.viewBox]="'0 0 ' + size() + ' ' + size()"
    >
      <circle [attr.cx]="middle()" [attr.cy]="middle()" [attr.r]="middle() - 1" fill="#1f1f22" />
      <circle
        [attr.cx]="middle()"
        [attr.cy]="middle()"
        [attr.r]="radius()"
        fill="none"
        stroke="#ffffff22"
        stroke-width="3"
        stroke-linecap="round"
        [attr.stroke-dasharray]="arc() + ' 999'"
        [attr.transform]="turn()"
      />
      <circle
        [attr.cx]="middle()"
        [attr.cy]="middle()"
        [attr.r]="radius()"
        fill="none"
        [attr.stroke]="colour()"
        stroke-width="3"
        stroke-linecap="round"
        [attr.stroke-dasharray]="done() + ' 999'"
        [attr.transform]="turn()"
      />
      <text
        text-anchor="middle"
        [attr.x]="middle()"
        [attr.y]="middle() + size() * 0.18"
        [attr.fill]="colour()"
        [style.font-size.px]="size() * 0.5"
      >
        {{ level() }}
      </text>
    </svg>
  `,
  host: {
    class: 'faceit-badge',
    role: 'img',
    '[attr.aria-label]': '"FACEIT " + level()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FaceitBadge {
  readonly level = input.required<number>();
  readonly size = input(46);

  protected readonly colour = computed(
    () => FACEIT_COLOURS[Math.min(FACEIT_LEVELS, Math.max(1, this.level())) - 1],
  );
  protected readonly middle = computed(() => this.size() / 2);
  protected readonly radius = computed(() => this.size() / 2 - 4);
  protected readonly arc = computed(() => 2 * Math.PI * this.radius() * FACEIT_ARC);
  protected readonly done = computed(() => (this.arc() * this.level()) / FACEIT_LEVELS);
  protected readonly turn = computed(() => `rotate(126 ${this.middle()} ${this.middle()})`);
}
