import { Injectable, inject } from '@angular/core';
import { PlanGeometryService } from './plan-geometry.service';
import {
  Box,
  FurnitureModel,
  FurnitureSize,
  LOOK_OF_RUG,
  PlanItem,
  PlanLayout,
  WALL_HALF,
  WallPart,
} from './plan-models';

export type Paint =
  | 'body'
  | 'in'
  | 'dark'
  | 'leaf'
  | 'rug'
  | 'rugin'
  | 'lampshade'
  | 'thin'
  | 'wall'
  | 'glass'
  | 'glassline'
  | 'door';

export interface Shape {
  readonly d: string;
  readonly paint: Paint;
}

type Corner = readonly [x: number, y: number];
type Extent = readonly [width: number, length: number];
type Radii = readonly [horizontal: number, vertical: number];

function rect([x, y]: Corner, [width, length]: Extent, paint: Paint, radius = 3): Shape {
  const wide = Math.max(width, 0);
  const long = Math.max(length, 0);
  const r = Math.min(radius, wide / 2, long / 2);
  const d =
    `M${x + r} ${y}h${wide - 2 * r}a${r} ${r} 0 0 1 ${r} ${r}v${long - 2 * r}` +
    `a${r} ${r} 0 0 1 ${-r} ${r}h${2 * r - wide}a${r} ${r} 0 0 1 ${-r} ${-r}` +
    `v${2 * r - long}a${r} ${r} 0 0 1 ${r} ${-r}Z`;
  return { d, paint };
}

function ellipse([x, y]: Corner, [across, down]: Radii, paint: Paint): Shape {
  const d =
    `M${x - across} ${y}a${across} ${down} 0 1 0 ${2 * across} 0` +
    `a${across} ${down} 0 1 0 ${-2 * across} 0Z`;
  return { d, paint };
}

function circle(centre: Corner, radius: number, paint: Paint): Shape {
  return ellipse(centre, [radius, radius], paint);
}

function thin(d: string): Shape {
  return { d, paint: 'thin' };
}

type Symbol = (size: FurnitureSize) => readonly Shape[];

const body: Symbol = ({ width: w, depth: d }) => [rect([-w / 2, -d / 2], [w, d], 'body', 4)];
const crossed: Symbol = ({ width: w, depth: d }) => [
  thin(`M${-w / 2} ${-d / 2}L${w / 2} ${d / 2}M${w / 2} ${-d / 2}L${-w / 2} ${d / 2}`),
];
const drawers: Symbol = (size) => [
  ...body(size),
  thin(`M${-size.width / 2 + 6} ${size.depth / 2 - 8}H${size.width / 2 - 6}`),
];
const bed: Symbol = (size) => {
  const { width: w, depth: d } = size;
  const [left, back] = [-w / 2, -d / 2];
  const pillow: Extent = [w / 2 - 12, 36];
  return [
    ...body(size),
    rect([left + 8, back + 12], pillow, 'in', 8),
    rect([4, back + 12], pillow, 'in', 8),
    rect([left, back + 62], [w, d - 62], 'in', 4),
  ];
};
const singleBed: Symbol = (size) => {
  const { width: w, depth: d } = size;
  const [left, back] = [-w / 2, -d / 2];
  return [
    ...body(size),
    rect([left + 10, back + 12], [w - 20, 36], 'in', 8),
    rect([left, back + 62], [w, d - 62], 'in', 4),
  ];
};
const corner: Symbol = ({ width: w, depth: d }) => {
  const [left, back] = [-w / 2, -d / 2];
  const seat = back + Math.min(90, d / 2);
  const arm = -left - Math.min(90, w / 2);
  return [{ d: `M${left} ${back}H${-left}V${-back}H${arm}V${seat}H${left}Z`, paint: 'body' }];
};
const cornerSofa: Symbol = (size) => {
  const [left, back] = [-size.width / 2, -size.depth / 2];
  const backrest = `M${left} ${back}H${-left}V${-back}H${-left - 22}V${back + 22}H${left}Z`;
  return [...corner(size), { d: backrest, paint: 'in' }];
};
const sofa: Symbol = (size) => {
  const { width: w, depth: d } = size;
  const [left, back] = [-w / 2, -d / 2];
  return [
    ...body(size),
    rect([left, back], [w, 22], 'in', 6),
    rect([left, back], [18, d], 'in', 6),
    rect([-left - 18, back], [18, d], 'in', 6),
    thin(`M0 ${back + 22}V${-back}`),
  ];
};
const table: Symbol = ({ width: w, depth: d }) => {
  const [left, back] = [-w / 2, -d / 2];
  const seats = w >= 130 ? [-w / 4, w / 4] : [0];
  return [
    ...seats.flatMap((x) => [
      rect([x - 20, back], [40, 40], 'in', 8),
      rect([x - 20, -back - 40], [40, 40], 'in', 8),
    ]),
    rect([left, back + 34], [w, d - 68], 'body', 6),
  ];
};
const washer: Symbol = (size) => [
  ...body(size),
  circle([0, 4], 20, 'in'),
  circle([0, 4], 13, 'in'),
];

