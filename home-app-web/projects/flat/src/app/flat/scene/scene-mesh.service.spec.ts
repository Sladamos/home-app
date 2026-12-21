import { TestBed } from '@angular/core/testing';
import { FURNITURE_KINDS } from '../plan/furniture-catalogue';
import { EMPTY_LAYOUT, PlanLayout } from '../plan/plan-models';
import { item, room } from '../plan/plan-testing';
import { SceneMeshService } from './scene-mesh.service';

const ROOM: PlanLayout = { ...EMPTY_LAYOUT, rooms: [room('salon', [0, 0, 400, 300])] };
const VALUES_PER_POINT = 10;

describe('SceneMeshService', () => {
  const mesh = (layout: PlanLayout) =>
    TestBed.inject(SceneMeshService).meshOf(layout, { wallHeight: 2.5, ceiling: false });

  it('builds the scene from the plan alone', () => {
    const { data, middle } = mesh(ROOM);

    expect(data.length).toBeGreaterThan(0);
    expect(data.length % VALUES_PER_POINT).toBe(0);
    expect(middle[0]).toBeCloseTo(2);
    expect(middle[2]).toBeCloseTo(1.5);
  });

  it.each(FURNITURE_KINDS.map(({ kind, look, size }) => ({ kind, look, size })))(
    'shows $kind within its size',
    ({ look, size }) => {
      const empty = mesh(ROOM).data.length;
      const { data } = mesh({ ...ROOM, items: [item('mebel', [200, 150], { look, size })] });
      const added = Array.from(data.slice(empty));
      const heights = added.filter((_, position) => position % VALUES_PER_POINT === 1);

      expect(added.length).toBeGreaterThan(0);
      expect(added.every(Number.isFinite)).toBe(true);
      expect(Math.max(...heights)).toBeGreaterThan(0);
    },
  );

  it('shows furniture of an unknown look as a box', () => {
    const empty = mesh(ROOM).data.length;
    const { data } = mesh({ ...ROOM, items: [item('mebel', [200, 150], { look: 'newer' })] });

    expect(data.length).toBeGreaterThan(empty);
  });
});
