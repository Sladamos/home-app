import { Directive, ElementRef, OnDestroy, afterNextRender, inject } from '@angular/core';

const ROW_HEIGHT = 4;
const SPACE_BELOW = 30;

@Directive({ selector: '[appFittedNote]' })
export class FittedNote implements OnDestroy {
  private readonly note = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private observer: ResizeObserver | null = null;

  constructor() {
    afterNextRender(() => {
      this.fit();
      this.observer = new ResizeObserver(() => this.fit());
      this.observer.observe(this.note);
    });
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  private fit(): void {
    const rows = Math.ceil((this.note.offsetHeight + SPACE_BELOW) / ROW_HEIGHT);
    this.note.style.gridRowEnd = `span ${rows}`;
  }
}
