import { TestBed } from '@angular/core/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { PlanGeometryService } from './plan-geometry.service';
import { READY_LAYOUTS, ReadyLayoutService } from './ready-layout.service';

describe('ReadyLayoutService', () => {
  beforeEach(() => TestBed.configureTestingModule({ imports: [translationTesting] }));

  const service = () => TestBed.inject(ReadyLayoutService);
  const problems = (layout: Parameters<PlanGeometryService['problems']>[0]) =>
    TestBed.inject(PlanGeometryService).problems(layout);

  it.each(READY_LAYOUTS)('furnishes %s so that everything fits', (name) => {
    const layout = service().layoutOf(name);

    expect(layout.rooms.length).toBeGreaterThan(2);
    expect(layout.items.length).toBeGreaterThan(8);
    expect(problems(layout)).toEqual([]);
  });

  it('gives every part its own id', () => {
    const { rooms, openings, items } = service().layoutOf('twoRooms');
    const ids = [...rooms, ...openings, ...items].map(({ id }) => id);

    expect(new Set(ids).size).toBe(ids.length);
  });

  it('lays rooms typed as sizes next to each other', () => {
    const rooms = service().roomsOf([
      { name: 'Salon', width: 480, length: 380 },
      { name: 'Kuchnia', width: 260, length: 300 },
      { name: 'Sypialnia', width: 360, length: 320 },
    ]);

    expect(rooms.map(({ area }) => [area.x, area.y])).toEqual([
      [0, 0],
      [480, 0],
      [0, 380],
    ]);
    expect(rooms.map(({ floor }) => floor)).toEqual(['WOOD', 'TILE', 'WOOD']);
  });
});
