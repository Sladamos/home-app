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
  readonly exercises: number;
  readonly plans: number;
  readonly workouts: number;
}

export interface SportBackupFile {
  readonly name: string;
  readonly content: Blob;
}

export const EXERCISE_KINDS = ['WEIGHTED', 'BODYWEIGHT', 'TIMED'] as const;
export type ExerciseKind = (typeof EXERCISE_KINDS)[number];

export interface ExercisePlan {
  readonly name: string;
  readonly kind: ExerciseKind;
}

export interface Exercise extends ExercisePlan {
  readonly id: string;
}

export const WEEKDAYS = [
  'MONDAY',
  'TUESDAY',
  'WEDNESDAY',
  'THURSDAY',
  'FRIDAY',
  'SATURDAY',
  'SUNDAY',
] as const;
export type Weekday = (typeof WEEKDAYS)[number];

export interface PlanExercise {
  readonly exerciseId: string;
  readonly sets: number;
  readonly countFrom: number;
  readonly countTo: number;
  readonly countStep: number;
  readonly weightStepGrams: number;
}

export interface PlanDay {
  readonly name: string;
  readonly weekday: Weekday;
  readonly exercises: readonly PlanExercise[];
}

export interface TrainingPlanPlan {
  readonly name: string;
  readonly days: readonly PlanDay[];
}

export interface TrainingPlan extends TrainingPlanPlan {
  readonly id: string;
  readonly active: boolean;
}

export interface WorkoutSet {
  readonly count: number;
  readonly weightGrams: number;
}

export interface WorkoutExercise {
  readonly exerciseId: string;
  readonly sets: readonly WorkoutSet[];
}

export interface WorkoutPlan {
  readonly day: string;
  readonly name: string;
  readonly durationSeconds: number | null;
  readonly note: string;
  readonly exercises: readonly WorkoutExercise[];
}

export interface Workout extends WorkoutPlan {
  readonly id: string;
}
