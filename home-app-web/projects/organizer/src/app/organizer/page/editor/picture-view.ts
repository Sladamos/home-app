import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

const NARROWEST = 20;
const WIDEST = 100;
const STEP = 5;

@Component({
  selector: 'app-picture-view',
  imports: [TranslocoDirective],
  template: `
    <div #frame class="picture-frame" [style.width.%]="shown()" *transloco="let t">
      <button
        type="button"
        class="picture-open"
        data-testid="note-picture"
        [attr.aria-label]="t('organizer.page.enlargePicture')"
        (click)="chosen.emit()"
        (dblclick)="enlarged.emit()"
        (keydown.enter)="enlargeByKey($event)"
      >
        <img alt="" draggable="false" [src]="url()" />
      </button>
      <button
        type="button"
        class="picture-size"
        data-testid="picture-size"
        [attr.aria-label]="t('organizer.page.pictureWidth')"
        [attr.title]="t('organizer.page.pictureWidth')"
        (pointerdown)="grab($event)"
        (pointermove)="resize($event)"
        (pointerup)="release()"
        (pointercancel)="release()"
        (keydown.arrowleft)="step($event, -1)"
        (keydown.arrowright)="step($event, 1)"
      ></button>
    </div>
  `,
  host: { class: 'picture', contenteditable: 'false', '[class.chosen]': 'selected()' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PictureView {
  readonly url = input.required<string>();
  readonly share = input(WIDEST);
  readonly selected = input(false);
  readonly chosen = output();
  readonly enlarged = output();
  readonly resized = output<number>();

  protected readonly shown = linkedSignal(() => this.share());
  private readonly held = signal(false);
  private readonly frame = viewChild<ElementRef<HTMLElement>>('frame');

  protected enlargeByKey(event: Event): void {
    event.preventDefault();
    this.enlarged.emit();
  }

  protected grab(event: PointerEvent): void {
    event.preventDefault();
    (event.target as HTMLElement).setPointerCapture(event.pointerId);
    this.held.set(true);
  }

  protected resize({ clientX }: PointerEvent): void {
    const frame = this.frame()?.nativeElement;
    const whole = frame?.parentElement?.getBoundingClientRect().width;
    if (this.held() && frame && whole) {
      const width = clientX - frame.getBoundingClientRect().left;
      this.shown.set(this.allowed((width / whole) * WIDEST));
    }
  }

  protected release(): void {
    if (this.held()) {
      this.held.set(false);
      this.resized.emit(this.shown());
    }
  }

  protected step(event: Event, direction: number): void {
    event.preventDefault();
    this.shown.update((share) => this.allowed(share + direction * STEP));
    this.resized.emit(this.shown());
  }

  private allowed(share: number): number {
    return Math.round(Math.max(NARROWEST, Math.min(WIDEST, share)));
  }
}
