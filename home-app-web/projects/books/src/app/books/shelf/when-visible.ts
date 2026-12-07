import { Directive, ElementRef, OnDestroy, OnInit, inject, output } from '@angular/core';

const PRELOAD_MARGIN = '200px';

@Directive({ selector: '[appWhenVisible]' })
export class WhenVisible implements OnInit, OnDestroy {
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef);
  private observer: IntersectionObserver | null = null;

  readonly appWhenVisible = output();

  ngOnInit(): void {
    if (typeof IntersectionObserver === 'undefined') {
      return;
    }
    this.observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          this.appWhenVisible.emit();
        }
      },
      { rootMargin: PRELOAD_MARGIN },
    );
    this.observer.observe(this.element.nativeElement);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }
}
