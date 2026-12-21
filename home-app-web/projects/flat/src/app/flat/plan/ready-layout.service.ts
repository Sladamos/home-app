import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { FURNITURE_KINDS, FurnitureKind } from './furniture-catalogue';
import { PlanItem, PlanLayout, PlanOpening, PlanRoom } from './plan-models';

export const READY_LAYOUTS = ['studio', 'twoRooms', 'threeRooms'] as const;
export type ReadyLayout = (typeof READY_LAYOUTS)[number];

export const ROOM_NAMES = [
  'livingWithKitchen',
  'roomWithKitchen',
  'living',
  'kitchen',
  'bedroom',
  'study',
  'smallRoom',
  'room',
  'bathroom',
  'hall',
] as const;
type RoomName = (typeof ROOM_NAMES)[number];

export interface RoomSize {
  readonly name: string;
  readonly width: number;
  readonly length: number;
}

type RoomSketch = readonly [
  name: RoomName,
  x: number,
  y: number,
  width: number,
  length: number,
  floor?: 'TILE',
];
type OpeningSketch = readonly [kind: 'D' | 'W', direction: 'H' | 'V', ...place: number[]];
type ItemSketch = readonly [
  kind: string,
  x: number,
  y: number,
  rotation?: number,
  width?: number,
  depth?: number,
];

interface LayoutSketch {
  readonly rooms: readonly RoomSketch[];
  readonly openings: readonly OpeningSketch[];
  readonly items: readonly ItemSketch[];
}

const SKETCHES: Record<ReadyLayout, LayoutSketch> = {
  studio: {
    rooms: [
      ['roomWithKitchen', 0, 0, 620, 310],
      ['bathroom', 0, 310, 220, 190, 'TILE'],
      ['hall', 220, 310, 400, 190, 'TILE'],
    ],
    openings: [
      ['D', 'H', 460, 500, 90],
      ['D', 'H', 330, 310, 90],
      ['D', 'V', 220, 325, 80],
      ['W', 'H', 60, 0, 150],
      ['W', 'H', 380, 0, 160],
    ],
    items: [
      ['kitchen', 36, 96, 270, 180],
      ['fridge', 39, 225, 270],
      ['bed140', 511, 90, 90],
      ['wardrobe', 584, 240, 90, 120],
      ['sofa', 170, 261, 180, 160, 85],
      ['desk', 260, 36, 0, 100, 60],
      ['chair', 260, 95],
      ['coffee', 180, 180, 0, 70, 45],
      ['shower', 51, 449],
      ['toilet', 115, 346],
      ['sink', 50, 339, 0, 50],
      ['washer', 150, 464, 180],
      ['dresser', 300, 474, 180, 100, 40],
    ],
  },
  twoRooms: {
    rooms: [
      ['livingWithKitchen', 0, 0, 520, 340],
      ['bedroom', 520, 0, 340, 340],
      ['bathroom', 0, 340, 260, 220, 'TILE'],
      ['hall', 260, 340, 380, 220, 'TILE'],
      ['study', 640, 340, 220, 220],
    ],
    openings: [
      ['D', 'H', 380, 560, 90],
      ['D', 'H', 290, 340, 85],
      ['D', 'H', 540, 340, 85],
      ['D', 'V', 260, 420, 80],
      ['D', 'V', 640, 400, 80],
      ['W', 'H', 80, 0, 160],
      ['W', 'H', 320, 0, 140],
      ['W', 'H', 610, 0, 160],
      ['W', 'V', 860, 400, 110],
    ],
    items: [
      ['rug', 420, 140, 0, 160, 140],
      ['kitchen', 36, 130, 270],
      ['fridge', 39, 285, 270],
      ['table', 180, 230],
      ['sofa', 330, 140, 270],
      ['tv', 494, 140, 90],
      ['coffee', 420, 140, 90],
      ['plant', 490, 305],
      ['bed', 751, 150, 90],
      ['wardrobe', 556, 130, 270],
      ['night', 834, 45, 90],
      ['night', 834, 256, 90],
      ['dresser', 760, 311, 180],
      ['tub', 91, 516, 180],
      ['toilet', 36, 440, 270],
      ['sink', 60, 369],
      ['washer', 130, 376],
      ['dresser', 562, 534, 180, 120, 40],
      ['desk', 770, 381],
      ['chair', 770, 450],
      ['shelf', 694, 539, 180],
      ['cage', 804, 529, 180],
    ],
  },
  threeRooms: {
    rooms: [
      ['living', 0, 0, 460, 400],
      ['kitchen', 460, 0, 260, 280, 'TILE'],
      ['smallRoom', 720, 0, 220, 280],
      ['hall', 460, 280, 480, 120, 'TILE'],
      ['bedroom', 0, 400, 380, 270],
      ['bathroom', 380, 400, 220, 270, 'TILE'],
      ['room', 600, 400, 340, 270],
    ],
    openings: [
      ['D', 'V', 940, 295, 90],
      ['D', 'V', 460, 295, 90],
      ['D', 'H', 500, 280, 85],
      ['D', 'H', 740, 280, 85],
      ['D', 'H', 480, 400, 80],
      ['D', 'H', 640, 400, 85],
      ['D', 'H', 280, 400, 85],
      ['W', 'V', 0, 120, 180],
      ['W', 'H', 140, 0, 180],
      ['W', 'H', 520, 0, 120],
      ['W', 'H', 770, 0, 120],
      ['W', 'H', 110, 670, 160],
      ['W', 'H', 690, 670, 160],
    ],
    items: [
      ['rug', 190, 210],
      ['sofa', 230, 53, 0, 240, 95],
      ['tv', 130, 374, 180],
      ['coffee', 190, 210, 0, 100, 60],
      ['armchair', 408, 130, 90],
      ['shelf', 439, 235, 90, 100],
      ['plant', 420, 40],
      ['kitchen', 590, 36],
      ['fridge', 681, 105, 90],
      ['table', 655, 210, 0, 100, 130],
      ['desk', 904, 100, 90, 120, 60],
      ['chair', 845, 100, 90],
      ['shelf', 741, 90, 270],
      ['cage', 909, 222, 90],
      ['bed', 108, 540, 270],
      ['wardrobe', 344, 575, 90, 160],
      ['tub', 490, 626, 180],
      ['toilet', 416, 540, 270],
      ['sink', 571, 520, 90],
      ['washer', 416, 460, 270],
      ['sofa', 835, 451, 0, 180],
      ['desk', 700, 634, 180, 120, 60],
      ['chair', 700, 580, 180],
      ['wardrobe', 904, 600, 90, 100],
      ['dresser', 800, 376, 180, 100, 35],
    ],
  },
};
const TILED_ROOM = /łaz|kuch|przed|wc|toal|bath|kitch|hall|toilet/i;
const ROW_SHAPE = 1.5;
const ROW_SLACK = 1.08;

