import { Vector, lookAt, multiplied, perspective } from './matrix';
import { SceneMesh } from './scene-mesh.service';
import { WalkStart } from './walk.service';
import { Point } from '../plan/plan-models';

const METRE = 100;
const EYES = 1.62;
const WALK_LENS = { angle: 1.15, near: 0.05, far: 60 };
const ORBIT_LENS = { angle: 0.5, near: 1, far: 200 };
const FIRST_TILT = -0.12;
const UP: Vector = [0, 1, 0];

function between(value: number, lowest: number, highest: number): number {
  return Math.min(highest, Math.max(lowest, value));
}

/** Looks at the flat from outside or, once somebody entered, through the eyes of a person inside. */
export class SceneCamera {
  private yaw = -0.6;
  private pitch = 0.85;
  private zoom = 1.1;
  private look = 0;
  private tilt = FIRST_TILT;
  private person: Point | null = null;

  enter({ point, look }: WalkStart): void {
    this.person = point;
    this.look = look;
    this.tilt = FIRST_TILT;
  }

  leave(): void {
    this.person = null;
  }

  get inside(): boolean {
    return this.person !== null;
  }

  get place(): Point {
    return this.person ?? { x: 0, y: 0 };
  }

  moveTo(place: Point): void {
    this.person = place;
  }

  turn(across: number, down: number): void {
    if (this.inside) {
      this.look += across;
      this.tilt = between(this.tilt - down, -1.2, 1.2);
    } else {
      this.yaw -= across;
      this.pitch = between(this.pitch + down, 0.15, 1.5);
    }
  }

  zoomBy(factor: number): void {
    this.zoom = between(this.zoom * factor, 0.5, 4);
  }

  /** How far a step forwards and sideways, in metres, moves the person on the plan. */
  step(forwards: number, sideways: number): Point {
    return {
      x: (Math.sin(this.look) * forwards + Math.cos(this.look) * sideways) * METRE,
      y: (Math.sin(this.look) * sideways - Math.cos(this.look) * forwards) * METRE,
    };
  }

  viewOf({ middle, size }: SceneMesh, aspect: number): Float32Array {
    if (this.person) {
      const eye: Vector = [this.person.x / METRE, EYES, this.person.y / METRE];
      const target: Vector = [
        eye[0] + Math.sin(this.look) * Math.cos(this.tilt),
        eye[1] + Math.sin(this.tilt),
        eye[2] - Math.cos(this.look) * Math.cos(this.tilt),
      ];
      return multiplied(perspective({ ...WALK_LENS, aspect }), lookAt({ eye, target, up: UP }));
    }
    const fit = Math.min(1, aspect / 1.25);
    const distance = (size * 0.56) / Math.tan(ORBIT_LENS.angle / 2) / fit / this.zoom;
    const eye: Vector = [
      middle[0] + distance * Math.cos(this.pitch) * Math.sin(this.yaw),
      middle[1] + distance * Math.sin(this.pitch),
      middle[2] + distance * Math.cos(this.pitch) * Math.cos(this.yaw),
    ];
    const view = lookAt({ eye, target: middle, up: UP });
    return multiplied(perspective({ ...ORBIT_LENS, aspect }), view);
  }
}
