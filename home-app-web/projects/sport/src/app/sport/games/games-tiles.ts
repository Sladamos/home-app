import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { CsService } from './cs.service';
import { FaceitBadge, PremierBadge } from './game-badges';
import { LolStatsService } from './lol-stats.service';
import { LolService } from './lol.service';

const PERCENT = 100;

@Component({
  selector: 'app-games-tiles',
  imports: [FaceitBadge, PremierBadge, RouterLink, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (lolService.accounts().length) {
        <a
          class="tile overview-tile"
          routerLink="/lol"
          data-testid="overview-lol"
          style="--c: var(--lol)"
        >
          <span class="tile-label">{{ t('sport.games.lol.soloTile') }}</span>
          <span class="games-rank">
            @if (solo()?.rank?.crest; as crest) {
              <img class="games-crest small" [src]="crest" alt="" />
            }
            <strong>
              @if (solo()?.rank; as rank) {
                {{ t('sport.games.lol.tiers.' + rank.tier) }} {{ rank.division }}
                <span class="games-lp">{{ rank.points }} LP</span>
              } @else {
                —
              }
            </strong>
          </span>
          @if (solo(); as best) {
            <span class="tile-sub"
              >{{ best.riotId }}
              @if (best.change !== null) {
                ·
                <span [class]="best.change >= 0 ? 'up' : 'down'">{{
                  t('sport.games.lol.pointsInMonth', {
                    change: (best.change > 0 ? '+' : '') + best.change,
                  })
                }}</span>
              }
            </span>
          }
        </a>
      }
      @if (csService.steamId()) {
        <a
          class="tile overview-tile"
          routerLink="/cs"
          data-testid="overview-cs"
          style="--c: var(--cs)"
        >
          <span class="tile-label">{{ t('sport.side.cs') }}</span>
          <span class="games-rank">
            @if (cs()?.premier; as premier) {
              <app-premier-badge [rating]="premier" />
            }
            @if (cs()?.faceitLevel; as level) {
              <app-faceit-badge [level]="level" [size]="34" />
            }
            @if (!cs()?.premier && !cs()?.faceitLevel) {
              <strong>—</strong>
            }
          </span>
          @if (cs(); as shown) {
            <span class="tile-sub">
              @if (shown.killsPerDeath !== null) {
                {{ localFormatService.number(shown.killsPerDeath, 2) }} K/D ·
              }
              {{
                t('sport.games.cs.recentHours', {
                  hours: localFormatService.number(shown.hoursTwoWeeks, 1),
                })
              }}</span
            >
          }
        </a>
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GamesTiles {
  private readonly lolStatsService = inject(LolStatsService);
  protected readonly lolService = inject(LolService);
  protected readonly csService = inject(CsService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly solo = computed(() => {
    const record = this.lolService.reading.record();
    if (!record) {
      return null;
    }
    const best = this.lolStatsService.bestAccount(record.accounts, 'SOLO');
    if (!best) {
      return null;
    }
    const choice = { account: best.riotId, queue: 'SOLO' as const };
    return {
      riotId: best.riotId,
      rank: best.ranks.find((rank) => rank.queue === 'SOLO') ?? null,
      change: this.lolStatsService.changeOf(record.rankHistory, choice, record.readAt),
    };
  });
  protected readonly cs = computed(() => {
    const record = this.csService.reading.record();
    if (!record) {
      return null;
    }
    const lifetime = record.lifetime;
    return {
      premier: record.ranks?.premier ?? null,
      faceitLevel: record.ranks?.faceitLevel ?? null,
      hoursTwoWeeks: record.profile.hoursTwoWeeks,
      killsPerDeath: lifetime?.deaths
        ? Math.round((lifetime.kills / lifetime.deaths) * PERCENT) / PERCENT
        : null,
    };
  });
}
