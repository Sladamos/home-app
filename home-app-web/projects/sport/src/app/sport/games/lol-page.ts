import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { LolAccountState, LolGame, LolQueue, LolRank } from '../data/games-models';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { GamesTop } from './games-top';
import { LolLiveDialog } from './lol-live-dialog';
import { LolMatchDialog } from './lol-match-dialog';
import { LolChampionOrder, LolStatsService } from './lol-stats.service';
import { LOL_QUEUE_CHOICES, LolService } from './lol.service';

const SHOWN_GAMES = 20;
const TOP_CHAMPIONS = 5;
const SHOWN_CHAMPIONS = 10;
const SHOWN_MASTERIES = 5;
const GOOD_SHARE = 55;
const BAD_SHARE = 45;
const SECONDS = 60;
const RANKED: readonly LolQueue[] = ['SOLO', 'FLEX'];
const DONUT_RADIUS = 37;
const CHAMPION_ORDERS: readonly LolChampionOrder[] = ['WORST', 'BEST'];

@Component({
  selector: 'app-lol-page',
  imports: [GamesTop, LineChart, LolLiveDialog, LolMatchDialog, TranslocoDirective],
  templateUrl: './lol-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LolPage implements OnInit {
  private readonly lolStatsService = inject(LolStatsService);
  private readonly translocoService = inject(TranslocoService);
  protected readonly lolService = inject(LolService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly queues = LOL_QUEUE_CHOICES;
  protected readonly championOrders = CHAMPION_ORDERS;
  protected readonly record = this.lolService.reading.record;
  protected readonly ranked = computed(() => RANKED.includes(this.lolService.queue() as LolQueue));
  protected readonly rankQueue = computed<LolQueue>(() =>
    this.lolService.queue() === 'FLEX' ? 'FLEX' : 'SOLO',
  );
  protected readonly icons = computed(
    () => new Map((this.record()?.accounts ?? []).map((account) => [account.riotId, account.icon])),
  );
  protected readonly problems = computed(() =>
    (this.record()?.accounts ?? []).filter((account) => account.problem),
  );
  protected readonly playing = computed(() =>
    this.lolService.shownAccounts().filter((account) => account.live),
  );
  protected readonly games = this.lolService.games;
  protected readonly shown = computed(() => this.games().slice(0, SHOWN_GAMES));
  protected readonly pointsKnown = computed(
    () => this.ranked() && this.shown().some((game) => game.points !== null),
  );
  protected readonly summary = computed(() => this.lolStatsService.summaryOf(this.games()));
  protected readonly donut = computed(() => {
    const summary = this.summary();
    const length = 2 * Math.PI * DONUT_RADIUS;
    const won = summary.count ? (length * summary.wins) / summary.count : 0;
    return {
      dash: `${won} ${length}`,
      share: summary.count ? Math.round((summary.wins * 100) / summary.count) : 0,
    };
  });
  protected readonly duos = computed(() => this.lolStatsService.duosOf(this.games()));
  protected readonly masteries = computed(() => {
    const account = this.lolService.choice().account;
    return (this.record()?.masteries ?? [])
      .filter((mastery) => account === 'ALL' || mastery.riotId === account)
      .sort((one, other) => other.points - one.points)
      .slice(0, SHOWN_MASTERIES);
  });
  protected readonly topChampions = computed(() =>
    this.lolStatsService.mostPlayed(this.games(), TOP_CHAMPIONS),
  );
  protected readonly champions = computed(() =>
    this.lolStatsService
      .championsOf(this.games(), this.lolService.championOrder())
      .slice(0, SHOWN_CHAMPIONS),
  );
  protected readonly wins = computed(() => {
    const games = this.games();
    const won = games.filter((game) => game.win).length;
    return {
      games: games.length,
      share: games.length ? Math.round((won * 100) / games.length) : 0,
      kda: this.lolStatsService.kdaOf(games),
    };
  });
  protected readonly chartAccount = computed(() => {
    const account = this.lolService.choice().account;
    if (account !== 'ALL') {
      return account;
    }
    return (
      this.lolStatsService.bestAccount(this.record()?.accounts ?? [], this.rankQueue())?.riotId ??
      null
    );
  });
  protected readonly series = computed<readonly ChartSeries[]>(() => {
    const account = this.chartAccount();
    if (!this.ranked() || !account) {
      return [];
    }
    const choice = { account, queue: this.rankQueue() };
    const line = this.lolStatsService.rankLineOf(this.record()?.rankHistory ?? [], choice);
    if (line.length < 2) {
      return [];
    }
    const points = line.map((point) => ({
      x: Date.parse(point.at),
      y: point.score,
      label: `${this.day(point.at)}: ${this.tierName(point.tier)} ${point.division} ${point.points} LP`,
    }));
    return [{ name: account, colour: 'var(--lol)', points, dots: line.length <= 60 }];
  });

  protected readonly tierLabel = (score: number): string => this.lolStatsService.tierLabel(score);
  protected readonly dayLabel = (time: number): string =>
    this.localFormatService.dayAndMonth(new Date(time).toISOString().slice(0, 10));

  ngOnInit(): void {
    this.lolService.open();
  }

  protected rankOf(account: LolAccountState, queue: LolQueue): LolRank | null {
    return account.ranks.find((rank) => rank.queue === queue) ?? null;
  }

  protected otherQueue(): LolQueue {
    return this.rankQueue() === 'SOLO' ? 'FLEX' : 'SOLO';
  }

  protected tierName(tier: string): string {
    return this.translocoService.translate(`sport.games.lol.tiers.${tier}`);
  }

  protected openGame(game: LolGame): void {
    this.lolService.openMatch({ id: game.id, server: game.server });
  }

  protected minutes(seconds: number): number {
    return Math.round(seconds / SECONDS);
  }

  protected liveMinutes(startedAt: string): number {
    const readAt = this.record()?.readAt ?? startedAt;
    return Math.max(0, Math.round((Date.parse(readAt) - Date.parse(startedAt)) / 60_000));
  }

  protected shareClass(share: number): string {
    return share > GOOD_SHARE ? 'up' : share < BAD_SHARE ? 'down' : '';
  }

  protected day(at: string): string {
    return this.localFormatService.shortDate(at.slice(0, 10));
  }

  protected nameOf(riotId: string): string {
    return riotId.split('#')[0];
  }
}
