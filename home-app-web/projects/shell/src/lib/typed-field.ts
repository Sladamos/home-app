import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  afterNextRender,
  computed,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';

@Component({
  selector: 'app-typed-field',
  template: `
    <span class="date-field">
      <ng-content />
      <input
        #field
        type="text"
        autocomplete="off"
        inputmode="numeric"
        [attr.aria-invalid]="wrong() || null"
        [attr.aria-label]="label()"
        [attr.aria-labelledby]="labelledBy()"
        [attr.data-testid]="testId()"
        [placeholder]="placeholder()"
        [value]="text()"
        (input)="type(field.value)"
        (keydown)="useKey($event)"
      />
    </span>
  `,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }
    .date-field {
      cursor: text;
      border-color: var(--accent-strong);
      box-shadow: 0 0 0 3px color-mix(in srgb, var(--accent-strong) 25%, transparent);
    }
    .date-field:has([aria-invalid]) {
      border-color: var(--danger);
      box-shadow: 0 0 0 3px color-mix(in srgb, var(--danger) 25%, transparent);
    }
    :host .date-field input[type='text'] {
      flex: 1;
      min-width: 0;
      width: 100%;
      height: auto;
      padding: 0;
      border: 0;
      outline: 0;
      box-shadow: none;
      background: none;
      font: inherit;
      font-variant-numeric: tabular-nums;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TypedField {
  readonly value = input.required<string>();
  readonly start = input.required<string>();
  readonly read = input.required<(text: string) => string | null>();
  readonly wholeLength = input.required<number>();
  readonly placeholder = input.required<string>();
  readonly label = input<string | null>(null);
  readonly labelledBy = input<string | null>(null);
  readonly testId = input<string | null>(null);

  readonly entered = output<string>();
  readonly confirmed = output<void>();
  readonly cancelled = output<void>();
  readonly left = output<void>();

  private readonly field = viewChild.required<ElementRef<HTMLInputElement>>('field');
  private readonly typed = linkedSignal<string, string | null>({
    source: this.value,
    computation: () => null,
  });
  private readonly refused = signal(false);

  protected readonly text = computed(() => this.typed() ?? this.start());
  protected readonly wrong = computed(() => {
    const whole = this.text().replace(/\D/g, '').length >= this.wholeLength();
    return (this.refused() || whole) && this.missing();
  });
  private readonly missing = computed(() => {
    const typed = this.typed();
    return typed !== null && this.read()(typed) === null;
  });

  constructor() {
    afterNextRender(() => {
      const field = this.field().nativeElement;
      field.focus({ preventScroll: true });
      field.select();
    });
  }

  take(): void {
    const typed = this.typed();
    const value = typed === null ? null : this.read()(typed);
    if (value !== null) {
      this.entered.emit(value);
    }
  }

  forget(): void {
    this.typed.set(null);
  }

  protected type(text: string): void {
    this.refused.set(false);
    this.typed.set(text);
  }

  protected useKey(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      this.cancelled.emit();
    } else if (event.key === 'Enter') {
      event.preventDefault();
      event.stopPropagation();
      this.confirm();
    } else if (event.key === 'Tab') {
      this.left.emit();
    }
  }

  private confirm(): void {
    if (this.missing()) {
      this.refused.set(true);
    } else {
      this.confirmed.emit();
    }
  }
}
