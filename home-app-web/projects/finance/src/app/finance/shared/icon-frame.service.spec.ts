import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { IconFrameService, Pixels } from './icon-frame.service';

type Colour = readonly [number, number, number, number];

const WHITE: Colour = [255, 255, 255, 255];
const NEAR_WHITE: Colour = [250, 252, 249, 255];
const RED: Colour = [220, 20, 30, 255];
const CLEAR: Colour = [0, 0, 0, 0];

function picture(
  width: number,
  height: number,
  colourAt: (x: number, y: number) => Colour,
): Pixels {
  const data = new Uint8ClampedArray(width * height * 4);
  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      data.set(colourAt(x, y), (y * width + x) * 4);
    }
  }
  return { data, width, height };
}

function service(): IconFrameService {
  return TestBed.inject(IconFrameService);
}

describe('IconFrameService', () => {
  it('cuts a plain white margin and keeps its colour behind the logo', () => {
    const logo = picture(10, 8, (x, y) =>
      x >= 3 && x <= 5 && y >= 2 && y <= 6 ? RED : x === 0 && y === 4 ? NEAR_WHITE : WHITE,
    );

    expect(service().frameOf(logo)).toEqual({
      content: { x: 3, y: 2, width: 3, height: 5 },
      background: 'rgb(255, 255, 255)',
    });
  });

  it('cuts a see-through margin and leaves it see-through', () => {
    const logo = picture(6, 6, (x, y) => (x === 2 && y === 3 ? RED : CLEAR));

    expect(service().frameOf(logo)).toEqual({
      content: { x: 2, y: 3, width: 1, height: 1 },
      background: null,
    });
  });

  it('keeps a photo whole when its corners differ', () => {
    const photo = picture(4, 4, (x, y) => ((x + y) % 2 === 0 ? RED : [x * 60, y * 60, 90, 255]));

    expect(service().frameOf(photo).content).toEqual({ x: 0, y: 0, width: 4, height: 4 });
    expect(service().frameOf(photo).background).toBeNull();
  });

  it('keeps a picture of one plain colour whole', () => {
    expect(service().frameOf(picture(3, 3, () => RED)).content).toEqual({
      x: 0,
      y: 0,
      width: 3,
      height: 3,
    });
  });
});
