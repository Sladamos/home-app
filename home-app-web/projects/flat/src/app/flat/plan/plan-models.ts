export type FloorKind = 'WOOD' | 'TILE';
export type OpeningKind = 'DOOR' | 'WINDOW';
export type WallDirection = 'HORIZONTAL' | 'VERTICAL';

export interface RoomArea {
  readonly x: number;
  readonly y: number;
  readonly width: number;
  readonly length: number;
}

export interface PlanRoom {
  readonly id: string;
  readonly name: string;
  readonly area: RoomArea;
  readonly floor: FloorKind;
}

export interface WallSpan {
  readonly direction: WallDirection;
  readonly x: number;
  readonly y: number;
  readonly length: number;
}

export interface PlanOpening {
  readonly id: string;
  readonly kind: OpeningKind;
  readonly span: WallSpan;
}

export interface FurnitureSize {
  readonly width: number;
  readonly depth: number;
  readonly height: number;
}

export interface FurniturePlace {
  readonly x: number;
  readonly y: number;
  readonly rotation: number;
}

export interface FurnitureModel {
  readonly name: string;
  readonly look: string;
  readonly color: string;
  readonly size: FurnitureSize;
}

export interface OwnFurniture extends FurnitureModel {
  readonly id: string;
}

export interface PlanItem extends FurnitureModel {
  readonly id: string;
  readonly place: FurniturePlace;
}

export interface PlanPicture {
  readonly photoId: string;
  readonly area: RoomArea;
  readonly shown: boolean;
}

export interface PlanLayout {
  readonly rooms: readonly PlanRoom[];
  readonly openings: readonly PlanOpening[];
  readonly items: readonly PlanItem[];
  readonly picture?: PlanPicture;
}

export interface FlatPlan {
  readonly revision: number;
  readonly layout: PlanLayout;
}

export interface Point {
  readonly x: number;
  readonly y: number;
}

export interface Box {
  readonly left: number;
  readonly top: number;
  readonly right: number;
  readonly bottom: number;
}

export interface WallLine {
  readonly direction: WallDirection;
  readonly at: number;
  readonly from: number;
  readonly to: number;
}

export interface WallPart extends WallLine {
  readonly kind: 'WALL' | OpeningKind;
}

export type PlanProblemKind = 'outside' | 'inWall' | 'blocksDoor' | 'overlaps';

export interface PlanProblem {
  readonly kind: PlanProblemKind;
  readonly items: readonly PlanItem[];
}

export const EMPTY_LAYOUT: PlanLayout = { rooms: [], openings: [], items: [] };
export const WALL_HALF = 6;
export const LOOK_OF_RUG = 'rug';
