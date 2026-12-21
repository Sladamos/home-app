import { TestBed } from '@angular/core/testing';
import { PlanChangeService } from './plan-change.service';
import { EMPTY_LAYOUT, PlanLayout } from './plan-models';
import { item, opening, room } from './plan-testing';

const DOOR = opening('DOOR', { direction: 'VERTICAL', x: 400, y: 100, length: 80 });
const WINDOW = opening('WINDOW', { direction: 'HORIZONTAL', x: 100, y: 0, length: 140 });
const LAYOUT: PlanLayout = {
  ...EMPTY_LAYOUT,
  rooms: [room('salon', [0, 0, 400, 300]), room('kuchnia', [400, 0, 200, 300])],
  openings: [DOOR, WINDOW],
  items: [item('sofa', [150, 100]), item('lodówka', [500, 100])],
};

describe('PlanChangeService', () => {
  const service = () => TestBed.inject(PlanChangeService);

  it('takes furniture and windows along when a room moves, but leaves a shared door', () => {
    const { rooms, items, openings } = service().withRoomMoved(LAYOUT, 'salon', { x: -50, y: 20 });

    expect(rooms[0].area).toEqual({ x: -50, y: 20, width: 400, length: 300 });
    expect(items.map(({ place }) => [place.x, place.y])).toEqual([
      [100, 120],
      [500, 100],
    ]);
    expect(openings).toEqual([DOOR, { ...WINDOW, span: { ...WINDOW.span, x: 50, y: 20 } }]);
  });

  it.each([
    [{ x: 1, y: 0.5 }, { x: 350, y: 90 }, [0, 0, 350, 300]],
    [{ x: 0, y: 0.5 }, { x: 50, y: 90 }, [50, 0, 350, 300]],
    [{ x: 1, y: 1 }, { x: 10, y: 10 }, [0, 0, 60, 60]],
    [{ x: 0, y: 0 }, { x: 900, y: 900 }, [340, 240, 60, 60]],
  ])('pulls the handle %o of a room to %o', (handle, point, [x, y, width, length]) => {
    const { rooms } = service().withRoomPulled(LAYOUT, { roomId: 'salon', handle, point });

    expect(rooms[0].area).toEqual({ x, y, width, length });
  });

  it('puts a door on the nearest wall, away from its corners', () => {
    const added = service().openingAt(LAYOUT, 'DOOR', { x: 408, y: 20 });

    expect(added?.span).toEqual({ direction: 'VERTICAL', x: 400, y: 10, length: 85 });
  });

  it('puts no window far from walls', () => {
    expect(service().openingAt(LAYOUT, 'WINDOW', { x: 200, y: 150 })).toBeNull();
  });

  it('slides an opening only along its wall', () => {
    const { openings } = service().withOpeningSlid(LAYOUT, 'DOOR', 900);

    expect(openings[0].span).toEqual({ ...DOOR.span, y: 215 });
  });

  it('turns furniture by a quarter', () => {
    const { items } = service().withItemTurned(LAYOUT, 'sofa');

    expect(items[0].place.rotation).toBe(90);
  });

  it('scales the picture under the plan to a wall of a known length', () => {
    const picture = { photoId: 'rzut', area: { x: 0, y: 0, width: 900, length: 600 }, shown: true };
    const line = { from: { x: 100, y: 0 }, to: { x: 400, y: 0 } };

    const scaled = service().withPictureScaled({ ...EMPTY_LAYOUT, picture }, line, 450);

    expect(scaled.picture?.area).toEqual({ x: 0, y: 0, width: 1350, length: 900 });
  });
});