const SYMBOLS: Readonly<Record<string, Symbol>> = {
  bed,
  bed1: singleBed,
  lsofa: cornerSofa,
  ell: corner,
  sofa,
  table,
  washer,
  dresser: drawers,
  night: drawers,
  cyl: ({ width: w, depth: d }) => [
    ellipse([0, 0], [w / 2, d / 2], 'body'),
    ellipse([0, 0], [w * 0.36, d * 0.36], 'in'),
  ],
  roundtop: ({ width: w, depth: d }) => [ellipse([0, 0], [w / 2, d / 2], 'body')],
  lamp: ({ width: w }) => [circle([0, 0], w / 2, 'lampshade'), circle([0, 0], w * 0.14, 'in')],
  dryer: (size) => {
    const [left, back] = [-size.width / 2, -size.depth / 2];
    const lines = [1, 2, 3, 4, 5].map(
      (line) => `M${left + 6} ${back + (size.depth * line) / 6}H${-left - 6}`,
    );
    return [...body(size), thin(lines.join(''))];
  },
  bike: ({ width: w, depth: d }) => {
    const [left, back] = [-w / 2, -d / 2];
    const wheel: Extent = [w * 0.37, 6];
    return [
      rect([left, -3], wheel, 'body'),
      rect([-left - w * 0.37, -3], wheel, 'body'),
      thin(`M${left + w * 0.2} 0H${-left - w * 0.2}M${w * 0.2} ${back + 4}V${-back - 4}`),
      rect([-w * 0.2, -7], [24, 14], 'body', 6),
    ];
  },
  armchair: ({ width: w, depth: d }) => [
    rect([-w / 2, -d / 2], [w, d], 'body', 14),
    rect([-w / 2 + 14, -d / 2 + 20], [w - 28, d - 24], 'in', 8),
  ],
  chair: ({ width: w, depth: d }) => [
    rect([-w / 2 + 3, -d / 2 + 4], [w - 6, d - 10], 'body', 10),
    rect([-w / 2 + 3, d / 2 - 11], [w - 6, 9], 'in', 4),
  ],
  desk: (size) => [
    ...body(size),
    rect([-26, -size.depth / 2 + 8], [52, 8], 'in', 2),
    rect([-22, -size.depth / 2 + 30], [44, 16], 'in'),
  ],
  wardrobe: (size) => [...body(size), ...crossed(size)],
  shower: (size) => [...body(size), ...crossed(size), circle([0, 0], 5, 'in')],
  tv: (size) => [
    ...body(size),
    rect([-size.width / 2 + 12, -size.depth / 2 + 14], [size.width - 24, 7], 'dark', 2),
  ],
  rug: ({ width: w, depth: d }) => [
    rect([-w / 2, -d / 2], [w, d], 'rug', 4),
    rect([-w / 2 + 9, -d / 2 + 9], [w - 18, d - 18], 'rugin'),
  ],
  plant: ({ width: w }) => {
    const leaves = [0, 60, 120, 180, 240, 300].map((angle) => {
      const turn = (angle * Math.PI) / 180;
      const tip = `${Math.sin(turn) * w * 0.52} ${-Math.cos(turn) * w * 0.52}`;
      const radii = `${w * 0.24} ${w * 0.14}`;
      const leaf = `M0 0A${radii} ${angle - 90} 0 1 ${tip}A${radii} ${angle - 90} 0 1 0 0Z`;
      return { d: leaf, paint: 'leaf' as const };
    });
    return [...leaves, circle([0, 0], w * 0.13, 'body')];
  },
  cage: (size) => {
    const { width: w, depth: d } = size;
    return [
      ...body(size),
      circle([-w / 4, 0], d * 0.3, 'in'),
      rect([w / 8, -d / 2 + 9], [w / 4, d - 18], 'in', 8),
    ];
  },
  kitchen: (size) => {
    const { width: w, depth: d } = size;
    const burners: readonly Corner[] = [
      [-13, -12],
      [13, -12],
      [-13, 12],
      [13, 12],
    ];
    return [
      ...body(size),
      rect([-w / 2 + 16, -d / 2 + 12], [52, d - 24], 'in', 6),
      ...burners.map(([x, y]) => circle([w / 2 - 44 + x, y], 8.5, 'in')),
    ];
  },
  fridge: (size) => [
    ...body(size),
    thin(`M${-size.width / 2} ${size.depth / 2 - 9}H${size.width / 2}`),
    thin('M-8 -14L8 2M8 -14L-8 2M0 -18V6'),
  ],
  tub: (size) => {
    const { width: w, depth: d } = size;
    return [
      ...body(size),
      rect([-w / 2 + 8, -d / 2 + 8], [w - 16, d - 16], 'in', 26),
      circle([-w / 2 + 26, 0], 4, 'thin'),
    ];
  },
  toilet: ({ width: w, depth: d }) => [
    rect([-w / 2, -d / 2], [w, 17], 'body'),
    ellipse([0, 8], [Math.max(1, w / 2 - 2), Math.max(1, d / 2 - 9)], 'body'),
    ellipse([0, 8], [Math.max(1, w / 2 - 9), Math.max(1, d / 2 - 16)], 'in'),
  ],
  sink: (size) => [
    ...body(size),
    ellipse([0, 3], [Math.max(1, size.width / 2 - 9), Math.max(1, size.depth / 2 - 10)], 'in'),
  ],
  shelf: (size) => {
    const { width: w, depth: d } = size;
    const boards = [1, 2, 3].map((board) => `M${-w / 2 + (w * board) / 4} ${-d / 2}V${d / 2}`);
    return [...body(size), thin(boards.join(''))];
  },
};

