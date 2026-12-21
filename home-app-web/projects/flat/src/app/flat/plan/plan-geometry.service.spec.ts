import { TestBed } from '@angular/core/testing';
import { PlanGeometryService } from './plan-geometry.service';
import { EMPTY_LAYOUT, PlanItem, PlanLayout } from './plan-models';
import { item, opening, room } from './plan-testing';

const TWO_ROOMS: PlanLayout = {
  ...EMPTY_LAYOUT,
  rooms: [room('salon', [0, 0, 400, 300]), room('kuchnia', [400, 0, 200, 300])],
};
const DOOR = opening('DOOR', { direction: 'VERTICAL', x: 400, y: 100, length: 80 });

describe('PlanGeometryService', () => {
  const geometry = () => TestBed.inject(PlanGeometryService);
  const kinds = (layout: PlanLayout) =>
    geometry()
      .problems(layout)
      .map(({ kind }) => kind);
  const withItems = (...items: PlanItem[]): PlanLayout => ({ ...TWO_ROOMS, items });

  it('counts the area of all rooms in square metres', () => {
    expect(geometry().squareMetres(TWO_ROOMS)).toBe(18);
  });

  it('draws one wall between two rooms', () => {
    const lines = geometry().lines(TWO_ROOMS);

    const between = lines.filter(({ direction, at }) => direction === 'VERTICAL' && at === 400);
    expect(between).toEqual([{ direction: 'VERTICAL', at: 400, from: 0, to: 300 }]);
    expect(lines).toHaveLength(5);
  });

  it('cuts a door out of a wall', () => {
    const walls = geometry().walls({ ...TWO_ROOMS, openings: [DOOR] });

    const between = walls.filter(({ direction, at }) => direction === 'VERTICAL' && at === 400);
    expect(between.map(({ kind, from, to }) => [kind, from, to])).toEqual([
      ['WALL', -6, 100],
      ['DOOR', 100, 180],
      ['WALL', 180, 306],
    ]);
  });

  it('forgets an opening whose wall is gone', () => {
    const [salon] = TWO_ROOMS.rooms;
    const moved = { ...DOOR, span: { ...DOOR.span, x: 500 } };

    const walls = geometry().walls({ ...EMPTY_LAYOUT, rooms: [salon], openings: [moved] });

    expect(walls.every(({ kind }) => kind === 'WALL')).toBe(true);
  });

  it('turns the footprint together with the furniture', () => {
    const turned = item('sofa', [100, 100], { place: { x: 100, y: 100, rotation: 90 } });

    expect(geometry().footprint(turned)).toEqual({ left: 70, right: 130, top: 50, bottom: 150 });
  });

  it('finds furniture outside the flat', () => {
    expect(kinds(withItems(item('sofa', [900, 100])))).toEqual(['outside']);
  });

  it('finds furniture standing in a wall', () => {
    expect(kinds(withItems(item('sofa', [30, 100])))).toEqual(['inWall']);
  });

  it('accepts furniture touching a wall', () => {
    expect(kinds(withItems(item('sofa', [56, 36])))).toEqual([]);
  });

  it('finds furniture in the way of a door', () => {
    const layout = { ...withItems(item('szafa', [330, 140])), openings: [DOOR] };

    expect(kinds(layout)).toEqual(['blocksDoor']);
  });

  it('finds furniture standing on other furniture, but not on a rug', () => {
    const sofa = item('sofa', [150, 100]);
    const rug = item('dywan', [150, 120], { look: 'rug' });

    expect(kinds(withItems(sofa, rug))).toEqual([]);
    expect(kinds(withItems(sofa, item('stolik', [170, 120])))).toEqual(['overlaps']);
  });

  it('lets a chair stand under a table', () => {
    const table = item('stół', [150, 100], { look: 'table' });
    const chair = item('krzesło', [150, 130], { look: 'chair' });

    expect(kinds(withItems(table, chair))).toEqual([]);
  });

  it('lets a table stand in the corner of an L-shaped sofa', () => {
    const size = { width: 250, depth: 180, height: 80 };
    const corner = item('narożnik', [140, 100], { look: 'lsofa', size });
    const table = item('stolik', [70, 160], { size: { width: 80, depth: 50, height: 40 } });

    expect(kinds(withItems(corner, table))).toEqual([]);
  });

  it('puts furniture dropped near a wall right against it, in whole centimetres', () => {
    const sofa = item('sofa', [0, 0], { size: { width: 205, depth: 61, height: 80 } });

    const place = geometry().settled(TWO_ROOMS, sofa, { x: 115, y: 45 });

    expect(place).toEqual({ x: 109, y: 37, rotation: 0 });
  });

  it('keeps furniture away from walls where it was dropped', () => {
    const place = geometry().settled(TWO_ROOMS, item('sofa', [0, 0]), { x: 203, y: 152 });

    expect(place).toEqual({ x: 205, y: 150, rotation: 0 });
  });

  it('finds a free place for new furniture', () => {
    const layout = withItems(item('sofa', [56, 36]));
    const added = item('szafa', [0, 0]);

    const place = geometry().freePlace(layout, added);

    expect(kinds({ ...layout, items: [...layout.items, { ...added, place }] })).toEqual([]);
  });

  it('puts furniture in the middle when nothing is free', () => {
    const huge = item('scena', [0, 0], { size: { width: 900, depth: 900, height: 10 } });

    expect(geometry().freePlace(TWO_ROOMS, huge)).toEqual({ x: 200, y: 150, rotation: 0 });
  });

  it('moves the edge of a room to the edge of its neighbour', () => {
    const near = geometry().nearEdge(TWO_ROOMS, { axis: 'x', value: 391, skippedRoom: 'salon' });
    const far = geometry().nearEdge(TWO_ROOMS, { axis: 'x', value: 342, skippedRoom: 'salon' });

    expect(near).toBe(400);
    expect(far).toBe(340);
  });
});
