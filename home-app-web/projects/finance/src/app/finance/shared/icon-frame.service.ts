import { Injectable } from '@angular/core';

export interface Pixels {
  readonly data: Uint8ClampedArray;
  readonly width: number;
  readonly height: number;
}

export interface ContentBox {
  readonly x: number;
  readonly y: number;
  readonly width: number;
  readonly height: number;
}

export interface IconFrame {
  readonly content: ContentBox;
  readonly background: string | null;
}

const CHANNELS = 4;
const COLOUR_TOLERANCE = 60;
const SEE_THROUGH = 24;
const MATCHING_CORNERS = 3;

@Injectable({ providedIn: 'root' })
export class IconFrameService {
  frameOf(pixels: Pixels): IconFrame {
    const whole = { x: 0, y: 0, width: pixels.width, height: pixels.height };
    const reference = this.pixelAt(pixels, 0, 0);
    const corners = [
      reference,
      this.pixelAt(pixels, pixels.width - 1, 0),
      this.pixelAt(pixels, 0, pixels.height - 1),
      this.pixelAt(pixels, pixels.width - 1, pixels.height - 1),
    ];
    const plainEdge =
      corners.filter((corner) => this.sameAs(corner, reference)).length >= MATCHING_CORNERS;
    if (!plainEdge) {
      return { content: whole, background: null };
    }
    const content = this.contentBox(pixels, reference) ?? whole;
    const background =
      reference[3] < SEE_THROUGH ? null : `rgb(${reference[0]}, ${reference[1]}, ${reference[2]})`;
    return { content, background };
  }

  private contentBox(pixels: Pixels, reference: readonly number[]): ContentBox | null {
    let left = pixels.width;
    let top = pixels.height;
    let right = -1;
    let bottom = -1;
    for (let y = 0; y < pixels.height; y++) {
      for (let x = 0; x < pixels.width; x++) {
        if (!this.sameAs(this.pixelAt(pixels, x, y), reference)) {
          left = Math.min(left, x);
          right = Math.max(right, x);
          top = Math.min(top, y);
          bottom = Math.max(bottom, y);
        }
      }
    }
    return right < 0
      ? null
      : { x: left, y: top, width: right - left + 1, height: bottom - top + 1 };
  }

  private pixelAt(pixels: Pixels, x: number, y: number): readonly number[] {
    const start = (y * pixels.width + x) * CHANNELS;
    return Array.from(pixels.data.subarray(start, start + CHANNELS));
  }

  private sameAs(pixel: readonly number[], reference: readonly number[]): boolean {
    if (pixel[3] < SEE_THROUGH && reference[3] < SEE_THROUGH) {
      return true;
    }
    const difference =
      Math.abs(pixel[0] - reference[0]) +
      Math.abs(pixel[1] - reference[1]) +
      Math.abs(pixel[2] - reference[2]) +
      Math.abs(pixel[3] - reference[3]);
    return difference <= COLOUR_TOLERANCE;
  }
}
