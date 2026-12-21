import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { READY_LAYOUTS, ReadyLayoutService } from '../plan/ready-layout.service';
import { EMPTY_LAYOUT, PlanLayout, Point } from '../plan/plan-models';
import { item, opening, room } from '../plan/plan-testing';
import { WalkService } from './walk.service';

const STEP = 20;
const ROOMS: PlanLayout = {
  ...EMPTY_LAYOUT,
  rooms: [room('salon', [0, 0, 400, 300]), room('kuchnia', [400, 0, 200, 300])],
};
const DOOR = opening('DOOR', { direction: 'VERTICAL', x: 400, y: 100, length: 80 });

describe('WalkService', () => {
  beforeEach(() => TestBed.configureTestingModule({ imports: [translationTesting] }));

  const walk = () => TestBed.inject(WalkService);

  function reached(layout: PlanLayout, start: Point): Set<string> {
    const seen = new Set<string>();
    const waiting = [start];
    while (waiting.length > 0) {
      const point = waiting.pop() as Point;
      const key = `${point.x},${point.y}`;
      if (seen.has(key) || !walk().isFree(layout, point)) {
        continue;
      }
      seen.add(key);
      waiting.push(
        { x: point.x + STEP, y: point.y },
        { x: point.x - STEP, y: point.y },
        { x: point.x, y: point.y + STEP },
        { x: point.x, y: point.y - STEP },
      );
    }
    return seen;
  }

  it('stops at walls', () => {
    expect(walk().isFree(ROOMS, { x: 200, y: 150 })).toBe(true);
    expect(walk().isFree(ROOMS, { x: 398, y: 140 })).toBe(false);
  });

  it('goes through a door between rooms but not through the one outside', () => {
    const outside = opening('DOOR', { direction: 'VERTICAL', x: 0, y: 100, length: 80 });
    const layout = { ...ROOMS, openings: [DOOR, outside] };

    expect(walk().isFree(layout, { x: 400, y: 140 })).toBe(true);
    expect(walk().isFree(layout, { x: 4, y: 140 })).toBe(false);
  });

  it('goes around tall furniture only', () => {
    const size = { width: 100, depth: 60, height: 200 };
    const layout = { ...ROOMS, items: [item('szafa', [200, 150], { size })] };

    expect(walk().isFree(layout, { x: 200, y: 150 })).toBe(false);
    const low = { ...ROOMS, items: [item('sofa', [200, 150])] };
    expect(walk().isFree(low, { x: 200, y: 150 })).toBe(true);
  });

  it('slides along a wall instead of stopping', () => {
    const moved = walk().moved(ROOMS, { x: 30, y: 150 }, { x: -20, y: 20 });

    expect(moved).toEqual({ x: 30, y: 170 });
  });

  it.each(READY_LAYOUTS)('starts in %s where every room can be reached', (name) => {
    const layout = TestBed.inject(ReadyLayoutService).layoutOf(name);
    const { point } = walk().start(layout);

    const places = [...reached(layout, point)].map((key) => key.split(',').map(Number));

    for (const { area, name: room } of layout.rooms) {
      const inside = places.some(
        ([x, y]) =>
          x > area.x && x < area.x + area.width && y > area.y && y < area.y + area.length,
      );
      expect(inside, room).toBe(true);
    }
  });
});
