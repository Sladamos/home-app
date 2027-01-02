import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CsMatch, CsSource } from '../data/games-models';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { CsHabitsCard } from './cs-habits';
import { CsMatchDialog } from './cs-match-dialog';
import { CsSourceChoice, CsStatsService } from './cs-stats.service';
import { CsService } from './cs.service';
import { FaceitBadge, PremierBadge } from './game-badges';
import { GamesTop } from './games-top';

const SHOWN_MATCHES = 20;
const CHART_SOURCES: readonly CsSource[] = ['PREMIER', 'FACEIT'];
const PERCENT = 100;
const GOOD_SHARE = 55;
const BAD_SHARE = 45;

@Component({
  selector: 'app-cs-page',
  imports: [
    CsHabitsCard,
    CsMatchDialog,
    FaceitBadge,
    GamesTop,
    LineChart,
    PremierBadge,
    TranslocoDirective,
  ],
  templateUrl: './cs-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CsPage implements OnInit {
  private readonly csStatsService = inject(CsStatsService);
  private readonly translocoService = inject(TranslocoService);
  protected readonly csService = inject(CsService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly record = this.csService.reading.record;
  protected readonly ranks = computed(() => this.record()?.ranks ?? null);
  protected readonly sourceChoices = computed<readonly CsSourceChoice[]>(() => [
    'ALL',
    ...this.csService.sources(),
  ]);
  protected readonly summary = computed(() =>
    this.csStatsService.summaryOf(this.csService.matches()),
  );
  protected readonly shown = computed(() => this.csService.matches().slice(0, SHOWN_MATCHES));
  protected readonly maps = computed(() => this.csStatsService.mapsOf(this.csService.matches()));
  protected readonly premierChange = computed(() => this.changeOf('PREMIER'));
  protected readonly faceitChange = computed(() => this.changeOf('FACEIT'));
  protected readonly toNextLevel = computed(() => {
    const ranks = this.ranks();
    return ranks?.faceitLevel && ranks.faceitElo
      ? this.csStatsService.toNextLevel(ranks.faceitLevel, ranks.faceitElo)
      : null;
  });
  protected readonly lifetime = computed(() => {
    const lifetime = this.record()?.lifetime;
    if (!lifetime?.deaths) {
      return null;
    }
    return {
      killsPerDeath: Math.round((lifetime.kills / lifetime.deaths) * PERCENT) / PERCENT,
      headshotShare: lifetime.kills
        ? Math.round((lifetime.headshotKills * PERCENT * 10) / lifetime.kills) / 10
        : 0,
    };
  });
  protected readonly weapons = computed(() => {
    const weapons = this.record()?.weapons ?? [];
    const total = weapons.reduce((sum, weapon) => sum + weapon.kills, 0);
    const most = weapons[0]?.kills ?? 0;
    return weapons.slice(0, 8).map((weapon) => ({
      ...weapon,
      width: most ? (weapon.kills * PERCENT) / most : 0,
      share: total ? Math.round((weapon.kills * PERCENT) / total) : 0,
    }));
  });
  protected readonly skills = computed(() => {
    const skills = this.ranks()?.skills;
    return skills
      ? (['aim', 'positioning', 'utility', 'clutch', 'opening'] as const).map((name) => ({
          name,
          value: Math.round(skills[name]),
        }))
      : [];
  });
  protected readonly multikills = computed(() => {
    const multikills = this.record()?.multikills;
    return multikills
      ? [
          { name: 'sport.games.cs.three', count: multikills.three },
          { name: 'sport.games.cs.four', count: multikills.four },
          { name: 'sport.games.cs.ace', count: multikills.five },
        ]
      : [];
  });
  protected readonly charts = computed(() =>
    CHART_SOURCES.map((source) => ({ source, series: this.seriesOf(source) })).filter(
      (chart) => chart.series.length,
    ),
  );

  protected readonly rankLabel = (value: number): string => this.localFormatService.number(value);
  protected readonly dayLabel = (time: number): string =>
    this.localFormatService.dayAndMonth(new Date(time).toISOString().slice(0, 10));

  ngOnInit(): void {
    this.csService.open();
  }

  protected open(match: CsMatch): void {
    this.csService.opened.set(match);
  }

  protected signed(change: number): string {
    return change > 0 ? `+${change}` : change < 0 ? `−${Math.abs(change)}` : '0';
  }

  protected shareClass(share: number): string {
    return share > GOOD_SHARE ? 'up' : share < BAD_SHARE ? 'down' : '';
  }

  protected day(at: string): string {
    return this.localFormatService.shortDate(at.slice(0, 10));
  }

  private changeOf(source: CsSource): number | null {
    const record = this.record();
    return record
      ? this.csStatsService.changeOf(record.matches, { source, now: record.readAt })
      : null;
  }

  private seriesOf(source: CsSource): readonly ChartSeries[] {
    const line = this.csStatsService.rankLineOf(this.record()?.matches ?? [], source);
    if (line.length < 2) {
      return [];
    }
    const points = line.map((match) => ({
      x: Date.parse(match.finishedAt),
      y: match.rank!,
      label: `${this.day(match.finishedAt)}: ${this.localFormatService.number(match.rank!)}`,
    }));
    const name = this.translocoService.translate(`sport.games.cs.sources.${source}`);
    const colour = source === 'FACEIT' ? 'var(--faceit)' : 'var(--cs)';
    return [{ name, colour, points, dots: line.length <= 60 }];
  }
}
