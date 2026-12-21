import { PlanItem } from '../plan/plan-models';
import { Colour, Mesh, colourOf } from './mesh';
import { Vector } from './matrix';

type Block = readonly [x1: number, y1: number, z1: number, x2: number, y2: number, z2: number];
type Legs = readonly [x1: number, z1: number, x2: number, z2: number, height: number];
type Extent = readonly [number, number];

export interface RoundShape {
  readonly at?: Extent;
  readonly radii: Extent;
  readonly heights: Extent;
  readonly topScale?: number;
}

const CENTIMETRES_IN_METRE = 100;
const QUARTER = 90;
const LIGHTER = 0.16;
const LEG = 0.05;
const DARK_WOOD = '#6f4e37';
const TURNS: readonly ((x: number, z: number) => Extent)[] = [
  (x, z) => [x, z],
  (x, z) => [-z, x],
  (x, z) => [-x, -z],
  (x, z) => [z, -x],
];

/** Draws in metres around the middle of a piece of furniture, already turned and coloured. */
export class FurnitureBrush {
  readonly half: { readonly width: number; readonly depth: number };
  readonly height: number;
  private readonly middle: Extent;
  private readonly quarter: number;

  constructor(
    private readonly mesh: Mesh,
    private readonly item: PlanItem,
    private readonly ownColours: readonly string[],
  ) {
    const { size, place } = item;
    this.half = {
      width: size.width / CENTIMETRES_IN_METRE / 2,
      depth: size.depth / CENTIMETRES_IN_METRE / 2,
    };
    this.height = size.height / CENTIMETRES_IN_METRE;
    this.middle = [place.x / CENTIMETRES_IN_METRE, place.y / CENTIMETRES_IN_METRE];
    this.quarter = place.rotation / QUARTER;
  }

  box([x1, y1, z1, x2, y2, z2]: Block, colour: string): void {
    const first = this.placed([x1, z1]);
    const second = this.placed([x2, z2]);
    const from: Vector = [Math.min(first[0], second[0]), y1, Math.min(first[1], second[1])];
    const to: Vector = [Math.max(first[0], second[0]), y2, Math.max(first[1], second[1])];
    this.mesh.box(from, to, this.tinted(colour));
  }

  round({ at = [0, 0], radii, heights, topScale = 1 }: RoundShape, colour: string): void {
    const [across, along] = radii;
    const turned: Extent = this.quarter % 2 === 0 ? [across, along] : [along, across];
    const centre = this.placed(at);
    this.mesh.drum({ centre, radii: turned, heights, topScale }, this.tinted(colour));
  }

  ball([x, y, z, radius]: readonly [number, number, number, number], colour: string): void {
    const [middleX, middleZ] = this.placed([x, z]);
    this.mesh.ball([middleX, y, middleZ], radius, this.tinted(colour));
  }

  legs([x1, z1, x2, z2, height]: Legs, colour = DARK_WOOD, thickness = LEG): void {
    for (const x of [x1, x2 - thickness]) {
      for (const z of [z1, z2 - thickness]) {
        this.box([x, 0, z, x + thickness, height, z + thickness], colour);
      }
    }
  }

  private placed([x, z]: Extent): Extent {
    const [turnedX, turnedZ] = TURNS[this.quarter](x, z);
    return [this.middle[0] + turnedX, this.middle[1] + turnedZ];
  }

  private tinted(colour: string): Colour {
    const position = this.item.color ? this.ownColours.indexOf(colour) : -1;
    if (position < 0) {
      return colourOf(colour);
    }
    const [red, green, blue] = colourOf(this.item.color);
    const lighter = (value: number) => value + (1 - value) * LIGHTER;
    return position === 1 ? [lighter(red), lighter(green), lighter(blue)] : [red, green, blue];
  }
}
