import { FurnitureBrush } from './furniture-brush';

const WOOD = '#b98a5c';
const LIGHT_WOOD = '#c99a6b';
const DARK_WOOD = '#6f4e37';
const WHITE = '#eceaf0';
const GREY = '#8b8f9c';
const METAL = '#c3c8d2';
const BLACK = '#17151d';
const SHADE = '#ffe6b0';
const FABRIC = '#5b7fc4';
const LIGHT_FABRIC = '#6f92d6';
const LINEN = '#dfe4f2';
const BLANKET = '#7d8fd6';
const CUSHION = '#f2b56b';
const COUNTER = '#4b4a55';
const PLAIN = '#9b8bc4';
const DEEPEST_ARM = 0.9;
const FULL_TURN = 2 * Math.PI;

export interface FurnitureLook {
  readonly ownColours: readonly string[];
  readonly paint: (brush: FurnitureBrush) => void;
}

interface Sides {
  readonly w: number;
  readonly d: number;
  readonly h: number;
}

function look(
  ownColours: readonly string[],
  paint: (brush: FurnitureBrush, sides: Sides) => void,
): FurnitureLook {
  return {
    ownColours,
    paint: (brush) => paint(brush, { w: brush.half.width, d: brush.half.depth, h: brush.height }),
  };
}

function bedFrame(brush: FurnitureBrush, { w, d }: Sides): void {
  brush.box([-w, 0, -d, w, 0.3, d], WOOD);
  brush.box([-w, 0.3, -d, w, 0.98, -d + 0.06], WOOD);
  brush.box([-w + 0.03, 0.3, -d + 0.06, w - 0.03, 0.5, d - 0.03], LINEN);
  brush.box([-w + 0.01, 0.47, -d + 0.65, w - 0.01, 0.56, d - 0.01], BLANKET);
}

function tableChair(brush: FurnitureBrush, x: number, z: number): void {
  brush.legs([x - 0.2, z - 0.2, x + 0.2, z + 0.2, 0.44], DARK_WOOD, 0.04);
  brush.box([x - 0.21, 0.44, z - 0.21, x + 0.21, 0.49, z + 0.21], WOOD);
  const back = z > 0 ? z + 0.17 : z - 0.21;
  brush.box([x - 0.21, 0.49, back, x + 0.21, 0.9, back + 0.04], WOOD);
}

function chestOfDrawers(brush: FurnitureBrush, { w, d, h }: Sides): void {
  brush.box([-w, 0.05, -d, w, h, d - 0.02], WOOD);
  const drawers = h > 0.6 ? 3 : 2;
  const tall = (h - 0.1) / drawers;
  for (let drawer = 0; drawer < drawers; drawer++) {
    const bottom = 0.08 + drawer * tall;
    brush.box([-w + 0.02, bottom, d - 0.02, w - 0.02, bottom + tall - 0.02, d], LIGHT_WOOD);
    brush.box([-0.08, bottom + 0.12, d, 0.08, bottom + 0.14, d + 0.02], BLACK);
  }
}

function lShape(brush: FurnitureBrush, { w, d, h }: Sides): void {
  brush.box([-w, 0, -d, w, h, -d + Math.min(DEEPEST_ARM, d)], PLAIN);
  brush.box([w - Math.min(DEEPEST_ARM, w), 0, -d, w, h, d], PLAIN);
}

export const PLAIN_LOOK = look([PLAIN], (brush, { w, d, h }) =>
  brush.box([-w, 0, -d, w, h, d], PLAIN),
);

