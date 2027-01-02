import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { SettingsBox } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { GameKey, LOL_SERVERS, LolServer } from '../data/games-models';
import { GamesSettingsService } from './games-settings.service';

@Component({
  selector: 'app-game-key-state',
  imports: [TranslocoDirective],
  template: `
    <div class="games-setting-row" *transloco="let t" [attr.data-testid]="'game-key-' + key()">
      <span>{{ t('sport.games.keys.' + key()) }}</span>
      @if (gamesSettingsService.knows(key())) {
        <span class="meta">{{ t('sport.games.keyKnown') }}</span>
      } @else {
        <span class="meta">
          {{ t('sport.games.keyMissing') }} <code>{{ property() }}</code>
        </span>
      }
    </div>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GameKeyState {
  protected readonly gamesSettingsService = inject(GamesSettingsService);
  readonly key = input.required<GameKey>();
  protected readonly property = computed(
    () => `home-app.sport.games.keys.${this.key().toLowerCase()}`,
  );
}

@Component({
  selector: 'app-games-settings',
  imports: [GameKeyState, SettingsBox, TranslocoDirective],
  template: `
    <app-settings-box
      *transloco="let t"
      data-testid="games-settings"
      [heading]="t('sport.side.games')"
    >
      <h4 class="games-settings-part">{{ t('sport.side.cs') }}</h4>
      <form class="games-setting-row" (submit)="$event.preventDefault(); connectSteam()">
        <span>{{ t('sport.games.steamProfile') }}</span>
        <span class="chess-setting">
          <input
            class="in"
            type="text"
            autocomplete="off"
            spellcheck="false"
            maxlength="200"
            data-testid="steam-profile"
            [attr.aria-label]="t('sport.games.steamProfile')"
            [placeholder]="t('sport.games.steamProfileHint')"
            [value]="steamTyped()"
            (input)="steamTyped.set($any($event.target).value)"
            (change)="connectSteam()"
          />
          @if (gamesSettingsService.settings()?.steamId) {
            <button
              type="button"
              class="btn"
              data-testid="steam-forget"
              (click)="gamesSettingsService.forgetSteam()"
            >
              {{ t('sport.chess.forget') }}
            </button>
          }
        </span>
      </form>
      <app-game-key-state key="STEAM" />
      <app-game-key-state key="LEETIFY" />

      <h4 class="games-settings-part">{{ t('sport.side.lol') }}</h4>
      <app-game-key-state key="RIOT" />
      <ul class="games-accounts" data-testid="lol-accounts">
        @for (account of gamesSettingsService.settings()?.lolAccounts ?? []; track account.riotId) {
          <li data-testid="lol-account-row">
            <span>{{ account.riotId }} · {{ account.server }}</span>
            <button
              type="button"
              class="btn"
              [attr.aria-label]="t('sport.games.lol.removeAccount', { riotId: account.riotId })"
              (click)="gamesSettingsService.removeLolAccount(account.riotId)"
            >
              {{ t('sport.games.lol.remove') }}
            </button>
          </li>
        }
      </ul>
      <form class="games-setting-row" (submit)="$event.preventDefault(); addAccount()">
        <span>{{ t('sport.games.lol.newAccount') }}</span>
        <span class="chess-setting">
          <select
            class="in"
            data-testid="lol-server"
            [attr.aria-label]="t('sport.games.lol.server')"
            [value]="server()"
            (change)="server.set($any($event.target).value)"
          >
            @for (one of servers; track one) {
              <option [value]="one">{{ one }}</option>
            }
          </select>
          <input
            class="in"
            type="text"
            autocomplete="off"
            spellcheck="false"
            maxlength="30"
            data-testid="lol-riot-id"
            [attr.aria-label]="t('sport.games.lol.riotId')"
            placeholder="Nick#EUNE"
            [value]="riotIdTyped()"
            (input)="riotIdTyped.set($any($event.target).value)"
            (change)="addAccount()"
          />
          <button type="submit" class="btn primary" data-testid="lol-add-account">
            {{ t('sport.add') }}
          </button>
        </span>
      </form>
    </app-settings-box>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GamesSettings {
  protected readonly gamesSettingsService = inject(GamesSettingsService);
  protected readonly servers = LOL_SERVERS;
  protected readonly steamTyped = linkedSignal(
    () => this.gamesSettingsService.settings()?.steamId ?? '',
  );
  protected readonly riotIdTyped = signal('');
  protected readonly server = signal<LolServer>('EUNE');

  protected connectSteam(): void {
    const typed = this.steamTyped().trim();
    if (typed && typed !== this.gamesSettingsService.settings()?.steamId) {
      this.gamesSettingsService.connectSteam(typed);
    }
  }

  protected addAccount(): void {
    if (!this.riotIdTyped().trim()) {
      return;
    }
    this.gamesSettingsService.addLolAccount({ riotId: this.riotIdTyped(), server: this.server() });
    this.riotIdTyped.set('');
  }
}
