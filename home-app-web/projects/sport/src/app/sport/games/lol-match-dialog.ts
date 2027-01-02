import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  output,
  signal,
} from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { LolMatchPlayer } from '../data/games-models';
import { SportModal } from '../shared/sport-modal';
import { LolBuildPanel } from './lol-build';
import { LolStatsService } from './lol-stats.service';
import { LolService } from './lol.service';

const SECONDS = 60;
const PERCENT = 100;

interface LolTeam {
  readonly won: boolean;
  readonly players: readonly LolMatchPlayer[];
}

@Component({
  selector: 'app-lol-match-dialog',
  imports: [SportModal, TranslocoDirective, LolBuildPanel],
  template: `
    <app-sport-modal
      *transloco="let t"
      testId="lol-match-dialog"
      size="wide"
      [heading]="heading() ?? t('sport.chess.reading')"
      (closed)="closed.emit()"
    >
      @if (lolService.match.state() === 'FAILED') {
        <div class="empty">{{ t(lolService.match.problem() ?? 'sport.error.unexpected') }}</div>
      } @else if (!match()) {
        <p class="count" role="status">{{ t('sport.chess.reading') }}</p>
      }
      @if (match(); as shown) {
        @if (shown.build; as build) {
          <div class="seg build-tabs" role="tablist">
            <button
              type="button"
              role="tab"
              data-testid="lol-match-tab-board"
              [attr.aria-selected]="tab() === 'board'"
              [attr.aria-pressed]="tab() === 'board'"
              (click)="tab.set('board')"
            >
              {{ t('sport.games.lol.tabs.board') }}
            </button>
            <button
              type="button"
              role="tab"
              data-testid="lol-match-tab-build"
              [attr.aria-selected]="tab() === 'build'"
              [attr.aria-pressed]="tab() === 'build'"
              (click)="tab.set('build')"
            >
              {{ t('sport.games.lol.tabs.build') }}
            </button>
          </div>
          @if (tab() === 'build') {
            <app-lol-build [advice]="build" />
          }
        }
      }
      @if (match(); as shown) {
        @if (!shown.build || tab() === 'board') {
          <div
            class="games-banner"
            [style.background-image]="shown.splash ? 'url(' + shown.splash + ')' : null"
          >
            @if (game()?.badge; as badge) {
              <span class="pill games-tag" [attr.data-badge]="badge">{{ badge }}</span>
            }
            @if (game()?.multikill; as multikill) {
              <span class="pill games-tag multikill">{{
                t('sport.games.lol.multikills.' + multikill)
              }}</span>
            }
          </div>
          @if (own(); as player) {
            <div class="games-match-line">
              @if (player.keystone) {
                <img class="game-pic round" [src]="player.keystone" alt="" />
              }
              <span class="games-cell">
                @for (spell of player.spells; track $index) {
                  <img class="game-pic small" [src]="spell" alt="" />
                }
              </span>
              <b [class]="player.win ? 'up' : 'down'">{{
                t(player.win ? 'sport.games.won' : 'sport.games.lost')
              }}</b>
              <span>{{ player.kills }}/{{ player.deaths }}/{{ player.assists }}</span>
              <span class="hint"
                >{{ player.minions }} CS ·
                {{ t('sport.games.minutes', { minutes: minutes(shown.seconds) }) }}</span
              >
              @if (game()?.points; as points) {
                <b [class]="points > 0 ? 'up' : 'down'"
                  >{{ points > 0 ? '+' : '' }}{{ points }} LP</b
                >
              }
            </div>
          }
          @for (team of teams(); track $index) {
            <table class="games-scoreboard" data-testid="lol-team">
              <colgroup>
                <col class="wide" />
                <col class="items" />
                <col />
                <col class="damage" />
                <col />
                <col />
              </colgroup>
              <thead>
                <tr>
                  <th scope="col" [class]="team.won ? 'up' : 'down'">
                    {{ t(team.won ? 'sport.games.won' : 'sport.games.lost') }}
                  </th>
                  <th scope="col">{{ t('sport.games.lol.items') }}</th>
                  <th scope="col" class="num">K/D/A</th>
                  <th scope="col">{{ t('sport.games.lol.damage') }}</th>
                  <th scope="col" class="num">{{ t('sport.games.lol.vision') }}</th>
                  <th scope="col" class="num">CS</th>
                </tr>
              </thead>
              <tbody>
                @for (player of team.players; track player.riotId) {
                  <tr [class.own]="player.own">
                    <td>
                      <span class="games-cell">
                        @if (player.championPicture) {
                          <img class="game-pic" [src]="player.championPicture" alt="" />
                        }
                        <span
                          ><b>{{ nameOf(player.riotId) }}</b>
                          @if (mates().has(player.riotId)) {
                            <span class="pill games-tag">duo</span>
                          }
                          <br /><span class="hint"
                            >{{ player.champion }}
                            @if (player.rank; as rank) {
                              · {{ t('sport.games.lol.tiers.' + rank.tier) }} {{ rank.division }}
                            }
                          </span></span
                        >
                      </span>
                    </td>
                    <td class="games-items">
                      @for (item of player.items; track $index) {
                        <img class="game-pic item" [src]="item" alt="" />
                      }
                    </td>
                    <td class="num">{{ player.kills }}/{{ player.deaths }}/{{ player.assists }}</td>
                    <td>
                      <span class="games-bar"
                        ><i
                          [class]="team.won ? 'won' : 'lost'"
                          [style.width.%]="damageShare(player)"
                        ></i
                      ></span>
                      <span class="hint">{{ localFormatService.number(player.damage) }}</span>
                    </td>
                    <td class="num">{{ player.vision }}</td>
                    <td class="num">{{ player.minions }}</td>
                  </tr>
                }
              </tbody>
            </table>
          }
        }
      }
    </app-sport-modal>
  `,
  styles: `
    :host {
      display: contents;
    }
    .build-tabs {
      margin-bottom: 14px;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LolMatchDialog {
  private readonly translocoService = inject(TranslocoService);
  private readonly lolStatsService = inject(LolStatsService);
  protected readonly lolService = inject(LolService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly closed = output();

  protected readonly tab = signal<'board' | 'build'>('board');

  protected readonly match = this.lolService.match.record;
  protected readonly own = computed(
    () => this.match()?.players.find((player) => player.own) ?? null,
  );
  protected readonly game = computed(() => {
    const match = this.match();
    const own = this.own();
    return (
      this.lolService.reading
        .record()
        ?.games.find((game) => game.id === match?.id && game.riotId === own?.riotId) ?? null
    );
  });
  protected readonly mates = computed(() => {
    const games = this.lolService.reading.record()?.games ?? [];
    const duos = this.lolStatsService.duosOf(games).map((duo) => duo.riotId);
    const allies = (this.game()?.mates ?? []).map((mate) => mate.riotId);
    return new Set(allies.filter((ally) => duos.includes(ally)));
  });
  protected readonly heading = computed(() => {
    const match = this.match();
    if (!match) {
      return null;
    }
    const queue = this.translocoService.translate(`sport.games.lol.queues.${match.queue}`);
    const day = this.localFormatService.shortDate(match.playedAt.slice(0, 10));
    return [this.own()?.champion, queue, day].filter(Boolean).join(', ');
  });
  protected readonly teams = computed<readonly LolTeam[]>(() => {
    const players = this.match()?.players ?? [];
    const ownTeam = this.own()?.team ?? players[0]?.team;
    const sides = [
      players.filter((player) => player.team === ownTeam),
      players.filter((player) => player.team !== ownTeam),
    ];
    return sides.filter((side) => side.length).map((side) => ({ won: side[0].win, players: side }));
  });
  private readonly mostDamage = computed(() =>
    Math.max(1, ...(this.match()?.players ?? []).map((player) => player.damage)),
  );

  protected damageShare(player: LolMatchPlayer): number {
    return (player.damage * PERCENT) / this.mostDamage();
  }

  protected minutes(seconds: number): number {
    return Math.round(seconds / SECONDS);
  }

  protected nameOf(riotId: string): string {
    return riotId.split('#')[0];
  }
}
