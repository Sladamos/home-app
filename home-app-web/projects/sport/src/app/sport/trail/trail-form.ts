import {
  ChangeDetectionStrategy,
  Component,
  DOCUMENT,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { ClockService, ConfirmService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Observable, catchError, map, of } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import { TrackPoint, TrailKind } from '../data/sport-models';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { messageKeyOf } from '../shared/problem-message';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { SportTextService } from '../shared/sport-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { TrailDraft, TrailDraftErrors, TrailDraftService, TrailMode } from './trail-draft.service';
import { TrailGeometryService } from './trail-geometry.service';
import { TrailGpxService } from './trail-gpx.service';
import { TRAIL_LOOKS } from './trail-kind';
import { MapPick, TrailMap, TrailMapLine } from './trail-map';
import { TrailService } from './trail.service';

const STRAIGHT_STEP_METRES = 200;
const PROFILE_STEP_METRES = 50;
const MOST_HEIGHTS_ASKED = 400;

type TextField = 'name' | 'time' | 'region' | 'note';

@Component({
  selector: 'app-trail-form',
  imports: [DateField, LineChart, SportModal, TrailMap, TranslocoDirective],
  templateUrl: './trail-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrailForm implements OnInit {
  private readonly trailService = inject(TrailService);
  private readonly trailDraftService = inject(TrailDraftService);
  private readonly trailGeometryService = inject(TrailGeometryService);
  private readonly trailGpxService = inject(TrailGpxService);
  private readonly sportApiService = inject(SportApiService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);
  private readonly document = inject(DOCUMENT);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly mode = input.required<TrailMode>();
  readonly trailKind = input.required<TrailKind>();
  readonly entryId = input<string | null>(null);
  readonly alongRouteId = input<string | null>(null);
  private readonly newId = crypto.randomUUID();

  protected readonly look = computed(() => TRAIL_LOOKS[this.trailKind()]);
  protected readonly texts = computed(() => this.look().textKeys);
  protected readonly settings = this.trailService.mapSettings;
  protected readonly draft = signal<TrailDraft>(
    this.trailDraftService.empty(this.clockService.today()),
  );
  private readonly saved = signal<TrailDraft>(this.draft());
  private readonly loadedTrack = signal<{ id: string; points: readonly TrackPoint[] } | null>(null);
  protected readonly loading = signal(false);
  protected readonly following = signal(true);
  private readonly submitted = signal(false);

  protected readonly points = computed(() => this.trailDraftService.pointsOf(this.draft()));
  protected readonly routing = computed(
    () => this.trailDraftService.pendingCount(this.draft()) > 0,
  );
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<TrailDraftErrors>(() =>
    this.submitted() ? this.trailDraftService.errorsOf(this.draft(), this.mode()) : {},
  );
  protected readonly lines = computed<readonly TrailMapLine[]>(() => {
    const segments = this.draft().segments;
    return segments.map((segment, index) => {
      const before = segments[index - 1]?.points.at(-1);
      const points = before ? [before, ...segment.points] : segment.points;
      return { id: segment.key, name: '', points, chosen: true, pending: segment.pending };
    });
  });
  protected readonly measures = computed(() => this.trailGeometryService.measures(this.points()));
  protected readonly speed = computed(() => {
    const seconds = this.trailDraftService.secondsOf(this.draft());
    const metres = this.measures().distance;
    return seconds && metres ? metres / 1000 / (seconds / 3600) : null;
  });
  protected readonly profile = computed<readonly ChartSeries[]>(() => {
    const marks = this.trailGeometryService.profile(this.points(), PROFILE_STEP_METRES);
    const metres = (elevation: number): string =>
      this.translocoService.translate('sport.trail.metres', { count: Math.round(elevation) });
    const points = marks.map((mark) => ({
      x: mark.kilometres,
      y: mark.elevation,
      label: `${this.kilometresText(mark.kilometres * 1000)}: ${metres(mark.elevation)}`,
    }));
    const name = this.translocoService.translate('sport.trail.profile');
    return points.length > 1 ? [{ name, colour: this.look().colour, points, dots: false }] : [];
  });
  protected readonly regions = computed(() => [
    ...new Set(
      this.trailService
        .routesOf(this.trailKind())
        .map((route) => route.region)
        .filter(Boolean),
    ),
  ]);
  protected readonly heading = computed(() => {
    const editing = this.entryId() !== null;
    const key =
      this.mode() === 'route'
        ? editing
          ? 'sport.trail.editRoute'
          : 'sport.trail.newRoute'
        : `${this.texts()}.${editing ? 'edit' : 'new'}`;
    return this.translocoService.translate(key);
  });

  protected readonly heightLabel = (value: number): string =>
    this.translocoService.translate('sport.trail.metres', { count: Math.round(value) });
  protected readonly distanceLabel = (value: number): string => this.kilometresText(value * 1000);

  ngOnInit(): void {
    const id = this.entryId();
    if (this.mode() === 'trip' && id) {
      const trip = this.trailService.tripOf(id);
      if (trip) {
        this.load(trip.track.id, (points) => this.trailDraftService.ofTrip(trip, points));
      }
    } else if (this.mode() === 'route' && id) {
      const route = this.trailService.routeOf(id);
      if (route) {
        this.load(route.track.id, (points) => this.trailDraftService.ofRoute(route, points));
      }
    } else {
      const route = this.trailService.routeOf(this.alongRouteId());
      if (route) {
        const today = this.clockService.today();
        this.load(route.track.id, (points) =>
          this.trailDraftService.alongRoute(route, points, today),
        );
        this.saved.set(this.trailDraftService.empty(today));
      }
    }
  }

  protected change(change: Partial<TrailDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: TextField, event: Event): void {
    const { value } = event.target as HTMLInputElement | HTMLTextAreaElement;
    this.change({ [field]: value });
  }

  protected follow(event: Event): void {
    this.following.set((event.target as HTMLInputElement).checked);
  }

  protected pick(pick: MapPick): void {
    if (this.loading()) {
      return;
    }
    const picked: TrackPoint = { ...pick, elevation: null };
    const last = this.trailDraftService.lastPoint(this.draft());
    if (!last) {
      this.draft.update((draft) => this.trailDraftService.withSegment(draft, [picked]));
      return;
    }
    const key = crypto.randomUUID();
    this.draft.update((draft) =>
      this.trailDraftService.withPendingSegment(draft, { key, points: [picked] }),
    );
    const segment = this.following() ? this.routed(last, picked) : this.straight(last, picked);
    segment.subscribe((points) =>
      this.draft.update((draft) =>
        this.trailDraftService.withRoutedSegment(draft, { key, points }),
      ),
    );
  }

  protected undo(): void {
    this.draft.update((draft) => this.trailDraftService.withoutLastSegment(draft));
  }

  protected askToClear(): void {
    this.confirmService.ask({
      titleKey: 'sport.trail.clear.title',
      textKey: 'sport.trail.clear.text',
      cancelKey: 'app.cancel',
      confirmKey: 'sport.trail.clear.ok',
      danger: true,
      onConfirm: () => this.draft.update((draft) => this.trailDraftService.cleared(draft)),
    });
  }

  protected importGpx(event: Event): void {
    const field = event.target as HTMLInputElement;
    const file = field.files?.[0];
    field.value = '';
    if (!file) {
      return;
    }
    this.loading.set(true);
    const imported = this.sportApiService.importTrack(file);
    imported.subscribe({
      next: (track) => {
        const lacksHeights = track.points.some((point) => point.elevation === null);
        const withHeights = lacksHeights ? this.withHeights(track.points) : of(track.points);
        withHeights.subscribe((points) => {
          this.loading.set(false);
          this.draft.update((draft) => ({
            ...this.trailDraftService.withSegment(this.trailDraftService.cleared(draft), points),
            name: draft.name || track.name || '',
            day: this.mode() === 'trip' && track.day ? track.day : draft.day,
            time: draft.time || this.trailDraftService.hours(track.durationSeconds ?? null),
          }));
        });
      },
      error: (problem: unknown) => {
        this.loading.set(false);
        this.toastService.show({ messageKey: messageKeyOf(problem) });
      },
    });
  }

  protected exportGpx(): void {
    const points = this.points();
    if (points.length < 2) {
      this.toastService.show({ messageKey: 'sport.trail.drawFirst' });
      return;
    }
    const name = this.draft().name;
    const fallback = this.translocoService.translate('sport.trail.fileName');
    const gpx = new Blob([this.trailGpxService.write(name, points)], {
      type: 'application/gpx+xml',
    });
    const url = URL.createObjectURL(gpx);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = this.trailGpxService.fileName(name, fallback);
    link.click();
    URL.revokeObjectURL(url);
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (this.routing() || Object.keys(this.errors()).length) {
      return;
    }
    const id = this.entryId() ?? this.newId;
    const draft = this.draft();
    const line = { trackId: this.unchangedTrackId(), points: this.points() };
    const saving =
      this.mode() === 'route'
        ? this.trailService.saveRoute(
            id,
            this.trailDraftService.routePlanOf(draft, this.trailKind()),
            line,
          )
        : this.trailService.saveTrip(
            id,
            this.trailDraftService.tripPlanOf(draft, this.trailKind()),
            line,
          );
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const added = this.mode() === 'route' ? 'sport.trail.routeAdded' : `${this.texts()}.added`;
      this.toastService.show({ messageKey: this.entryId() ? 'sport.toast.saved' : added });
    });
  }

  protected moveToTrash(): void {
    const id = this.entryId();
    if (!id) {
      return;
    }
    const kind = this.mode();
    const moving = this.trailService.moveToTrash(kind, id);
    this.sportSavingService.save(moving, () => {
      this.sportDialogService.close();
      this.toastService.show({
        messageKey: kind === 'route' ? 'sport.trail.routeTrashed' : `${this.texts()}.trashed`,
        params: { name: this.saved().name },
        undo: () =>
          this.sportSavingService.save(this.trailService.restore(kind, id), () => undefined),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }

  protected kilometresText(metres: number): string {
    return this.translocoService.translate('sport.trail.kilometres', {
      distance: this.sportTextService.kilometres(metres),
    });
  }

  private load(trackId: string, draftOf: (points: readonly TrackPoint[]) => TrailDraft): void {
    this.loading.set(true);
    this.trailService.points(trackId).subscribe({
      next: (points) => {
        const draft = draftOf(points);
        this.loadedTrack.set({ id: trackId, points });
        this.draft.set(draft);
        this.saved.set(draft);
        this.loading.set(false);
      },
      error: (problem: unknown) => {
        this.loading.set(false);
        this.toastService.show({ messageKey: messageKeyOf(problem) });
      },
    });
  }

  private unchangedTrackId(): string | null {
    const loaded = this.loadedTrack();
    if (!loaded) {
      return null;
    }
    return JSON.stringify(loaded.points) === JSON.stringify(this.points()) ? loaded.id : null;
  }

  private routed(from: TrackPoint, to: TrackPoint): Observable<readonly TrackPoint[]> {
    const routed = this.sportApiService.routeAlong(this.trailKind(), [from, to]);
    return routed.pipe(
      map((points) => points.slice(1)),
      catchError(() => {
        this.toastService.show({ messageKey: 'sport.trail.routingFailed' });
        return this.straight(from, to);
      }),
    );
  }

  private straight(from: TrackPoint, to: TrackPoint): Observable<readonly TrackPoint[]> {
    const line = this.trailGeometryService.straightLine(from, to, STRAIGHT_STEP_METRES);
    return this.withHeights([from, ...line]).pipe(map((points) => points.slice(1)));
  }

  private withHeights(points: readonly TrackPoint[]): Observable<readonly TrackPoint[]> {
    const sample = this.trailGeometryService.sample(points, MOST_HEIGHTS_ASKED);
    const filled = this.sportApiService.heights(sample);
    return filled.pipe(catchError(() => of(sample)));
  }
}
