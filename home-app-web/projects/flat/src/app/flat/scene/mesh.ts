import { Vector, normalized } from './matrix';

export type Colour = Vector;

/** Tells the shader how to paint a surface. */
export const MATERIAL = { plain: 0, wood: 1, tile: 2, glass: 3, ceiling: 4 } as const;
export type Material = (typeof MATERIAL)[keyof typeof MATERIAL];

const ROUND_SIDES = 22;
const BALL_SIDES = 10;
const BALL_RINGS = 7;
const FULL_TURN = 2 * Math.PI;

export interface Surface {
  readonly normal: Vector;
  readonly colour: Colour;
  readonly material: Material;
}

export interface Drum {
  readonly centre: readonly [x: number, z: number];
  readonly radii: readonly [x: number, z: number];
  readonly heights: readonly [from: number, to: number];
  readonly topScale: number;
}

export function colourOf(hex: string): Colour {
  const channel = (start: number) => parseInt(hex.slice(start, start + 2), 16) / 255;
  return [channel(1), channel(3), channel(5)];
}

/** Metres; every point carries its place, the direction of its surface, a colour and a material. */
export class Mesh {
  readonly data: number[] = [];

  box(from: Vector, to: Vector, colour: Colour, material: Material = MATERIAL.plain): void {
    const [x1, y1, z1] = from;
    const [x2, y2, z2] = to;
    const side = (normal: Vector, corners: readonly [Vector, Vector, Vector, Vector]) =>
      this.quad(corners, { normal, colour, material });
    side(
      [0, 1, 0],
      [
        [x1, y2, z1],
        [x1, y2, z2],
        [x2, y2, z2],
        [x2, y2, z1],
      ],
    );
    side(
      [0, -1, 0],
      [
        [x1, y1, z1],
        [x2, y1, z1],
        [x2, y1, z2],
        [x1, y1, z2],
      ],
    );
    side(
      [0, 0, 1],
      [
        [x1, y1, z2],
        [x2, y1, z2],
        [x2, y2, z2],
        [x1, y2, z2],
      ],
    );
    side(
      [0, 0, -1],
      [
        [x2, y1, z1],
        [x1, y1, z1],
        [x1, y2, z1],
        [x2, y2, z1],
      ],
    );
    side(
      [1, 0, 0],
      [
        [x2, y1, z2],
        [x2, y1, z1],
        [x2, y2, z1],
        [x2, y2, z2],
      ],
    );
    side(
      [-1, 0, 0],
      [
        [x1, y1, z1],
        [x1, y1, z2],
        [x1, y2, z2],
        [x1, y2, z1],
      ],
    );
  }

  quad(corners: readonly [Vector, Vector, Vector, Vector], surface: Surface): void {
    const [first, second, third, fourth] = corners;
    this.triangle([first, second, third], surface);
    this.triangle([first, third, fourth], surface);
  }

  drum({ centre, radii, heights, topScale }: Drum, colour: Colour): void {
    const [bottom, top] = heights;
    const material = MATERIAL.plain;
    const point = (angle: number, height: number, scale: number): Vector => [
      centre[0] + Math.cos(angle) * radii[0] * scale,
      height,
      centre[1] + Math.sin(angle) * radii[1] * scale,
    ];
    for (let side = 0; side < ROUND_SIDES; side++) {
      const from = (side / ROUND_SIDES) * FULL_TURN;
      const to = ((side + 1) / ROUND_SIDES) * FULL_TURN;
      const between = (from + to) / 2;
      const normal: Vector = [Math.cos(between), 0, Math.sin(between)];
      const upper = [point(from, top, topScale), point(to, top, topScale)] as const;
      this.quad([point(from, bottom, 1), upper[0], upper[1], point(to, bottom, 1)], {
        normal,
        colour,
        material,
      });
      const lid: Surface = { normal: [0, 1, 0], colour, material };
      this.triangle([upper[0], [centre[0], top, centre[1]], upper[1]], lid);
    }
  }

  ball(centre: Vector, radius: number, colour: Colour): void {
    const direction = (side: number, ring: number): Vector => {
      const around = (side / BALL_SIDES) * FULL_TURN;
      const down = (ring / BALL_RINGS) * Math.PI;
      return [Math.sin(down) * Math.cos(around), Math.cos(down), Math.sin(down) * Math.sin(around)];
    };
    const at = ([x, y, z]: Vector): Vector => [
      centre[0] + x * radius,
      centre[1] + y * radius,
      centre[2] + z * radius,
    ];
    for (let side = 0; side < BALL_SIDES; side++) {
      for (let ring = 0; ring < BALL_RINGS; ring++) {
        const first = direction(side, ring);
        const third = direction(side + 1, ring + 1);
        const corners = [first, direction(side + 1, ring), third, direction(side, ring + 1)];
        const normal = normalized([first[0] + third[0], first[1] + third[1], first[2] + third[2]]);
        this.quad([at(corners[0]), at(corners[1]), at(corners[2]), at(corners[3])], {
          normal,
          colour,
          material: MATERIAL.plain,
        });
      }
    }
  }

  private triangle(
    corners: readonly [Vector, Vector, Vector],
    { normal, colour, material }: Surface,
  ): void {
    for (const corner of corners) {
      this.data.push(...corner, ...normal, ...colour, material);
    }
  }
}
