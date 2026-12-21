import { ChangeDetectionStrategy, Component, computed, effect, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import {
  Flat,
  VISIT_ANSWERS,
  VISIT_GROUPS,
  VISIT_QUESTIONS,
  VisitAnswer,
} from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatTextService } from '../score/flat-text.service';
import { ChosenFlatService } from '../shared/chosen-flat.service';

const ICONS = { GOOD: 'check', WARNING: 'warning', BAD: 'close' } as const;

@Component({
  selector: 'app-visits-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('flat.side.visits') }}</h2>
      </div>
      @if (chosenFlatService.flat(); as flat) {
        <div class="picks">
          @for (option of chosenFlatService.flats(); track option.id) {
            <button
              type="button"
              data-testid="visit-pick"
              [attr.aria-pressed]="option.id === flat.id"
              (click)="choose(option)"
            >
              {{ option.name }}
              @if (option.status === 'VISIT' && option.visitAt) {
                <small>{{ flatTextService.visit(option.visitAt) }}</small>
              }
            </button>
          }
        </div>
        <div
          class="progress"
          role="progressbar"
          aria-valuemin="0"
          [attr.aria-label]="t('flat.side.visits')"
          [attr.aria-valuemax]="questionCount"
          [attr.aria-valuenow]="answered()"
        >
          <i [style.width.%]="(answered() / questionCount) * 100"></i>
        </div>
        <p class="muted" data-testid="checked-count">
          {{ t('flat.visit.checked', { count: answered(), all: questionCount }) }}
        </p>
        <div class="groups">
          @for (group of groups; track group.name) {
            <section class="box">
              <h3>{{ t('flat.visit.groups.' + group.name) }}</h3>
              @for (question of group.questions; track question) {
                <div class="check-row" [attr.data-testid]="'check-' + question">
                  <span>{{ t('flat.visit.questions.' + question) }}</span>
                  <span
                    class="answers"
                    role="group"
                    [attr.aria-label]="t('flat.visit.questions.' + question)"
                  >
                    @for (answer of answers; track answer) {
                      <button
                        type="button"
                        [class]="answer"
                        [attr.data-testid]="answer"
                        [attr.aria-label]="t('flat.visit.answers.' + answer)"
                        [attr.title]="t('flat.visit.answers.' + answer)"
                        [attr.aria-pressed]="flat.checks[question] === answer"
                        (click)="answerQuestion(flat, question, answer)"
                      >
                        <app-icon [name]="icons[answer]" />
                      </button>
                    }
                  </span>
                </div>
              }
            </section>
          }
        </div>
      } @else {
        <div class="empty">{{ t('flat.list.empty') }}</div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class VisitsPage {
  private readonly flatService = inject(FlatService);
  protected readonly chosenFlatService = inject(ChosenFlatService);
  protected readonly flatTextService = inject(FlatTextService);
  private readonly router = inject(Router);

  readonly id = input<string>();

  protected readonly groups = VISIT_GROUPS;
  protected readonly answers = VISIT_ANSWERS;
  protected readonly icons = ICONS;
  protected readonly questionCount = VISIT_QUESTIONS.length;
  protected readonly answered = computed(
    () => Object.keys(this.chosenFlatService.flat()?.checks ?? {}).length,
  );

  constructor() {
    effect(() => {
      const id = this.id();
      if (id) {
        this.chosenFlatService.choose(id);
      }
    });
  }

  protected choose({ id }: Flat): void {
    void this.router.navigate(['/visits', id], { replaceUrl: true });
  }

  protected answerQuestion(flat: Flat, question: string, answer: VisitAnswer): void {
    const again = flat.checks[question] === answer;
    this.flatService.answer(flat.id, question, again ? null : answer);
  }
}
