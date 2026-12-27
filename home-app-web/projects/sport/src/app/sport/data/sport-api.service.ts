import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  SportBackupSummaryView,
  SportBloodPressureView,
  SportChessAccountView,
  SportChessView,
  SportCruiseView,
  SportTrashedCruiseView,
  SportExerciseView,
  SportImportedTrackView,
  SportMapSettingsView,
  SportRouteView,
  SportTrackPointView,
  SportTrackView,
  SportTrashedRouteView,
  SportTrashedTripView,
  SportTripView,
  SportSwimView,
  SportTrashedBloodPressureView,
  SportTrashedSwimView,
  SportTrashedWeightView,
  SportTrashedWorkoutView,
  SportTrainingPlanView,
  SportWeightView,
  SportWorkoutView,
} from '../../api/sport';
import {
  BackupSummary,
  BloodPressure,
  BloodPressurePlan,
  ChessRecord,
  Cruise,
  CruisePlan,
  LogbookPlan,
  TrashedCruise,
  Waypoint,
  Exercise,
  ExercisePlan,
  ImportedTrack,
  InTrash,
  MapSettings,
  Route,
  RoutePlan,
  Track,
  TrackPoint,
  TrailKind,
  TrashedTrail,
  Trip,
  TripPlan,
  SportBackupFile,
  Swim,
  SwimPlan,
  TrainingPlan,
  TrainingPlanPlan,
  Weight,
  WeightPlan,
  Workout,
  WorkoutPlan,
} from './sport-models';

const API = '/api/sport';
const BINARY = new HttpHeaders({ 'Content-Type': 'application/octet-stream' });

export type SportKind =
  'swim' | 'weight' | 'bloodPressure' | 'workout' | 'route' | 'trip' | 'cruise';

const TRASH_ADDRESSES: Readonly<Record<SportKind, string>> = {
  swim: `${API}/swim-trash`,
  weight: `${API}/weight-trash`,
  bloodPressure: `${API}/blood-pressure-trash`,
  workout: `${API}/workout-trash`,
  route: `${API}/route-trash`,
  trip: `${API}/trip-trash`,
  cruise: `${API}/cruise-trash`,
};

@Injectable({ providedIn: 'root' })
export class SportApiService {
  private readonly httpClient = inject(HttpClient);

  swims(): Observable<readonly Swim[]> {
    const views = this.httpClient.get<SportSwimView[]>(`${API}/swims`);
    return views.pipe(map((list) => list.map((view) => this.swimOf(view))));
  }