/** Furniture is drawn around the point 0,0 with its back at the top. */
@Injectable({ providedIn: 'root' })
export class PlanDrawingService {
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly drawn = new Map<string, readonly Shape[]>();

  symbolOf({ look, size }: Pick<FurnitureModel, 'look' | 'size'>): readonly Shape[] {
    const key = `${look} ${size.width} ${size.depth}`;
    const known = this.drawn.get(key);
    if (known) {
      return known;
    }
    const symbol = SYMBOLS[look] ?? body;
    const shapes = symbol(size);
    this.drawn.set(key, shapes);
    return shapes;
  }

  placeOf({ place }: Pick<PlanItem, 'place'>): string {
    return `translate(${place.x} ${place.y}) rotate(${place.rotation})`;
  }

  rugsFirst({ items }: PlanLayout): readonly PlanItem[] {
    const isRug = ({ look }: PlanItem) => look === LOOK_OF_RUG;
    return [...items.filter(isRug), ...items.filter((item) => !isRug(item))];
  }

  wallsOf(layout: PlanLayout): readonly Shape[] {
    return this.planGeometryService.walls(layout).flatMap((wall) => this.wall(wall));
  }

  frameOf(layout: PlanLayout, margin: number): Box {
    const { left, top, right, bottom } = this.planGeometryService.bounds(layout);
    return {
      left: left - margin,
      top: top - margin,
      right: right + margin,
      bottom: bottom + margin,
    };
  }

  viewBoxOf({ left, top, right, bottom }: Box): string {
    return `${left} ${top} ${right - left} ${bottom - top}`;
  }

  private wall(wall: WallPart): readonly Shape[] {
    if (wall.kind === 'DOOR') {
      return [{ d: this.door(wall), paint: 'door' }];
    }
    const { left, top, right, bottom } = this.planGeometryService.wallBox(wall);
    const whole: Extent = [right - left, bottom - top];
    if (wall.kind === 'WALL') {
      return [rect([left, top], whole, 'wall', 0)];
    }
    const pane =
      wall.direction === 'HORIZONTAL'
        ? rect([left, top + WALL_HALF - 1], [whole[0], 2], 'glassline', 0)
        : rect([left + WALL_HALF - 1, top], [2, whole[1]], 'glassline', 0);
    return [rect([left, top], whole, 'glass', 0), pane];
  }

  private door({ direction, at, from, to }: WallPart): string {
    const width = to - from;
    return direction === 'HORIZONTAL'
      ? `M${from} ${at}V${at - width}A${width} ${width} 0 0 1 ${to} ${at}`
      : `M${at} ${from}H${at - width}A${width} ${width} 0 0 0 ${at} ${to}`;
  }
}
