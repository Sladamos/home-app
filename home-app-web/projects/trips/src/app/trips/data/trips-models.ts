import {
  TripSummaryView,
  TripView,
  TripsCostView,
  TripsPersonView,
  TripsPlaceView,
  TripsSeatView,
  TripsStayView,
  TripsTrashedView,
} from '../../api/trips';

export type TripSummary = TripSummaryView;
export type Trip = TripView;
export type Place = TripsPlaceView;
export type Stay = TripsStayView;
export type Cost = TripsCostView;
export type Person = TripsPersonView;
export type Seat = TripsSeatView;
export type Trashed = TripsTrashedView;
export type TripStatus = TripView['status'];
export type TrashKind = TripsTrashedView['kind'];

export const TRIP_STATUSES = ['PLANNED', 'IDEA', 'PAST'] as const;
export const TRASH_KINDS = ['TRIP', 'PLACE', 'STAY', 'COST'] as const;
export const TRIP_TABS = ['places', 'stays', 'costs'] as const;
export type TripTab = (typeof TRIP_TABS)[number];

export interface TripsBackupFile {
  readonly name: string;
  readonly content: Blob;
}

export interface BackupSummary {
  readonly createdAt: string;
  readonly trips: number;
}

export interface TripsSnapshot {
  readonly seat: Seat;
  readonly people: readonly Person[];
  readonly trips: readonly TripSummary[];
  readonly trash: readonly Trashed[];
  readonly details: Readonly<Record<string, Trip>>;
}
