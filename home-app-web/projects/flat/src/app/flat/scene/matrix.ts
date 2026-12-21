export type Vector = readonly [number, number, number];

export function subtract(first: Vector, second: Vector): Vector {
  return [first[0] - second[0], first[1] - second[1], first[2] - second[2]];
}

export function dot(first: Vector, second: Vector): number {
  return first[0] * second[0] + first[1] * second[1] + first[2] * second[2];
}

export function crossed(first: Vector, second: Vector): Vector {
  return [
    first[1] * second[2] - first[2] * second[1],
    first[2] * second[0] - first[0] * second[2],
    first[0] * second[1] - first[1] * second[0],
  ];
}

export function normalized(vector: Vector): Vector {
  const length = Math.hypot(...vector) || 1;
  return [vector[0] / length, vector[1] / length, vector[2] / length];
}

export function multiplied(first: Float32Array, second: Float32Array): Float32Array {
  const product = new Float32Array(16);
  for (let column = 0; column < 4; column++) {
    for (let row = 0; row < 4; row++) {
      for (let step = 0; step < 4; step++) {
        product[column * 4 + row] += first[step * 4 + row] * second[column * 4 + step];
      }
    }
  }
  return product;
}

export interface Sight {
  readonly eye: Vector;
  readonly target: Vector;
  readonly up: Vector;
}

export function lookAt({ eye, target, up }: Sight): Float32Array {
  const back = normalized(subtract(eye, target));
  const right = normalized(crossed(up, back));
  const top = crossed(back, right);
  return new Float32Array([
    ...[right[0], top[0], back[0], 0],
    ...[right[1], top[1], back[1], 0],
    ...[right[2], top[2], back[2], 0],
    ...[-dot(right, eye), -dot(top, eye), -dot(back, eye), 1],
  ]);
}

export interface Lens {
  readonly angle: number;
  readonly aspect: number;
  readonly near: number;
  readonly far: number;
}

export function perspective({ angle, aspect, near, far }: Lens): Float32Array {
  const scale = 1 / Math.tan(angle / 2);
  return new Float32Array([
    ...[scale / aspect, 0, 0, 0],
    ...[0, scale, 0, 0],
    ...[0, 0, (far + near) / (near - far), -1],
    ...[0, 0, (2 * far * near) / (near - far), 0],
  ]);
}

export function orthographic(size: number, near: number, far: number): Float32Array {
  return new Float32Array([
    ...[1 / size, 0, 0, 0],
    ...[0, 1 / size, 0, 0],
    ...[0, 0, -2 / (far - near), 0],
    ...[0, 0, -(far + near) / (far - near), 1],
  ]);
}
