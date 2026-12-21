import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  afterRenderEffect,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatPlanPicture } from '../plan/flat-plan-picture';
import { PlanLayout } from '../plan/plan-models';
import { SceneCamera } from './scene-camera';
import { FULL_WALL, SceneMesh, SceneMeshService } from './scene-mesh.service';
import { SceneRenderer } from './scene-renderer';
import { WalkService } from './walk.service';

const LOW_WALL = 1.15;
const SHARPEST = 2;
const WALK_SPEED = 2.2;
const LONGEST_FRAME = 0.05;
const FIRST_FRAME = 0.016;
const DRAG_TURN = 0.007;
const MOUSE_TURN = 0.0026;
const WHEEL_STEP = 0.25;
const ARROW_TURN = 0.12;
const STEPS: Readonly<Record<string, readonly [forwards: number, sideways: number]>> = {
  KeyW: [1, 0],
  ArrowUp: [1, 0],
  KeyS: [-1, 0],
  ArrowDown: [-1, 0],
  KeyA: [0, -1],
  KeyD: [0, 1],
};
const TURNS: Readonly<Record<string, number>> = { ArrowLeft: -1, ArrowRight: 1 };

@Component({
  selector: 'app-scene-view',
  imports: [FlatPlanPicture, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (available()) {
        <canvas
          #canvas
          tabindex="0"
          role="img"
          data-testid="scene"
          [attr.aria-label]="t(walking() ? 'flat.plan.walkView' : 'flat.plan.sceneView')"
          [attr.data-place]="place()"
          (pointerdown)="grab($event)"
          (pointermove)="drag($event)"
          (pointerup)="held.set(false)"
          (pointercancel)="held.set(false)"
          (wheel)="roll($event)"
          (keydown)="press($event)"
          (keyup)="pressed.delete($event.code)"
          (blur)="pressed.clear()"
        ></canvas>
        @if (walking()) {
          <div class="keys">
            <kbd>W</kbd><kbd>A</kbd><kbd>S</kbd><kbd>D</kbd> {{ t('flat.plan.walkKeys') }}
          </div>
        }
      } @else {
        <app-flat-plan-picture [layout]="layout()" />
      }
    </ng-container>
  `,
  host: { class: 'gl' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SceneView {
  private readonly sceneMeshService = inject(SceneMeshService);
  private readonly walkService = inject(WalkService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  readonly layout = input.required<PlanLayout>();
  readonly walking = input(false);
  readonly fullWalls = input(false);

  private readonly canvas = viewChild<ElementRef<HTMLCanvasElement>>('canvas');
  private readonly camera = new SceneCamera();
  protected readonly available = signal(true);
  protected readonly held = signal(false);
  protected readonly place = signal('');
  protected readonly pressed = new Set<string>();
  private renderer: SceneRenderer | null = null;
  private mesh: SceneMesh | null = null;
  private frame = 0;
  private lastFrame = 0;

  constructor() {
    const resized = new ResizeObserver(() => this.draw());
    afterNextRender(() => {
      this.start();
      resized.observe(this.host);
    });
    afterRenderEffect(() => this.show(this.layout()));
    inject(DestroyRef).onDestroy(() => {
      resized.disconnect();
      cancelAnimationFrame(this.frame);
      this.renderer?.release();
    });
  }

  protected grab(event: PointerEvent): void {
    const canvas = event.currentTarget as HTMLCanvasElement;
    canvas.setPointerCapture(event.pointerId);
    this.held.set(true);
    if (this.walking() && event.pointerType === 'mouse') {
      void Promise.resolve(canvas.requestPointerLock()).catch(() => undefined);
    }
  }

  protected drag(event: PointerEvent): void {
    const canvas = event.currentTarget as HTMLCanvasElement;
    const locked = canvas.ownerDocument.pointerLockElement === canvas;
    if (locked || this.held()) {
      const speed = locked ? MOUSE_TURN : DRAG_TURN;
      this.camera.turn(event.movementX * speed, event.movementY * speed);
      this.draw();
    }
  }

  protected roll(event: WheelEvent): void {
    event.preventDefault();
    if (this.walking()) {
      this.walk(-Math.sign(event.deltaY) * WHEEL_STEP, 0);
    } else {
      this.camera.zoomBy(event.deltaY < 0 ? 1.1 : 0.9);
    }
    this.draw();
  }

  protected press(event: KeyboardEvent): void {
    const used = event.code in STEPS || event.code in TURNS;
    if (!used || event.ctrlKey || event.metaKey) {
      return;
    }
    event.preventDefault();
    if (this.walking()) {
      this.pressed.add(event.code);
      this.stroll();
    } else {
      const [down = 0] = STEPS[event.code] ?? [];
      this.camera.turn(ARROW_TURN * (TURNS[event.code] ?? 0), ARROW_TURN * down);
      this.draw();
    }
  }

  private start(): void {
    const gl = this.canvas()?.nativeElement.getContext('webgl2', { antialias: true });
    if (gl) {
      this.renderer = new SceneRenderer(gl);
      this.show(this.layout());
    } else {
      this.available.set(false);
    }
  }

  private show(layout: PlanLayout): void {
    const walking = this.walking();
    const wallHeight = walking || this.fullWalls() ? FULL_WALL : LOW_WALL;
    if (!this.renderer) {
      return;
    }
    this.mesh = this.sceneMeshService.meshOf(layout, { wallHeight, ceiling: walking });
    this.renderer.load(this.mesh);
    if (walking && !this.camera.inside) {
      this.camera.enter(this.walkService.start(layout));
      this.canvas()?.nativeElement.focus({ preventScroll: true });
    } else if (!walking) {
      this.camera.leave();
    }
    this.showPlace();
    this.draw();
  }

  private draw(): void {
    const canvas = this.canvas()?.nativeElement;
    if (!canvas || !this.renderer || !this.mesh) {
      return;
    }
    const sharpness = Math.min(canvas.ownerDocument.defaultView?.devicePixelRatio ?? 1, SHARPEST);
    const width = Math.max(2, Math.round(this.host.clientWidth * sharpness));
    const height = Math.max(2, Math.round(this.host.clientHeight * sharpness));
    if (canvas.width !== width || canvas.height !== height) {
      canvas.width = width;
      canvas.height = height;
    }
    const camera = this.camera.viewOf(this.mesh, width / height);
    this.renderer.draw({ camera, width, height, inside: this.camera.inside });
  }

  private stroll(): void {
    if (this.frame === 0) {
      this.lastFrame = 0;
      this.frame = requestAnimationFrame((time) => this.nextFrame(time));
    }
  }

  private nextFrame(time: number): void {
    this.frame = 0;
    if (this.pressed.size === 0) {
      return;
    }
    const seconds = this.lastFrame ? (time - this.lastFrame) / 1000 : FIRST_FRAME;
    const distance = Math.min(LONGEST_FRAME, seconds) * WALK_SPEED;
    this.lastFrame = time;
    for (const key of this.pressed) {
      if (key in TURNS) {
        this.camera.turn(TURNS[key] * distance, 0);
      } else {
        const [forwards, sideways] = STEPS[key];
        this.walk(forwards * distance, sideways * distance);
      }
    }
    this.draw();
    this.frame = requestAnimationFrame((next) => this.nextFrame(next));
  }

  private walk(forwards: number, sideways: number): void {
    const step = this.camera.step(forwards, sideways);
    this.camera.moveTo(this.walkService.moved(this.layout(), this.camera.place, step));
    this.showPlace();
  }

  private showPlace(): void {
    const { x, y } = this.camera.place;
    this.place.set(this.camera.inside ? `${Math.round(x)},${Math.round(y)}` : '');
  }
}