@Injectable({ providedIn: 'root' })
export class ReadyLayoutService {
  private readonly translocoService = inject(TranslocoService);

  layoutOf(name: ReadyLayout): PlanLayout {
    const { rooms, openings, items } = SKETCHES[name];
    return {
      rooms: rooms.map((sketch) => this.roomOf(sketch)),
      openings: openings.map((sketch) => this.openingOf(sketch)),
      items: items.map((sketch) => this.itemOf(sketch)),
    };
  }

  nameOf(room: RoomName): string {
    return this.translocoService.translate(`flat.plan.room.${room}`);
  }

  furnitureName(kind: string): string {
    return this.translocoService.translate(`flat.plan.furniture.${kind}`);
  }

  /** Rooms typed as sizes are laid out in rows, ready to be moved. */
  roomsOf(sizes: readonly RoomSize[]): readonly PlanRoom[] {
    const area = sizes.reduce((sum, { width, length }) => sum + width * length, 0);
    const widest = Math.max(...sizes.map(({ width }) => width), Math.sqrt(area * ROW_SHAPE));
    let x = 0;
    let y = 0;
    let longest = 0;
    return sizes.map(({ name, width, length }) => {
      if (x > 0 && x + width > widest * ROW_SLACK) {
        x = 0;
        y += longest;
        longest = 0;
      }
      const floor = TILED_ROOM.test(name) ? 'TILE' : 'WOOD';
      const room = { id: crypto.randomUUID(), name, area: { x, y, width, length }, floor } as const;
      x += width;
      longest = Math.max(longest, length);
      return room;
    });
  }

  private roomOf([name, x, y, width, length, floor = undefined]: RoomSketch): PlanRoom {
    const area = { x, y, width, length };
    return { id: crypto.randomUUID(), name: this.nameOf(name), area, floor: floor ?? 'WOOD' };
  }

  private openingOf([kind, direction, x, y, length]: OpeningSketch): PlanOpening {
    return {
      id: crypto.randomUUID(),
      kind: kind === 'D' ? 'DOOR' : 'WINDOW',
      span: { direction: direction === 'H' ? 'HORIZONTAL' : 'VERTICAL', x, y, length },
    };
  }

  private itemOf([kind, x, y, rotation = 0, width, depth]: ItemSketch): PlanItem {
    const { look, color, size } = this.kindOf(kind);
    return {
      id: crypto.randomUUID(),
      name: this.furnitureName(kind),
      look,
      color,
      place: { x, y, rotation },
      size: { width: width ?? size.width, depth: depth ?? size.depth, height: size.height },
    };
  }

  private kindOf(kind: string): FurnitureKind {
    return FURNITURE_KINDS.find((known) => known.kind === kind) ?? FURNITURE_KINDS[0];
  }
}
