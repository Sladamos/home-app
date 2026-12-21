import { FloorKind, OpeningKind, PlanItem, PlanOpening, PlanRoom, WallSpan } from './plan-models';

export function room(id: string, [x, y, width, length]: readonly number[]): PlanRoom {
  const floor: FloorKind = 'WOOD';
  return { id, name: id, area: { x, y, width, length }, floor };
}

export function item(id: string, [x, y]: readonly number[], change: Partial<PlanItem> = {}) {
  const size = { width: 100, depth: 60, height: 80 };
  return {
    id,
    name: id,
    look: 'box',
    color: '',
    size,
    place: { x, y, rotation: 0 },
    ...change,
  } satisfies PlanItem;
}

export function opening(kind: OpeningKind, span: WallSpan): PlanOpening {
  return { id: kind, kind, span };
}
