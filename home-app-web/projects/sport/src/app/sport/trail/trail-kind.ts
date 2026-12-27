import { TrailKind } from '../data/sport-models';

export type BaseLayer = 'street' | 'topographic';

export interface TrailKindLook {
  readonly kind: TrailKind;
  readonly page: 'mountains' | 'bike';
  readonly texts: 'hike' | 'ride';
  readonly textKeys: 'sport.trail.hike' | 'sport.trail.ride';
  readonly colour: string;
  readonly baseLayer: BaseLayer;
  readonly trailsShown: boolean;
  readonly centre: readonly [number, number];
  readonly zoom: number;
}

export const TRAIL_LOOKS: Readonly<Record<TrailKind, TrailKindLook>> = {
  HIKE: {
    kind: 'HIKE',
    page: 'mountains',
    texts: 'hike',
    textKeys: 'sport.trail.hike',
    colour: 'var(--hike)',
    baseLayer: 'topographic',
    trailsShown: false,
    centre: [49.24, 19.98],
    zoom: 12,
  },
  RIDE: {
    kind: 'RIDE',
    page: 'bike',
    texts: 'ride',
    textKeys: 'sport.trail.ride',
    colour: 'var(--ride)',
    baseLayer: 'street',
    trailsShown: true,
    centre: [54.45, 18.6],
    zoom: 11,
  },
};