export const FURNITURE_LOOKS: Readonly<Record<string, FurnitureLook>> = {
  bed1: look([BLANKET], (brush, sides) => {
    const { w, d } = sides;
    bedFrame(brush, sides);
    brush.box([-w + 0.1, 0.5, -d + 0.12, w - 0.1, 0.62, -d + 0.5], WHITE);
  }),
  bed: look([BLANKET], (brush, sides) => {
    const { w, d } = sides;
    bedFrame(brush, sides);
    brush.box([-w + 0.1, 0.5, -d + 0.12, -0.05, 0.62, -d + 0.5], WHITE);
    brush.box([0.05, 0.5, -d + 0.12, w - 0.1, 0.62, -d + 0.5], WHITE);
  }),
  sofa: look([FABRIC, LIGHT_FABRIC], (brush, { w, d }) => {
    brush.box([-w, 0.06, -d, w, 0.42, d], FABRIC);
    brush.box([-w, 0.42, -d, w, 0.82, -d + 0.22], FABRIC);
    brush.box([-w, 0.42, -d, -w + 0.18, 0.6, d], FABRIC);
    brush.box([w - 0.18, 0.42, -d, w, 0.6, d], FABRIC);
    brush.box([-w + 0.2, 0.42, -d + 0.22, -0.01, 0.5, d - 0.02], LIGHT_FABRIC);
    brush.box([0.01, 0.42, -d + 0.22, w - 0.2, 0.5, d - 0.02], LIGHT_FABRIC);
    brush.box([-w + 0.22, 0.5, -d + 0.22, -w + 0.58, 0.8, -d + 0.32], CUSHION);
  }),
  lsofa: look([FABRIC, LIGHT_FABRIC], (brush, { w, d }) => {
    const back = -d + Math.min(DEEPEST_ARM, d);
    const arm = w - Math.min(DEEPEST_ARM, w);
    brush.box([-w, 0.06, -d, w, 0.42, back], FABRIC);
    brush.box([arm, 0.06, -d, w, 0.42, d], FABRIC);
    brush.box([-w, 0.42, -d, w, 0.82, -d + 0.22], FABRIC);
    brush.box([w - 0.22, 0.42, -d, w, 0.82, d], FABRIC);
    brush.box([-w, 0.42, -d, -w + 0.18, 0.6, back], FABRIC);
    brush.box([-w + 0.2, 0.42, -d + 0.22, w - 0.22, 0.5, back - 0.02], LIGHT_FABRIC);
    brush.box([arm + 0.02, 0.42, -d + 0.22, w - 0.22, 0.5, d - 0.02], LIGHT_FABRIC);
    brush.box([-w + 0.22, 0.5, -d + 0.22, -w + 0.58, 0.8, -d + 0.32], CUSHION);
  }),
  armchair: look(['#c98b5e', '#dda377'], (brush, { w, d }) => {
    brush.box([-w, 0.08, -d, w, 0.42, d], '#c98b5e');
    brush.box([-w, 0.42, -d, w, 0.85, -d + 0.18], '#c98b5e');
    brush.box([-w, 0.42, -d, -w + 0.14, 0.6, d], '#c98b5e');
    brush.box([w - 0.14, 0.42, -d, w, 0.6, d], '#c98b5e');
    brush.box([-w + 0.15, 0.42, -d + 0.18, w - 0.15, 0.5, d - 0.02], '#dda377');
  }),
  roundtop: look([WOOD], (brush, { w, d, h }) => {
    brush.round({ radii: [w * 0.5, d * 0.5], heights: [0, 0.03] }, DARK_WOOD);
    brush.round({ radii: [0.05, 0.05], heights: [0.03, h - 0.04] }, DARK_WOOD);
    brush.round({ radii: [w, d], heights: [h - 0.04, h] }, WOOD);
  }),
  cyl: look([PLAIN], (brush, { w, d, h }) =>
    brush.round({ radii: [w, d], heights: [0, h] }, PLAIN),
  ),
  ell: look([PLAIN], lShape),
  lamp: look([SHADE], (brush, { w, d, h }) => {
    brush.round({ radii: [w * 0.7, d * 0.7], heights: [0, 0.03] }, BLACK);
    brush.round({ radii: [0.015, 0.015], heights: [0.03, h - 0.3] }, BLACK);
    brush.round({ radii: [w, d], heights: [h - 0.32, h], topScale: 0.65 }, SHADE);
  }),
  dryer: look([METAL], (brush, { w, d, h }) => {
    brush.legs([-w, -d, w, d, h - 0.1], METAL, 0.02);
    for (let line = 0; line < 7; line++) {
      const z = -d + (line * (2 * d - 0.02)) / 6;
      brush.box([-w, h - 0.1, z, w, h - 0.085, z + 0.012], METAL);
    }
    brush.box([-w * 0.6, h - 0.5, -0.01, -w * 0.1, h - 0.08, 0.01], BLANKET);
    brush.box([0.05, h - 0.42, -0.12, w * 0.5, h - 0.08, -0.1], WHITE);
  }),
  bike: look(['#c96a6a'], (brush, { w, d }) => {
    const radius = 0.33;
    for (const middle of [-w + radius, w - radius]) {
      for (let part = 0; part < 24; part++) {
        const x = middle + Math.cos((part / 24) * FULL_TURN) * radius;
        const y = radius + Math.sin((part / 24) * FULL_TURN) * radius;
        brush.box([x - 0.035, y - 0.035, -0.02, x + 0.035, y + 0.035, 0.02], BLACK);
      }
    }
    const front = w - radius;
    brush.box([-w + radius, 0.55, -0.02, front - 0.1, 0.6, 0.02], '#c96a6a');
    brush.box([-w + radius, 0.3, -0.02, 0.05, 0.35, 0.02], '#c96a6a');
    brush.box([-0.25, 0.3, -0.02, -0.2, 0.85, 0.02], '#c96a6a');
    brush.box([front - 0.15, 0.33, -0.02, front - 0.1, 0.95, 0.02], '#c96a6a');
    brush.box([-0.34, 0.85, -0.07, -0.1, 0.9, 0.07], BLACK);
    brush.box([front - 0.15, 0.95, -d, front - 0.11, 0.99, d], BLACK);
  }),
  coffee: look([WOOD], (brush, { w, d, h }) => {
    brush.legs([-w + 0.04, -d + 0.04, w - 0.04, d - 0.04, h - 0.04]);
    brush.box([-w, h - 0.04, -d, w, h, d], WOOD);
    brush.box([-0.12, h, -0.08, 0.1, h + 0.03, 0.08], CUSHION);
  }),
  table: look([WOOD], (brush, { w, d }) => {
    brush.legs([-w + 0.06, -d + 0.4, w - 0.06, d - 0.4, 0.71]);
    brush.box([-w, 0.71, -d + 0.34, w, 0.75, d - 0.34], WOOD);
    for (const x of w >= 0.65 ? [-w / 2, w / 2] : [0]) {
      tableChair(brush, x, -d + 0.21);
      tableChair(brush, x, d - 0.21);
    }
    brush.round({ radii: [0.11, 0.11], heights: [0.75, 0.82], topScale: 1.25 }, WHITE);
  }),
  chair: look([COUNTER], (brush, { w, d }) => {
    const across = w * 0.88;
    const along = d * 0.88;
    brush.legs([-across, -along, across, along, 0.44], BLACK, 0.04);
    brush.box([-across, 0.44, -along, across, 0.5, along], COUNTER);
    brush.box([-across, 0.55, along - 0.05, across, 0.95, along], COUNTER);
  }),
  desk: look([WOOD], (brush, { w, d }) => {
    brush.legs([-w + 0.03, -d + 0.03, w - 0.03, d - 0.03, 0.71]);
    brush.box([-w, 0.71, -d, w, 0.75, d], WOOD);
    brush.box([-0.3, 0.84, -d + 0.1, 0.3, 1.2, -d + 0.13], BLACK);
    brush.box([-0.03, 0.75, -d + 0.1, 0.03, 0.86, -d + 0.14], METAL);
    brush.box([-0.22, 0.75, 0, 0.2, 0.77, 0.14], METAL);
  }),
  wardrobe: look(['#d9d2c5', '#e6e0d5', '#e1dacd'], (brush, { w, d, h }) => {
    brush.box([-w, 0, -d, w, h, d - 0.02], '#d9d2c5');
    const doors = Math.max(2, Math.round((2 * w) / 0.6));
    const wide = (2 * w) / doors;
    for (let door = 0; door < doors; door++) {
      const left = -w + door * wide;
      const odd = door % 2 === 1;
      const front = [left + 0.01, 0.06, d - 0.02, left + wide - 0.01, h - 0.02, d] as const;
      brush.box(front, odd ? '#e6e0d5' : '#e1dacd');
      const handle = left + (odd ? 0.05 : wide - 0.07);
      brush.box([handle, h * 0.44, d, handle + 0.02, h * 0.56, d + 0.02], GREY);
    }
  }),
  shelf: look([WOOD], (brush, { w, d, h }) => {
    brush.box([-w, 0, -d, -w + 0.03, h, d], WOOD);
    brush.box([w - 0.03, 0, -d, w, h, d], WOOD);
    brush.box([-w, 0, -d, w, h, -d + 0.02], DARK_WOOD);
    const levels = Math.max(1, Math.round(h / 0.38));
    const tall = (h - 0.03) / levels;
    const covers = ['#c96a6a', '#6a8fc9', '#d9b25f', '#7fb58c', '#a585cf'];
    for (let level = 0; level <= levels; level++) {
      const y = level * tall;
      brush.box([-w, y, -d, w, y + 0.03, d], WOOD);
      const books = level < levels ? 7 + (level % 3) : 0;
      for (let book = 0; book < books; book++) {
        const x = -w + 0.06 + book * 0.055;
        const top = y + 0.03 + tall * (0.5 + ((book * 7) % 5) * 0.06);
        if (x < w - 0.12) {
          brush.box([x, y + 0.03, -d + 0.05, x + 0.045, top, d - 0.05], covers[(book + level) % 5]);
        }
      }
    }
  }),
  dresser: look([WOOD, LIGHT_WOOD], chestOfDrawers),
  night: look([WOOD, LIGHT_WOOD], (brush, sides) => {
    const { h } = sides;
    chestOfDrawers(brush, sides);
    brush.round({ radii: [0.05, 0.05], heights: [h, h + 0.16] }, METAL);
    brush.round({ radii: [0.13, 0.13], heights: [h + 0.16, h + 0.34], topScale: 0.7 }, SHADE);
  }),
  tv: look([WHITE], (brush, { w, d, h }) => {
    brush.box([-w, 0.05, -d, w, 0.45, d], WHITE);
    brush.box([-w + 0.1, 0.55, -0.04, w - 0.1, Math.max(h, 0.7), 0], BLACK);
    brush.box([-0.14, 0.45, -0.08, 0.14, 0.55, 0.05], BLACK);
  }),
  rug: look(['#c7b6e2', '#d8caee'], (brush, { w, d }) => {
    brush.box([-w, 0, -d, w, 0.012, d], '#c7b6e2');
    brush.box([-w + 0.1, 0.012, -d + 0.1, w - 0.1, 0.016, d - 0.1], '#d8caee');
  }),
  plant: look(['#c9744f'], (brush, { w, d, h }) => {
    brush.round({ radii: [w * 0.6, d * 0.6], heights: [0, h * 0.25], topScale: 1.25 }, '#c9744f');
    brush.round({ radii: [0.02, 0.02], heights: [h * 0.25, h * 0.6] }, DARK_WOOD);
    brush.ball([0, h * 0.68, 0, w * 1.2], '#4f9c66');
    brush.ball([w * 0.6, h * 0.86, w * 0.25, w * 0.9], '#5fae77');
    brush.ball([-w * 0.65, h * 0.8, -w * 0.2, w * 0.85], '#46905c');
  }),
  cage: look([FABRIC], (brush, { w, d, h }) => {
    brush.box([-w, 0, -d, w, 0.14, d], FABRIC);
    brush.box([-w + 0.02, 0.14, -d + 0.02, w - 0.02, 0.17, d - 0.02], '#e3c999');
    for (let bar = 0; bar <= 10; bar++) {
      const x = -w + (bar * (2 * w - 0.015)) / 10;
      const thick = bar % 10 === 0 ? 0.015 : 0.006;
      brush.box([x, 0.14, -d, x + thick, h, -d + thick], METAL);
      brush.box([x, 0.14, d - thick, x + thick, h, d], METAL);
    }
    brush.box([-w, h - 0.015, -d, w, h, -d + 0.015], METAL);
    brush.box([-w, h - 0.015, d - 0.015, w, h, d], METAL);
    brush.box([0.18, 0.17, -0.12, 0.4, 0.32, 0.12], WOOD);
    brush.ball([-0.15, 0.24, 0.05, 0.075], '#d89a55');
    brush.ball([-0.08, 0.265, 0.05, 0.05], '#e6b67a');
  }),
  kitchen: look(['#e8e6ee', '#dedbe8'], (brush, { w, d }) => {
    brush.box([-w, 0.08, -d, w, 0.86, d - 0.03], '#e8e6ee');
    brush.box([-w, 0.86, -d, w, 0.9, d], COUNTER);
    const doors = Math.max(1, Math.round((2 * w) / 0.6));
    const wide = (2 * w) / doors;
    for (let door = 0; door < doors; door++) {
      const left = -w + door * wide;
      brush.box([left + 0.01, 0.1, d - 0.03, left + wide - 0.01, 0.84, d - 0.01], '#dedbe8');
      brush.box([left + 0.12, 0.78, d - 0.01, left + wide - 0.12, 0.8, d + 0.01], GREY);
    }
    brush.box([-w + 0.16, 0.9, -d + 0.12, -w + 0.68, 0.905, d - 0.12], METAL);
    brush.box([-w + 0.4, 0.9, -d + 0.05, -w + 0.43, 1.15, -d + 0.08], METAL);
    brush.box([w - 0.68, 0.9, -d + 0.06, w - 0.2, 0.908, d - 0.08], BLACK);
  }),
  fridge: look([METAL, '#d2d6de'], (brush, { w, d, h }) => {
    brush.box([-w, 0.03, -d, w, h, d - 0.03], METAL);
    brush.box([-w + 0.01, 0.05, d - 0.03, w - 0.01, h * 0.37, d], '#d2d6de');
    brush.box([-w + 0.01, h * 0.38, d - 0.03, w - 0.01, h - 0.01, d], '#d2d6de');
    brush.box([w - 0.09, h * 0.48, d, w - 0.06, h * 0.75, d + 0.03], GREY);
  }),
  tub: look([WHITE], (brush, { w, d, h }) => {
    brush.box([-w, 0, -d, w, h - 0.08, d], WHITE);
    brush.box([-w, h - 0.08, -d, w, h, -d + 0.07], WHITE);
    brush.box([-w, h - 0.08, d - 0.07, w, h, d], WHITE);
    brush.box([-w, h - 0.08, -d, -w + 0.09, h, d], WHITE);
    brush.box([w - 0.09, h - 0.08, -d, w, h, d], WHITE);
    brush.box([-w + 0.09, h - 0.08, -d + 0.07, w - 0.09, h - 0.06, d - 0.07], '#9fd0ea');
  }),
  shower: look([WHITE], (brush, { w, d, h }) => {
    brush.box([-w, 0, -d, w, 0.08, d], WHITE);
    brush.box([w - 0.02, 0.08, d - 0.02, w, h, d], METAL);
    brush.box([-w, 0.08, d - 0.015, w, h, d], '#b9d9ea');
    brush.box([-0.02, 0.9, -d, 0.02, h, -d + 0.04], METAL);
    brush.box([-0.1, h - 0.04, -d, 0.1, h, -d + 0.22], METAL);
  }),
  toilet: look([WHITE], (brush, { w, d, h }) => {
    const at = [0, 0.08] as const;
    brush.box([-w, 0.4, -d, w, h, -d + 0.17], WHITE);
    brush.round({ at, radii: [w * 0.7, d * 0.6], heights: [0, 0.38], topScale: 1.25 }, WHITE);
    brush.round({ at, radii: [w * 0.92, d * 0.72], heights: [0.38, 0.43] }, '#ffffff');
  }),
  sink: look([WOOD], (brush, { w, d, h }) => {
    brush.box([-w, 0.3, -d, w, h - 0.13, d - 0.03], WOOD);
    brush.box([-w, h - 0.13, -d, w, h, d], WHITE);
    const at = [0, 0.02] as const;
    brush.round({ at, radii: [w * 0.6, d * 0.55], heights: [h, h + 0.004] }, '#cfd6df');
    brush.box([-0.015, h, -d + 0.04, 0.015, h + 0.16, -d + 0.07], METAL);
  }),
  washer: look([WHITE], (brush, { w, d, h }) => {
    brush.box([-w, 0.02, -d, w, h, d - 0.02], WHITE);
    brush.box([-0.19, 0.2, d - 0.02, 0.19, 0.58, d], METAL);
    brush.box([-0.14, 0.25, d, 0.14, 0.53, d + 0.01], '#3a4556');
    brush.box([-w + 0.03, h - 0.13, d - 0.02, w - 0.03, h - 0.03, d - 0.005], '#d5d8df');
  }),
};
