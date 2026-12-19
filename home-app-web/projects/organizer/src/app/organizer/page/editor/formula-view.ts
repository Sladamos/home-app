import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  afterRenderEffect,
  computed,
  effect,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import katex from 'katex';

const NOTHING_YET = '\\square';

export interface FinishedFormula {
  readonly latex: string;
  readonly byKey: boolean;
}

@Component({
  selector: 'app-formula-view',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <button
        #shown
        type="button"
        class="formula-shown"
        data-testid="formula"
        [attr.aria-label]="t('organizer.page.formula.edit', { formula: draft() })"
        (click)="edit()"
      ></button>
      @if (editing()) {
        <span class="formula-edit">
          <textarea
            #field
            spellcheck="false"
            placeholder="\\frac{a}{b}"
            data-testid="formula-text"
            [rows]="display() ? 2 : 1"
            [attr.aria-label]="t('organizer.page.formula.text')"
            [value]="latex()"
            (input)="draft.set(field.value)"
            (keydown)="finishByKey($event)"
            (blur)="finish(false)"
          ></textarea>
        </span>
      }
    </ng-container>
  `,
  host: {
    contenteditable: 'false',
    '[class.formula]': 'display()',
    '[class.formula-in]': '!display()',
    '[class.editing]': 'editing()',
    '[class.bad]': 'bad()',
    '[class.blank]': '!draft().trim()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FormulaView {
  readonly latex = input('');
  readonly display = input(true);
  readonly finished = output<FinishedFormula>();

  protected readonly draft = linkedSignal(() => this.latex());
  readonly editing = signal(false);
  private readonly shown = viewChild<ElementRef<HTMLElement>>('shown');
  private readonly field = viewChild<ElementRef<HTMLTextAreaElement>>('field');
  protected readonly bad = computed(() => {
    try {
      katex.renderToString(this.draft(), { displayMode: this.display() });
      return false;
    } catch {
      return true;
    }
  });

  constructor() {
    afterRenderEffect(() => {
      const shown = this.shown();
      if (shown) {
        katex.render(this.draft().trim() || NOTHING_YET, shown.nativeElement, {
          displayMode: this.display(),
          throwOnError: false,
          errorColor: 'var(--danger)',
        });
      }
    });
    effect(() => {
      const field = this.field()?.nativeElement;
      field?.focus();
      field?.select();
    });
  }

  edit(): void {
    this.editing.set(true);
  }

  protected finishByKey(event: KeyboardEvent): void {
    event.stopPropagation();
    if ((event.key === 'Enter' && !event.shiftKey) || event.key === 'Escape') {
      event.preventDefault();
      this.finish(true);
    }
  }

  protected finish(byKey: boolean): void {
    if (this.editing()) {
      this.editing.set(false);
      this.finished.emit({ latex: this.draft().trim(), byKey });
    }
  }
}
