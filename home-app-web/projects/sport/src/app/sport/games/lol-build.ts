import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { LolBuildAdvice, LolOptionalItem } from '../data/games-models';

const FEW_RIVAL_GAMES = 10;

@Component({
  selector: 'app-lol-build',
  imports: [TranslocoDirective],
  template: `
    <div class="lol-build" *transloco="let t" data-testid="lol-build">
      <div class="versus">
        <div class="vs-side">
          <img class="game-pic vs-pic" [src]="advice().you.picture" alt="" />
          <div>
            <b>{{ advice().you.name }}</b>
            @if (advice().position) {
              <div class="hint">{{ t('sport.games.lol.positions.' + advice().position) }}</div>
            }
          </div>
        </div>
        <span class="vs">VS</span>
        <div class="vs-side right">
          @if (advice().rival; as rival) {
            <div>
              <b data-testid="lol-build-rival">{{ rival.name }}</b>
              @if (advice().position) {
                <div class="hint">{{ t('sport.games.lol.positions.' + advice().position) }}</div>
              }
            </div>
            <img class="game-pic vs-pic" [src]="rival.picture" alt="" />
          } @else {
            <span class="hint">{{ t(texts + 'noRival') }}</span>
          }
        </div>
      </div>
      @if (advice().games === 0) {
        <div class="empty" data-testid="lol-build-empty">{{ t(texts + 'noGames') }}</div>
      } @else {
        <div class="build-source">
          <span class="hint" data-testid="lol-build-source">{{
            t(plural(advice().olderPatch ? 'sourceOlder' : 'source', advice().games), {
              count: advice().games,
              patch: advice().patch,
            })
          }}</span>
          @if (advice().rival; as rival) {
            <span class="pill" [class.warn]="fewRivalGames()">{{
              t(plural(fewRivalGames() ? 'fewRivalGames' : 'rivalGames', advice().rivalGames), {
                count: advice().rivalGames,
                name: rival.name,
              })
            }}</span>
          }
        </div>
        <section class="card">
          <h3>
            {{ t(texts + 'builds') }}<span class="grow"></span>
            @if (advice().start.length) {
              <span class="hint">{{ t(texts + 'start') }}</span>
              @for (item of advice().start; track $index) {
                <img class="game-pic" [src]="item.picture" [title]="item.name" alt="" />
              }
            }
          </h3>
          @for (build of advice().builds; track $index; let index = $index) {
            <div class="build-row" data-testid="lol-build-row">
              <div class="build-head">
                <b>{{ t(texts + 'build', { number: index + 1 }) }}</b>
                <span class="hint">{{
                  t(plural('games', build.games), { count: build.games, wins: build.winShare })
                }}</span>
              </div>
              <div class="build-items">
                @for (item of build.items; track $index; let first = $first) {
                  @if (!first) {
                    <span class="arrow">›</span>
                  }
                  <div class="slot">
                    <img class="game-pic slot-pic" [src]="item.picture" alt="" />
                    <span>{{ item.name }}</span>
                  </div>
                }
                @if (build.boots; as boots) {
                  <span class="arrow">+</span>
                  <div class="slot">
                    <img class="game-pic slot-pic" [src]="boots.picture" alt="" />
                    <span>{{ boots.name }}</span>
                  </div>
                }
              </div>
            </div>
          }
        </section>
        @if (advice().defensive.length || advice().offensive.length) {
          <div class="cards">
            @for (kind of optionalKinds(); track kind.name) {
              <section class="card">
                <h3>{{ t(texts + kind.name) }}</h3>
                @for (option of kind.items; track option.item.id) {
                  <div class="option" [class.fits]="option.fits" data-testid="lol-build-option">
                    <img class="game-pic" [src]="option.item.picture" alt="" />
                    <div class="option-text">
                      <b>{{ option.item.name }}</b>
                      <div class="hint">
                        @if (option.fits) {
                          <span class="fit">{{ t(texts + 'fits') }}</span>
                          @if (option.against; as against) {
                            {{
                              t(texts + 'against', {
                                name: against.name,
                                share: option.againstShare,
                              })
                            }}
                          }
                        } @else {
                          {{ t(texts + 'whenNeeded') }}
                        }
                      </div>
                    </div>
                    <span class="hint share">{{
                      t(texts + 'bought', { share: option.share })
                    }}</span>
                  </div>
                }
              </section>
            }
          </div>
        }
        @if (advice().runes.length) {
          <section class="card">
            <h3>{{ t(texts + 'runes') }}</h3>
            <div class="cards">
              @for (page of advice().runes; track $index) {
                <div class="rune-page" data-testid="lol-build-runes">
                  <span class="hint">{{
                    t(plural('games', page.games), { count: page.games, wins: page.winShare })
                  }}</span>
                  <div class="rune-line">
                    <img class="rune small" [src]="page.primaryStyle.picture" alt="" />
                    <b>{{ page.primaryStyle.name }}</b>
                  </div>
                  @if (page.primary[0]; as keystone) {
                    <div class="rune-line">
                      <img class="rune keystone" [src]="keystone.picture" alt="" />
                      <div>
                        <b>{{ keystone.name }}</b>
                        <div class="rune-line">
                          @for (rune of page.primary.slice(1); track $index) {
                            <img class="rune" [src]="rune.picture" [title]="rune.name" alt="" />
                          }
                        </div>
                        <div class="hint">{{ namesOf(page.primary.slice(1)) }}</div>
                      </div>
                    </div>
                  }
                  <div class="rune-line">
                    <img class="rune small" [src]="page.subStyle.picture" alt="" />
                    <b>{{ page.subStyle.name }}</b>
                    @for (rune of page.sub; track $index) {
                      <img class="rune" [src]="rune.picture" [title]="rune.name" alt="" />
                    }
                  </div>
                  <div class="hint">{{ namesOf(page.sub) }}</div>
                  <div class="rune-line">
                    @for (shard of page.shards; track $index) {
                      <img class="rune shard" [src]="shard.picture" alt="" />
                    }
                    <span class="hint">{{ shardNamesOf(page.shards, t) }}</span>
                  </div>
                </div>
              }
            </div>
          </section>
        }
        <div class="cards">
          <section class="card">
            <h3>{{ t(texts + 'spells') }}</h3>
            <div class="rune-line">
              @for (spell of advice().spells; track $index) {
                <img class="game-pic" [src]="spell.picture" alt="" />
              }
            </div>
          </section>
          <section class="card">
            <h3>{{ t(texts + 'skills') }}</h3>
            @if (advice().skillOrder.length) {
              <b data-testid="lol-build-skills">{{ advice().skillOrder.join(' > ') }}</b>
              <span class="hint">{{
                t(texts + 'firstSkills', { skills: advice().firstSkills.join(' ') })
              }}</span>
            }
          </section>
        </div>
      }
      @if (advice().yours; as yours) {
        <section class="card" data-testid="lol-build-yours">
          <h3>{{ t(texts + 'yours') }}</h3>
          <div class="build-items">
            @for (checked of yours.items; track $index; let first = $first) {
              @if (!first) {
                <span class="arrow">›</span>
              }
              <div class="slot">
                <span class="own-item" [class.hit]="checked.fits">
                  <img class="game-pic slot-pic" [src]="checked.item.picture" alt="" />
                  <i>{{ checked.fits ? '✓' : '!' }}</i>
                </span>
                <span>{{ checked.item.name }}</span>
              </div>
            }
          </div>
          @if (yours.missed.length) {
            <div class="hint" data-testid="lol-build-missed">
              {{ t(texts + 'missed') }}
              @for (missed of yours.missed; track missed.item.id; let last = $last) {
                <img class="game-pic small" [src]="missed.item.picture" alt="" />
                {{ missedOf(missed, t) }}{{ last ? '' : ' · ' }}
              }
            </div>
          }
        </section>
      }
    </div>
  `,
  styles: `
    img[src=''] {
      display: none;
    }
    .lol-build {
      display: grid;
      gap: 14px;
    }
    .versus {
      display: grid;
      grid-template-columns: 1fr auto 1fr;
      align-items: center;
      gap: 18px;
    }
    .vs-side {
      display: flex;
      align-items: center;
      gap: 14px;
    }
    .vs-side.right {
      justify-content: flex-end;
      text-align: right;
    }
    .vs-side b {
      font-size: 1.2rem;
    }
    .vs-pic {
      width: 72px;
      height: 72px;
      border-radius: 14px;
    }
    .vs {
      font-weight: 800;
      font-size: 1.6rem;
      letter-spacing: 0.06em;
      color: var(--muted);
    }
    .build-source {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      justify-content: center;
      align-items: center;
    }
    .pill.warn {
      border-color: var(--warn);
      color: var(--warn);
    }
    .grow {
      flex: 1;
    }
    .build-row {
      padding: 10px 0;
      border-top: 1px solid var(--line);
    }
    .build-row:first-of-type {
      border-top: 0;
    }
    .build-head {
      display: flex;
      gap: 12px;
      align-items: baseline;
      margin-bottom: 8px;
    }
    .build-items {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-start;
      gap: 6px;
    }
    .slot {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 4px;
      width: 92px;
      text-align: center;
    }
    .slot > span:last-child {
      font-size: 0.78rem;
      line-height: 1.15;
      color: var(--muted);
    }
    .slot-pic {
      width: 42px;
      height: 42px;
    }
    .arrow {
      color: var(--muted);
      font-size: 1.3rem;
      margin-top: 10px;
    }
    .option {
      display: flex;
      gap: 12px;
      align-items: center;
      padding: 8px;
      border-radius: 10px;
      opacity: 0.75;
    }
    .option.fits {
      opacity: 1;
      background: color-mix(in srgb, var(--ok) 9%, transparent);
    }
    .option-text {
      flex: 1;
      min-width: 0;
    }
    .fit {
      display: inline-block;
      padding: 1px 7px;
      border-radius: 999px;
      background: color-mix(in srgb, var(--ok) 25%, transparent);
      color: var(--ok);
      font-weight: 600;
      margin-right: 4px;
    }
    .share {
      white-space: nowrap;
      text-align: right;
    }
    .rune-page {
      display: grid;
      gap: 8px;
      align-content: start;
    }
    .rune-line {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }
    .rune {
      width: 28px;
      height: 28px;
      flex: none;
    }
    .rune.small {
      width: 22px;
      height: 22px;
    }
    .rune.keystone {
      width: 46px;
      height: 46px;
    }
    .rune.shard {
      width: 22px;
      height: 22px;
      border-radius: 50%;
      background: #0006;
    }
    .own-item {
      position: relative;
      display: inline-flex;
    }
    .own-item i {
      position: absolute;
      right: -5px;
      bottom: -5px;
      width: 17px;
      height: 17px;
      border-radius: 50%;
      font-style: normal;
      font-size: 0.7rem;
      font-weight: 800;
      display: grid;
      place-items: center;
      color: #fff;
      background: var(--warn);
    }
    .own-item.hit i {
      background: var(--ok);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LolBuildPanel {
  readonly advice = input.required<LolBuildAdvice>();

  protected readonly texts = 'sport.games.lol.build.';
  private readonly localFormatService = inject(LocalFormatService);

  protected readonly fewRivalGames = computed(() => this.advice().rivalGames < FEW_RIVAL_GAMES);
  protected readonly optionalKinds = computed(() =>
    [
      { name: 'defensive', items: this.advice().defensive },
      { name: 'offensive', items: this.advice().offensive },
    ].filter((kind) => kind.items.length),
  );

  protected plural(name: string, count: number): string {
    return this.localFormatService.pluralKey(this.texts + name, count);
  }

  protected namesOf(runes: readonly { readonly name: string }[]): string {
    return runes
      .map((rune) => rune.name)
      .filter(Boolean)
      .join(' · ');
  }

  protected shardNamesOf(
    shards: readonly { readonly id: number }[],
    translate: (key: string) => string,
  ): string {
    return shards.map((shard) => translate(this.texts + 'shards.' + shard.id)).join(' · ');
  }

  protected missedOf(
    option: LolOptionalItem,
    translate: (key: string, params?: object) => string,
  ): string {
    return option.against
      ? translate(this.texts + 'missedAgainst', {
          name: option.item.name,
          against: option.against.name,
        })
      : option.item.name;
  }
}
