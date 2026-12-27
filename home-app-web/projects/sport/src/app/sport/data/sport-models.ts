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
  readonly routes: number;
  readonly trips: number;
  readonly cruises: number;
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

export const TRAIL_KINDS = ['HIKE', 'RIDE'] as const;
export type TrailKind = (typeof TRAIL_KINDS)[number];

export interface TrackPoint {
  readonly latitude: number;
  readonly longitude: number;
  readonly elevation: number | null;
}

export interface TrackBounds {
  readonly south: number;
  readonly west: number;
  readonly north: number;
  readonly east: number;
}

export interface Track {
  readonly id: string;
  readonly distance: number;
  readonly climb: number;
  readonly descent: number;
  readonly highest: number | null;
  readonly bounds: TrackBounds;
}

export interface RoutePlan {
  readonly kind: TrailKind;
  readonly name: string;
  readonly region: string;
  readonly estimatedSeconds: number | null;
  readonly note: string;
}

export interface Route extends RoutePlan {
  readonly id: string;
  readonly track: Track;
}

export interface TripPlan {
  readonly kind: TrailKind;
  readonly name: string;
  readonly day: string;
  readonly durationSeconds: number | null;
  readonly note: string;
  readonly routeId: string | null;
}

export interface Trip extends TripPlan {
  readonly id: string;
  readonly track: Track;
}

export interface TrashedTrail {
  readonly id: string;
  readonly kind: TrailKind;
  readonly name: string;
  readonly when: string;
  readonly distance: number;
}

export interface ImportedTrack {
  readonly points: readonly TrackPoint[];
  readonly name: string | null;
  readonly day: string | null;
  readonly durationSeconds: number | null;
}

export interface MapLayer {
  readonly address: string;
  readonly attribution: string;
  readonly maxZoom: number;
}

export interface MapSettings {
  readonly street: MapLayer;
  readonly topographic: MapLayer;
  readonly hikingTrails: MapLayer;
  readonly cyclingTrails: MapLayer;
  readonly seaMarks: MapLayer;
  readonly windAddress: string;
}

export const CREW_ROLES = ['CREW', 'WATCH_OFFICER', 'HELMSMAN', 'SKIPPER'] as const;
export type CrewRole = (typeof CREW_ROLES)[number];

export const WIND_DIRECTIONS = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'] as const;
export type WindDirection = (typeof WIND_DIRECTIONS)[number];

export interface Waypoint {
  readonly latitude: number;
  readonly longitude: number;
  readonly name: string;
}

export interface LogbookPlan {
  readonly at: string;
  readonly windForce: number;
  readonly windDirection: WindDirection;
  readonly course: number | null;
  readonly text: string;
}

export interface LogbookEntry extends LogbookPlan {
  readonly id: string;
}

export interface CruisePlan {
  readonly name: string;
  readonly from: string;
  readonly to: string;
  readonly yacht: string;
  readonly role: CrewRole;
  readonly skipper: string;
  readonly crew: string;
  readonly hours: number | null;
  readonly nightHours: number | null;
}

export interface Cruise extends CruisePlan {
  readonly id: string;
  readonly waypoints: readonly Waypoint[];
  readonly logbook: readonly LogbookEntry[];
}

export interface TrashedCruise {
  readonly id: string;
  readonly name: string;
  readonly from: string;
  readonly to: string;
}

export const CHESS_TIME_CLASSES = ['RAPID', 'BLITZ', 'BULLET', 'DAILY'] as const;
export type ChessTimeClass = (typeof CHESS_TIME_CLASSES)[number];
export type ChessColour = 'WHITE' | 'BLACK';
export type ChessResult = 'WIN' | 'DRAW' | 'LOSS';

export interface ChessRating {
  readonly timeClass: ChessTimeClass;
  readonly current: number;
  readonly best: number | null;
}

export interface ChessGame {
  readonly playedAt: string;
  readonly timeClass: ChessTimeClass;
  readonly colour: ChessColour;
  readonly opponent: string;
  readonly opponentRating: number;
  readonly rating: number;
  readonly result: ChessResult;
  readonly opening: string;
  readonly address: string;
}

export interface ChessRecord {
  readonly login: string;
  readonly readAt: string;
  readonly ratings: readonly ChessRating[];
  readonly tacticsHighest: number | null;
  readonly games: readonly ChessGame[];
}
