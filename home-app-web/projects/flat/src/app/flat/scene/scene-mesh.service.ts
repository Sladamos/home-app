import { Injectable, inject } from '@angular/core';
import { PlanGeometryService } from '../plan/plan-geometry.service';
import { PlanLayout, PlanRoom, WallPart } from '../plan/plan-models';
import { FurnitureBrush } from './furniture-brush';
import { FURNITURE_LOOKS, PLAIN_LOOK } from './furniture-looks';
import { Vector } from './matrix';
import { Colour, MATERIAL, Material, Mesh, colourOf } from './mesh';
import { WalkService } from './walk.service';

const METRE = 100;
export const FULL_WALL = 2.5;
const WALL = colourOf('#f1eef6');
const WALL_TOP = colourOf('#6b6384');
const GLASS = colourOf('#a9d4f2');
const DOOR = colourOf('#8a5f3f');
const SILL = colourOf('#ffffff');
const CEILING = colourOf('#fbfafd');
const BASE = colourOf('#4a4363');
const TILES = colourOf('#cdd3de');
const BOARDS = colourOf('#c89a68');
const WALL_THICKNESS = 0.06;
const OPENING_TOP = 2.1;
const WINDOW_BOTTOM = 0.9;

export interface SceneOptions {
  readonly wallHeight: number;
  readonly ceiling: boolean;
}

export interface SceneMesh {
  readonly data: Float32Array<ArrayBuffer>;
  readonly middle: Vector;
  readonly size: number;
}

interface Slab {
  readonly heights: readonly [from: number, to: number];
  readonly thickness: number;
  readonly colour: Colour;
  readonly material?: Material;
}

/** Builds the 3D scene out of the plan; nobody has to model anything. */
@Injectable({ providedIn: 'root' })
export class SceneMeshService {
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly walkService = inject(WalkService);

  meshOf(layout: PlanLayout, { wallHeight, ceiling }: SceneOptions): SceneMesh {
    const mesh = new Mesh();
    for (const room of layout.rooms) {
      this.addFloor(mesh, room);
      if (ceiling) {
        this.addCeiling(mesh, room);
      }
    }
    for (const wall of this.planGeometryService.walls(layout)) {
      const leadsOutside = wall.kind === 'DOOR' && !this.walkService.leadsToRoom(layout, wall);
      this.slabsOf(wall.kind, wallHeight, leadsOutside).forEach((slab) =>
        this.addSlab(mesh, wall, slab),
      );
    }
    for (const item of layout.items) {
      const { ownColours, paint } = FURNITURE_LOOKS[item.look] ?? PLAIN_LOOK;
      paint(new FurnitureBrush(mesh, item, ownColours));
    }
    const { left, right, top, bottom } = this.planGeometryService.bounds(layout);
    return {
      data: new Float32Array(mesh.data),
      middle: [(left + right) / 2 / METRE, 0.3, (top + bottom) / 2 / METRE],
      size: Math.hypot(right - left, bottom - top) / METRE,
    };
  }

  private addFloor(mesh: Mesh, room: PlanRoom): void {
    const [x1, z1, x2, z2] = this.edgesOf(room);
    const tiled = room.floor === 'TILE';
    mesh.quad(
      [
        [x1, 0, z1],
        [x1, 0, z2],
        [x2, 0, z2],
        [x2, 0, z1],
      ],
      {
        normal: [0, 1, 0],
        colour: tiled ? TILES : BOARDS,
        material: tiled ? MATERIAL.tile : MATERIAL.wood,
      },
    );
    const edge = WALL_THICKNESS;
    mesh.box([x1 - edge, -0.16, z1 - edge], [x2 + edge, -0.01, z2 + edge], BASE);
  }

  private addCeiling(mesh: Mesh, room: PlanRoom): void {
    const [x1, z1, x2, z2] = this.edgesOf(room);
    mesh.quad(
      [
        [x1, FULL_WALL, z1],
        [x2, FULL_WALL, z1],
        [x2, FULL_WALL, z2],
        [x1, FULL_WALL, z2],
      ],
      { normal: [0, -1, 0], colour: CEILING, material: MATERIAL.ceiling },
    );
  }

  private slabsOf(kind: WallPart['kind'], height: number, leadsOutside: boolean): readonly Slab[] {
    const above = this.solid(OPENING_TOP, FULL_WALL, height);
    if (kind === 'WALL') {
      return this.solid(0, FULL_WALL, height);
    }
    const openingTop = Math.min(OPENING_TOP, height);
    if (kind === 'DOOR') {
      const leaf: Slab = { heights: [0, openingTop], thickness: 0.03, colour: DOOR };
      return leadsOutside ? [...above, leaf] : above;
    }
    const pane: Slab = {
      heights: [WINDOW_BOTTOM, openingTop],
      thickness: 0.015,
      colour: GLASS,
      material: MATERIAL.glass,
    };
    const sill: Slab = {
      heights: [WINDOW_BOTTOM, Math.min(WINDOW_BOTTOM + 0.04, height)],
      thickness: 0.07,
      colour: SILL,
    };
    return [...this.solid(0, WINDOW_BOTTOM, height), pane, sill, ...above];
  }

  private solid(from: number, to: number, height: number): readonly Slab[] {
    const wall: Slab = {
      heights: [from, Math.min(to, height)],
      thickness: WALL_THICKNESS,
      colour: WALL,
    };
    const cut = height < FULL_WALL && to >= height && from < height;
    const top: Slab = {
      heights: [height, height + 0.012],
      thickness: WALL_THICKNESS + 0.002,
      colour: WALL_TOP,
    };
    return cut ? [wall, top] : [wall];
  }

  private addSlab(mesh: Mesh, wall: WallPart, slab: Slab): void {
    const [bottom, top] = slab.heights;
    if (top <= bottom) {
      return;
    }
    const [from, to, at] = [wall.from / METRE, wall.to / METRE, wall.at / METRE];
    const { thickness, colour, material } = slab;
    if (wall.direction === 'HORIZONTAL') {
      mesh.box([from, bottom, at - thickness], [to, top, at + thickness], colour, material);
    } else {
      mesh.box([at - thickness, bottom, from], [at + thickness, top, to], colour, material);
    }
  }

  private edgesOf(room: PlanRoom): readonly [number, number, number, number] {
    const { left, top, right, bottom } = this.planGeometryService.roomBox(room);
    return [left / METRE, top / METRE, right / METRE, bottom / METRE];
  }
}
