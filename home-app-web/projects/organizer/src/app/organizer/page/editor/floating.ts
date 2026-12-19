import { Directive, ElementRef, afterRenderEffect, inject, input } from '@angular/core';

const GAP = 8;

export interface FloatingPlace {
  readonly left: number;
  readonly top: number;
  readonly bottom: number;
}

@Directive({
  selector: '[appFloating]',
  host: { class: 'float' },
})
export class Floating {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly place = input.required<FloatingPlace>({ alias: 'appFloating' });
  readonly above = input(false);
  readonly centred = input(false);

  constructor() {
    afterRenderEffect(() => this.stand());
  }

  private stand(): void {
    const { left, top, bottom } = this.place();
    const { nativeElement } = this.host;
    const { offsetWidth, offsetHeight, ownerDocument, style } = nativeElement;
    const { clientWidth, clientHeight } = ownerDocument.documentElement;
    const start = this.centred() ? left - offsetWidth / 2 : left;
    const over = top - offsetHeight - GAP;
    const under = bottom + GAP;
    const fitsUnder = under + offsetHeight <= clientHeight;
    const stands = this.above() ? (over >= GAP ? over : under) : fitsUnder ? under : over;
    style.left = `${Math.max(GAP, Math.min(start, clientWidth - offsetWidth - GAP))}px`;
    style.top = `${Math.max(GAP, stands)}px`;
  }
}
