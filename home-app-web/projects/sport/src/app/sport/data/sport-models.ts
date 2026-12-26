export const SWIM_STYLES = [
  'FRONT_CRAWL',
  'BREASTSTROKE',
  'BACKSTROKE',
  'BUTTERFLY',
  'MIXED',
] as const;
export type SwimStyle = (typeof SWIM_STYLES)[number];

export interface SwimPlan {
  readonly day: string;
  readonly place: string;
  readonly poolLength: number | null;
  readonly distance: number;
  readonly durationSeconds: number;
  readonly style: SwimStyle;
  readonly note: string;
}

export interface Swim extends SwimPlan {
  readonly id: string;
}

export interface WeightPlan {
  readonly day: string;
  readonly grams: number;
}

export interface Weight extends WeightPlan {
  readonly id: string;
}

export interface BloodPressurePlan {
  readonly measuredAt: string;
  readonly systolic: number;
  readonly diastolic: number;
  readonly pulse: number | null;
}

export interface BloodPressure extends BloodPressurePlan {
  readonly id: string;
}

export interface InTrash<T> {
  readonly entry: T;
  readonly trashedOn: string;
  readonly purgedOn: string;
}

export interface BackupSummary {
  readonly createdAt: string;
  readonly swims: number;
  readonly weights: number;
  readonly bloodPressures: number;
}

export interface SportBackupFile {
  readonly name: string;
  readonly content: Blob;
}
