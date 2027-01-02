import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { LolLivePlayer } from '../data/games-models';
import { SportModal } from '../shared/sport-modal';
import { LolBuildPanel } from './lol-build';
import { LolService } from './lol.service';

interface LolLiveTeam {
  readonly own: boolean;
  readonly players: readonly LolLivePlayer[];
}

@Component({
  selector: 'app-lol-live-dialog',
  imports: [SportModal, TranslocoDirective, LolBuildPanel],
  template: `
    <app-sport-modal
      *transloco="let t"
      testId="lol-live-dialog"
      size="wide"
      [heading]="heading() ?? t('sport.chess.reading')"
      (closed)="closed.emit()"
    >
      @if (lolService.live.state() === 'FAILED') {
        <div class="empty">{{ t(lolService.live.problem() ?? 'sport.error.unexpected') }}</div>
      } @else if (!lolService.live.record()) {
        <p class="count" role="status">{{ t('sport.chess.reading') }}</p>
      }
      @if (lolService.live.record()?.build; as build) {
        <div class="seg build-tabs" role="tablist">
          <button
            type="button"
            role="tab"
            data-testid="lol-live-tab-build"
            [attr.aria-selected]="tab() === 'build'"
            [attr.aria-pressed]="tab() === 'build'"
            (click)="tab.set('build')"
          >
            {{ t('sport.games.lol.tabs.liveBuild') }}
          </button>
          <button
            type="button"
            role="tab"
            data-testid="lol-live-tab-teams"
            [attr.aria-selected]="tab() === 'teams'"
            [attr.aria-pressed]="tab() === 'teams'"
            (click)="tab.set('teams')"
          >
            {{ t('sport.games.lol.tabs.teams') }}
          </button>
        </div>
        @if (tab() === 'build') {
          <app-lol-build [advice]="build" />
        }
      }
      @if (!lolService.live.record()?.build || tab() === 'teams') {
        @for (team of teams(); track $index) {
          <table class="games-scoreboard" data-testid="lol-live-team">
            <colgroup>
              <col class="wide" />
              <col />
              <col />
            </colgroup>
            <thead>
              <tr>
                <th scope="col">
                  {{ t(team.own ? 'sport.games.lol.ownTeam' : 'sport.games.lol.rivals') }}
                </th>
                <th scope="col">{{ t('sport.games.rank') }}</th>
                <th scope="col" class="num">{{ t('sport.games.lol.seasonWins') }}</th>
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
                        ><b>{{ player.riotId }}</b
                        ><br /><span class="hint">{{ player.champion }}</span></span
                      >
                    </span>
                  </td>
                  <td>
                    @if (player.rank; as rank) {
                      <span class="games-cell">
                        @if (rank.crest) {
                          <img class="game-pic small" [src]="rank.crest" alt="" />
                        }
                        {{ t('sport.games.lol.tiers.' + rank.tier) }} {{ rank.division }} ·
                        {{ rank.points }} LP
                      </span>
                    } @else {
                      {{ t('sport.games.lol.unranked') }}
                    }
                  </td>
                  <td class="num">{{ player.winShare === null ? '—' : player.winShare + '%' }}</td>
                </tr>
              }
            </tbody>
          </table>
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
export class LolLiveDialog {
  private readonly translocoService = inject(TranslocoService);
  protected readonly lolService = inject(LolService);

  readonly closed = output();

  protected readonly tab = signal<'build' | 'teams'>('build');

  protected readonly heading = computed(() => {
    const live = this.lolService.live.record();
    if (!live) {
      return null;
    }
    const queue = this.translocoService.translate(`sport.games.lol.queues.${live.queue}`);
    return this.translocoService.translate('sport.games.lol.liveHeading', {
      riotId: live.riotId,
      queue,
    });
  });
  protected readonly teams = computed<readonly LolLiveTeam[]>(() => {
    const players = this.lolService.live.record()?.players ?? [];
    const ownTeam = players.find((player) => player.own)?.team ?? players[0]?.team;
    return [
      { own: true, players: players.filter((player) => player.team === ownTeam) },
      { own: false, players: players.filter((player) => player.team !== ownTeam) },
    ].filter((team) => team.players.length);
  });
}
