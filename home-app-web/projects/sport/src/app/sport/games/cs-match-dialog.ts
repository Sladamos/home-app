import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CsMatch, CsPlayer } from '../data/games-models';
import { SportModal } from '../shared/sport-modal';

interface CsTeam {
  readonly won: boolean;
  readonly score: number;
  readonly players: readonly CsPlayer[];
}

@Component({
  selector: 'app-cs-match-dialog',
  imports: [SportModal, TranslocoDirective],
  template: `
    <app-sport-modal
      *transloco="let t"
      testId="cs-match-dialog"
      size="wide"
      [heading]="heading()"
      (closed)="closed.emit()"
    >
      <div class="games-match-line">
        <b [class]="outcomeClass()">{{ match().ownScore }}:{{ match().otherScore }}</b>
        <span>{{ match().kills }}-{{ match().deaths }}-{{ match().assists }}</span>
        <span class="hint">ADR {{ match().damagePerRound }} · HS {{ match().headshotShare }}%</span>
        @if (match().rank !== null) {
          <b>{{ localFormatService.number(match().rank!) }}</b>
        }
      </div>
      @for (team of teams(); track $index) {
        <table class="games-scoreboard" data-testid="cs-team">
          <colgroup>
            <col class="wide" />
            <col />
            <col />
            <col />
            <col />
          </colgroup>
          <thead>
            <tr>
              <th scope="col" [class]="team.won ? 'up' : 'down'">
                {{ t(team.won ? 'sport.games.won' : 'sport.games.lost') }} · {{ team.score }}
              </th>
              <th scope="col" class="num">K-D-A</th>
              <th scope="col" class="num">K/D</th>
              <th scope="col" class="num">ADR</th>
              <th scope="col" class="num">HS</th>
            </tr>
          </thead>
          <tbody>
            @for (player of team.players; track player.steamId) {
              <tr [class.own]="player.own">
                <td>
                  <span class="games-cell">
                    @if (player.avatar) {
                      <img class="game-pic" [src]="player.avatar" alt="" />
                    }
                    <b>{{ player.name }}</b>
                    @if (player.mate) {
                      <span class="pill games-tag">{{ t('sport.games.withYou') }}</span>
                    }
                  </span>
                </td>
                <td class="num">{{ player.kills }}-{{ player.deaths }}-{{ player.assists }}</td>
                <td class="num" [class]="player.kills >= player.deaths ? 'up' : 'down'">
                  {{ localFormatService.number(player.kills / (player.deaths || 1), 2) }}
                </td>
                <td class="num">{{ player.damagePerRound }}</td>
                <td class="num">{{ player.headshotShare }}%</td>
              </tr>
            }
          </tbody>
        </table>
      }
    </app-sport-modal>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CsMatchDialog {
  private readonly translocoService = inject(TranslocoService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly match = input.required<CsMatch>();
  readonly closed = output();

  protected readonly heading = computed(() => {
    const match = this.match();
    const source = this.translocoService.translate(`sport.games.cs.sources.${match.source}`);
    const day = this.localFormatService.shortDate(match.finishedAt.slice(0, 10));
    return `${match.map}, ${day} · ${source}`;
  });
  protected readonly outcomeClass = computed(() => {
    const outcome = this.match().outcome;
    return outcome === 'WIN' ? 'up' : outcome === 'LOSS' ? 'down' : '';
  });
  protected readonly teams = computed<readonly CsTeam[]>(() => {
    const match = this.match();
    const allies = match.players.filter((player) => player.ally);
    const rivals = match.players.filter((player) => !player.ally);
    return [
      { won: match.outcome === 'WIN', score: match.ownScore, players: allies },
      { won: match.outcome === 'LOSS', score: match.otherScore, players: rivals },
    ].filter((team) => team.players.length);
  });
}
