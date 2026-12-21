import { FurnitureModel, FurnitureSize } from './plan-models';

export const FURNITURE_GROUPS = [
  'living',
  'bedroom',
  'storage',
  'workAndMeals',
  'kitchen',
  'bathroom',
  'other',
] as const;
export type FurnitureGroup = (typeof FURNITURE_GROUPS)[number];

export const OWN_LOOKS = ['box', 'cyl', 'ell'] as const;

export const FURNITURE_COLOURS = [
  '#5b7fc4',
  '#4f9c8a',
  '#7fb069',
  '#d9a441',
  '#c9744f',
  '#b5527a',
  '#8d79c4',
  '#eceaf0',
  '#8b8f9c',
  '#2f2c38',
  '#b98a5c',
  '#6f4e37',
] as const;

export interface FurnitureKind extends Omit<FurnitureModel, 'name'> {
  readonly kind: string;
  readonly group: FurnitureGroup;
}

type Measures = readonly [width: number, depth: number, height: number];

function furniture(
  group: FurnitureGroup,
  kind: string,
  [width, depth, height]: Measures,
  look = kind,
  color = '',
): FurnitureKind {
  const size: FurnitureSize = { width, depth, height };
  return { kind, group, look, color, size };
}

export const FURNITURE_KINDS: readonly FurnitureKind[] = [
  furniture('living', 'sofa', [200, 90, 80]),
  furniture('living', 'sofa2', [150, 85, 80], 'sofa'),
  furniture('living', 'corner', [250, 180, 80], 'lsofa'),
  furniture('living', 'armchair', [80, 80, 85]),
  furniture('living', 'pouf', [50, 50, 42], 'cyl', '#8d79c4'),
  furniture('living', 'coffee', [80, 50, 42]),
  furniture('living', 'coffeeround', [70, 70, 42], 'roundtop'),
  furniture('living', 'tv', [160, 40, 115]),
  furniture('living', 'rug', [200, 140, 1]),
  furniture('living', 'lamp', [40, 40, 160]),
  furniture('living', 'plant', [40, 40, 120]),
  furniture('bedroom', 'bed90', [90, 205, 50], 'bed1'),
  furniture('bedroom', 'bed140', [140, 205, 50], 'bed'),
  furniture('bedroom', 'bed', [160, 205, 50]),
  furniture('bedroom', 'bed180', [180, 210, 50], 'bed'),
  furniture('bedroom', 'night', [45, 40, 50]),
  furniture('bedroom', 'dresser', [100, 45, 85]),
  furniture('bedroom', 'mirror', [60, 10, 180], 'box', '#b7d3e2'),
  furniture('storage', 'wardrobe1', [100, 60, 215], 'wardrobe'),
  furniture('storage', 'wardrobe15', [150, 60, 215], 'wardrobe'),
  furniture('storage', 'wardrobe', [200, 60, 215]),
  furniture('storage', 'shelf', [80, 30, 190]),
  furniture('storage', 'shelflow', [120, 35, 80], 'shelf'),
  furniture('storage', 'coat', [90, 35, 180], 'box', '#8a6a4f'),
  furniture('workAndMeals', 'desk1', [100, 60, 74], 'desk'),
  furniture('workAndMeals', 'desk', [140, 70, 74]),
  furniture('workAndMeals', 'chair', [50, 50, 90]),
  furniture('workAndMeals', 'table2', [80, 140, 75], 'table'),
  furniture('workAndMeals', 'table', [140, 150, 75]),
  furniture('workAndMeals', 'table6', [200, 160, 75], 'table'),
  furniture('workAndMeals', 'round', [110, 110, 75], 'roundtop'),
  furniture('kitchen', 'kitchen', [240, 60, 90]),
  furniture('kitchen', 'counter', [60, 60, 90], 'box', '#dedbe8'),
  furniture('kitchen', 'island', [150, 80, 90], 'box', '#5b586a'),
  furniture('kitchen', 'fridge', [60, 65, 185]),
  furniture('kitchen', 'stove', [60, 60, 90], 'washer'),
  furniture('kitchen', 'dish', [60, 60, 85], 'box', '#c3c8d2'),
  furniture('bathroom', 'sink', [60, 45, 85]),
  furniture('bathroom', 'toilet', [40, 60, 80]),
  furniture('bathroom', 'tub', [170, 75, 58]),
  furniture('bathroom', 'shower', [90, 90, 200]),
  furniture('bathroom', 'washer', [60, 60, 85]),
  furniture('bathroom', 'dryer', [180, 55, 100]),
  furniture('other', 'cage', [100, 50, 60]),
  furniture('other', 'bike', [180, 60, 105]),
  furniture('other', 'piano', [150, 60, 125], 'box', '#2b2633'),
  furniture('other', 'bin', [30, 30, 60], 'cyl', '#8b8f9c'),
  furniture('other', 'radiator', [100, 10, 60], 'box', '#eceaf0'),
];