  swimTrash(): Observable<readonly InTrash<Swim>[]> {
    const views = this.httpClient.get<SportTrashedSwimView[]>(TRASH_ADDRESSES.swim);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...view }) => ({
          entry: this.swimOf({ ...view, note: '' }),
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  addSwim(id: string, plan: SwimPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/swims/${id}`, this.swimRequestOf(plan));
  }

  changeSwim(id: string, plan: SwimPlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/swims/${id}`, this.swimRequestOf(plan));
  }

  weights(): Observable<readonly Weight[]> {
    return this.httpClient.get<SportWeightView[]>(`${API}/weights`);
  }

  weightTrash(): Observable<readonly InTrash<Weight>[]> {
    const views = this.httpClient.get<SportTrashedWeightView[]>(TRASH_ADDRESSES.weight);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...entry }) => ({ entry, trashedOn, purgedOn })),
      ),
    );
  }

  addWeight(id: string, plan: WeightPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/weights/${id}`, plan);
  }

  changeWeight(id: string, plan: WeightPlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/weights/${id}`, plan);
  }

  bloodPressures(): Observable<readonly BloodPressure[]> {
    const views = this.httpClient.get<SportBloodPressureView[]>(`${API}/blood-pressures`);
    return views.pipe(map((list) => list.map((view) => this.bloodPressureOf(view))));
  }

  bloodPressureTrash(): Observable<readonly InTrash<BloodPressure>[]> {
    const views = this.httpClient.get<SportTrashedBloodPressureView[]>(
      TRASH_ADDRESSES.bloodPressure,
    );
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...view }) => ({
          entry: this.bloodPressureOf(view),
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  addBloodPressure(id: string, plan: BloodPressurePlan): Observable<unknown> {
    return this.httpClient.put(`${API}/blood-pressures/${id}`, this.bloodPressureRequestOf(plan));
  }

  changeBloodPressure(id: string, plan: BloodPressurePlan): Observable<unknown> {
    const request = this.bloodPressureRequestOf(plan);
    return this.httpClient.patch(`${API}/blood-pressures/${id}`, request);
  }

  exercises(): Observable<readonly Exercise[]> {
    return this.httpClient.get<SportExerciseView[]>(`${API}/exercises`);
  }

  addExercise(id: string, plan: ExercisePlan): Observable<unknown> {
    return this.httpClient.put(`${API}/exercises/${id}`, plan);
  }

  changeExercise(id: string, plan: ExercisePlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/exercises/${id}`, plan);
  }

  removeExercise(id: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/exercises/${id}`);
  }

  plans(): Observable<readonly TrainingPlan[]> {
    return this.httpClient.get<SportTrainingPlanView[]>(`${API}/plans`);
  }

  addPlan(id: string, plan: TrainingPlanPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/plans/${id}`, plan);
  }

  changePlan(id: string, plan: TrainingPlanPlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/plans/${id}`, plan);
  }

  activatePlan(id: string): Observable<unknown> {
    return this.httpClient.patch(`${API}/plans/${id}`, { active: true });
  }

  removePlan(id: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/plans/${id}`);
  }

  workouts(): Observable<readonly Workout[]> {
    const views = this.httpClient.get<SportWorkoutView[]>(`${API}/workouts`);
    return views.pipe(map((list) => list.map((view) => this.workoutOf(view))));
  }

  workoutTrash(): Observable<readonly InTrash<Workout>[]> {
    const views = this.httpClient.get<SportTrashedWorkoutView[]>(TRASH_ADDRESSES.workout);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...view }) => ({
          entry: this.workoutOf({ ...view, note: '' }),
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  addWorkout(id: string, plan: WorkoutPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/workouts/${id}`, this.workoutRequestOf(plan));
  }

  changeWorkout(id: string, plan: WorkoutPlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/workouts/${id}`, this.workoutRequestOf(plan));
  }

  routes(): Observable<readonly Route[]> {
    const views = this.httpClient.get<SportRouteView[]>(`${API}/routes`);
    return views.pipe(map((list) => list.map((view) => this.routeOf(view))));
  }

  routeTrash(): Observable<readonly InTrash<TrashedTrail>[]> {
    const views = this.httpClient.get<SportTrashedRouteView[]>(TRASH_ADDRESSES.route);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, id, kind, name, region, distance }) => ({
          entry: { id, kind, name, when: region, distance },
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  putRoute(id: string, plan: RoutePlan, trackId: string): Observable<unknown> {
    return this.httpClient.put(`${API}/routes/${id}`, { ...plan, trackId });
  }

  trips(): Observable<readonly Trip[]> {
    const views = this.httpClient.get<SportTripView[]>(`${API}/trips`);
    return views.pipe(map((list) => list.map((view) => this.tripOf(view))));
  }

  tripTrash(): Observable<readonly InTrash<TrashedTrail>[]> {
    const views = this.httpClient.get<SportTrashedTripView[]>(TRASH_ADDRESSES.trip);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, id, kind, name, day, distance }) => ({
          entry: { id, kind, name, when: day, distance },
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  putTrip(id: string, plan: TripPlan, trackId: string): Observable<unknown> {
    return this.httpClient.put(`${API}/trips/${id}`, { ...plan, trackId });
  }

  putTrack(id: string, points: readonly TrackPoint[]): Observable<Track> {
    const track = this.httpClient.put<SportTrackView>(`${API}/tracks/${id}`, { points });
    return track.pipe(map((view) => this.trackOf(view)));
  }

  trackPoints(id: string): Observable<readonly TrackPoint[]> {
    const points = this.httpClient.get<SportTrackPointView[]>(`${API}/tracks/${id}/points`);
    return points.pipe(map((list) => list.map((point) => this.pointOf(point))));
  }

  importTrack(file: Blob): Observable<ImportedTrack> {
    const imported = this.httpClient.post<SportImportedTrackView>(`${API}/track-imports`, file, {
      headers: BINARY,
    });
    return imported.pipe(
      map((view) => ({
        points: view.points.map((point) => this.pointOf(point)),
        name: view.name ?? null,
        day: view.day ?? null,
        durationSeconds: view.durationSeconds ?? null,
      })),
    );
  }

  routeAlong(kind: TrailKind, waypoints: readonly TrackPoint[]): Observable<readonly TrackPoint[]> {
    const points = this.httpClient.post<SportTrackPointView[]>(`${API}/routing`, {
      kind,
      waypoints,
    });
    return points.pipe(map((list) => list.map((point) => this.pointOf(point))));
  }

  heights(points: readonly TrackPoint[]): Observable<readonly TrackPoint[]> {
    const filled = this.httpClient.post<SportTrackPointView[]>(`${API}/heights`, { points });
    return filled.pipe(map((list) => list.map((point) => this.pointOf(point))));
  }

  cruises(): Observable<readonly Cruise[]> {
    const views = this.httpClient.get<SportCruiseView[]>(`${API}/cruises`);
    return views.pipe(map((list) => list.map((view) => this.cruiseOf(view))));
  }

  cruiseTrash(): Observable<readonly InTrash<TrashedCruise>[]> {
    const views = this.httpClient.get<SportTrashedCruiseView[]>(TRASH_ADDRESSES.cruise);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...entry }) => ({ entry, trashedOn, purgedOn })),
      ),
    );
  }

  putCruise(id: string, plan: CruisePlan, waypoints: readonly Waypoint[]): Observable<unknown> {
    return this.httpClient.put(`${API}/cruises/${id}`, this.cruiseRequestOf(plan, waypoints));
  }

  changeWaypoints(id: string, waypoints: readonly Waypoint[]): Observable<unknown> {
    return this.httpClient.patch(`${API}/cruises/${id}`, { waypoints });
  }

  putLogbookEntry(cruiseId: string, entryId: string, plan: LogbookPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/cruises/${cruiseId}/logbook/${entryId}`, plan);
  }

  removeLogbookEntry(cruiseId: string, entryId: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/cruises/${cruiseId}/logbook/${entryId}`);
  }

  chessLogin(): Observable<string | null> {
    const account = this.httpClient.get<SportChessAccountView>(`${API}/chess-account`);
    return account.pipe(map((view) => view.login ?? null));
  }

  connectChess(login: string): Observable<unknown> {
    return this.httpClient.put(`${API}/chess-account`, { login });
  }

  forgetChess(): Observable<unknown> {
    return this.httpClient.delete(`${API}/chess-account`);
  }

  chess(): Observable<ChessRecord> {
    const view = this.httpClient.get<SportChessView>(`${API}/chess`);
    return view.pipe(
      map((record) => ({
        ...record,
        tacticsHighest: record.tacticsHighest ?? null,
        ratings: record.ratings.map((rating) => ({ ...rating, best: rating.best ?? null })),
      })),
    );
  }

  mapSettings(): Observable<MapSettings> {
    return this.httpClient.get<SportMapSettingsView>(`${API}/map-settings`);
  }

  moveToTrash(kind: SportKind, id: string): Observable<unknown> {
    return this.httpClient.put(`${TRASH_ADDRESSES[kind]}/${id}`, null);
  }

  restore(kind: SportKind, id: string): Observable<unknown> {
    return this.httpClient.delete(`${TRASH_ADDRESSES[kind]}/${id}`);
  }

  emptyTrash(kind: SportKind): Observable<unknown> {
    return this.httpClient.delete(TRASH_ADDRESSES[kind]);
  }

  downloadBackup(): Observable<SportBackupFile> {
    return this.httpClient.get(`${API}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => {
        const disposition = response.headers.get('Content-Disposition') ?? '';
        const name = /filename="([^"]+)"/.exec(disposition)?.[1] ?? 'sport-backup.zip';
        return { name, content: response.body ?? new Blob() };
      }),
    );
  }

  backupSummary(file: Blob): Observable<BackupSummary> {
    return this.httpClient.post<SportBackupSummaryView>(`${API}/backup/summary`, file, {
      headers: BINARY,
    });
  }

  restoreBackup(file: Blob): Observable<unknown> {
    return this.httpClient.put(`${API}/backup`, file, { headers: BINARY });
  }

  private cruiseOf(view: SportCruiseView): Cruise {
    return {
      ...view,
      hours: view.hours ?? null,
      nightHours: view.nightHours ?? null,
      waypoints: view.waypoints.map(({ latitude, longitude, name }) => ({
        latitude,
        longitude,
        name,
      })),
      logbook: view.logbook.map((entry) => ({ ...entry, course: entry.course ?? null })),
    };
  }

  private cruiseRequestOf(plan: CruisePlan, waypoints: readonly Waypoint[]): object {
    const { name, from, to, yacht, role, skipper, crew, hours, nightHours } = plan;
    return {
      name,
      from,
      to,
      board: { yacht, role, skipper, crew },
      sailing: { hours, nightHours },
      waypoints,
    };
  }

  private swimOf(view: SportSwimView): Swim {
    const { id, day, place, effort, style, note } = view;
    return {
      id,
      day,
      place: place.name,
      poolLength: place.poolLength ?? null,
      distance: effort.distance,
      durationSeconds: effort.durationSeconds,
      style,
      note,
    };
  }

  private swimRequestOf(plan: SwimPlan): object {
    const { day, place, poolLength, distance, durationSeconds, style, note } = plan;
    return {
      day,
      place: { name: place, poolLength },
      effort: { distance, durationSeconds },
      style,
      note,
    };
  }

  private routeOf(view: SportRouteView): Route {
    const { id, kind, name, region, estimatedSeconds, note, track } = view;
    return {
      id,
      kind,
      name,
      region,
      estimatedSeconds: estimatedSeconds ?? null,
      note,
      track: this.trackOf(track),
    };
  }

  private tripOf(view: SportTripView): Trip {
    const { id, kind, name, day, durationSeconds, note, track, routeId } = view;
    return {
      id,
      kind,
      name,
      day,
      durationSeconds: durationSeconds ?? null,
      note,
      track: this.trackOf(track),
      routeId: routeId ?? null,
    };
  }

  private trackOf(view: SportTrackView): Track {
    return { ...view, highest: view.highest ?? null };
  }

  private pointOf(view: SportTrackPointView): TrackPoint {
    return { ...view, elevation: view.elevation ?? null };
  }

  private workoutOf(view: SportWorkoutView): Workout {
    return { ...view, durationSeconds: view.durationSeconds ?? null };
  }

  private workoutRequestOf(plan: WorkoutPlan): object {
    return { ...plan, durationSeconds: plan.durationSeconds ?? 0 };
  }

  private bloodPressureOf(view: SportBloodPressureView): BloodPressure {
    const { id, measuredAt, reading } = view;
    const { systolic, diastolic, pulse } = reading;
    return { id, measuredAt, systolic, diastolic, pulse: pulse ?? null };
  }

  private bloodPressureRequestOf(plan: BloodPressurePlan): object {
    const { measuredAt, systolic, diastolic, pulse } = plan;
    return { measuredAt, reading: { systolic, diastolic, pulse } };
  }
}
