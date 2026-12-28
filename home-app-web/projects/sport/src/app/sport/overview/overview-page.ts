import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ChessService } from '../chess/chess.service';
import { GymStatsService } from '../gym/gym-stats.service';
import { GymService } from '../gym/gym.service';
import { WeightService } from '../health/weight.service';
import { CruiseStatsService } from '../sailing/cruise-stats.service';
import { SailingGeometryService } from '../sailing/sailing-geometry.service';
import { SailingService } from '../sailing/sailing.service';
import { ChartStack } from '../shared/chart-models';
import { SportDayService } from '../shared/sport-day.service';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportTextService } from '../shared/sport-text.service';
import { StackedBarChart } from '../shared/stacked-bar-chart';
import { SwimStatsService } from '../swim/swim-stats.service';
import { SwimService } from '../swim/swim.service';
import { TrailStatsService } from '../trail/trail-stats.service';
import { TrailService } from '../trail/trail.service';
import { ActivityIcon } from './activity-icon';
import {
  Activity,
  ActivityKind,
  HeatDay,
  OverviewStatsService,
  WEEKLY_KINDS,
} from './overview-stats.service';

const RECENT = 9;
const WEIGHT_DAYS = 30;
const KIND_COLOURS: Readonly<Record<ActivityKind, string>> = {
  SWIM: 'var(--swim)',
  GYM: 'var(--gym)',
  HIKE: 'var(--hike)',
  RIDE: 'var(--ride)',
  SAIL: 'var(--sail)',
};
const KIND_NAMES = {
  SWIM: 'sport.side.swimming',
  GYM: 'sport.side.gym',
  HIKE: 'sport.side.mountains',
  RIDE: 'sport.side.bike',
  SAIL: 'sport.side.sailing',
} as const;

interface RecentActivity {
  readonly activity: Activity;
  readonly title: string;
  readonly meta: string;
}

@Component({
  selector: 'app-overview-page',
  imports: [ActivityIcon, StackedBarChart, TranslocoDirective],
  templateUrl: './overview-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OverviewPage implements OnInit {
  protected readonly swimService = inject(SwimService);
  protected readonly swimStatsService = inject(SwimStatsService);
  protected readonly gymService = inject(GymService);
  private readonly gymStatsService = inject(GymStatsService);
  private readonly weightService = inject(WeightService);
  protected readonly trailService = inject(TrailService);
  private readonly trailStatsService = inject(TrailStatsService);
  protected readonly sailingService = inject(SailingService);
  private readonly sailingGeometryService = inject(SailingGeometryService);
  private readonly cruiseStatsService = inject(CruiseStatsService);
  private readonly overviewStatsService = inject(OverviewStatsService);
  private readonly sportDayService = inject(SportDayService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);
  private readonly router = inject(Router);
  protected readonly chessService = inject(ChessService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly kindColours = KIND_COLOURS;
  protected readonly kindNames = KIND_NAMES;
  protected readonly legend = ['SWIM', 'GYM', 'HIKE', 'RIDE', 'SAIL'] as const;
  protected readonly today = computed(() => this.clockService.today());
  protected readonly month = computed(() => this.today().slice(0, 7));

  protected readonly swims = computed(() =>
    this.swimService.swims().filter((swim) => swim.day.startsWith(this.month())),
  );
  protected readonly workouts = computed(() =>
    this.gymService.workouts().filter((workout) => workout.day.startsWith(this.month())),
  );
  protected readonly hikes = computed(() => {
    const year = this.today().slice(0, 4);
    return this.trailService.tripsOf('HIKE').filter((trip) => trip.day.startsWith(year));
  });
  protected readonly hikeClimb = computed(() =>
    this.hikes().reduce((sum, trip) => sum + trip.track.climb, 0),
  );
  protected readonly rides = computed(() => this.trailService.tripsOf('RIDE'));
  protected readonly rideMetres = computed(() =>
    this.rides()
      .filter((trip) => trip.day.startsWith(this.month()))
      .reduce((sum, trip) => sum + trip.track.distance, 0),
  );
  protected readonly lastWeight = computed(() => this.weightService.weights()[0]);
  protected readonly weightChange = computed(() => {
    const last = this.lastWeight();
    const since = this.sportDayService.addDays(this.today(), -WEIGHT_DAYS);
    const before = this.weightService.weights().find((weight) => weight.day <= since);
    return last && before ? last.grams - before.grams : null;
  });
  protected readonly sailed = computed(() =>
    this.cruiseStatsService.summaryOf(this.sailingService.cruises(), this.today()),
  );
  protected readonly nextCruise = computed(
    () =>
      this.sailingService
        .cruises()
        .filter((cruise) => cruise.from > this.today())
        .sort((first, second) => first.from.localeCompare(second.from))[0],
  );
  protected readonly chessRating = computed(() => {
    const record = this.chessService.record();
    return record?.ratings.find((rating) => rating.timeClass === 'RAPID') ?? record?.ratings[0];
  });

  private readonly activities = computed(() =>
    this.overviewStatsService.activitiesOf(
      {
        swims: this.swimService.swims(),
        workouts: this.gymService.workouts(),
        trips: [...this.trailService.tripsOf('HIKE'), ...this.trailService.tripsOf('RIDE')],
        cruises: this.sailingService.cruises(),
      },
      this.today(),
    ),
  );
  protected readonly anything = computed(
    () => this.activities().length > 0 || this.weightService.weights().length > 0,
  );
  protected readonly heat = computed(() =>
    this.overviewStatsService.heatOf(this.activities(), this.today()),
  );
  protected readonly weeks = computed<readonly ChartStack[]>(() =>
    this.overviewStatsService.weeksOf(this.activities(), this.today()).map((week) => {
      const counts = WEEKLY_KINDS.filter((kind) => week[kind] > 0).map(
        (kind) => `${this.translocoService.translate(KIND_NAMES[kind])}: ${week[kind]}`,
      );
      const label = this.localFormatService.dayAndMonth(week.start);
      return {
        label,
        lines: [label, ...counts],
        parts: WEEKLY_KINDS.map((kind) => ({ value: week[kind], colour: KIND_COLOURS[kind] })),
      };
    }),
  );
  protected readonly recent = computed<readonly RecentActivity[]>(() =>
    this.activities()
      .slice(0, RECENT)
      .map((activity) => this.describe(activity)),
  );

  protected readonly countLabel = (value: number): string => this.localFormatService.number(value);

  ngOnInit(): void {
    this.chessService.open();
  }

  protected heatTitle(day: HeatDay): string {
    const date = this.localFormatService.shortDate(day.day);
    if (!day.kinds.length) {
      return date;
    }
    const names = day.kinds.map((kind) => this.translocoService.translate(KIND_NAMES[kind]));
    return `${date}: ${names.join(', ')}`;
  }

  protected open(activity: Activity): void {
    switch (activity.kind) {
      case 'SWIM':
        this.sportDialogService.openSwim(activity.id);
        return;
      case 'GYM':
        this.sportDialogService.openWorkout(activity.id);
        return;
      case 'HIKE':
      case 'RIDE':
        this.sportDialogService.openTrip(activity.kind, activity.id);
        return;
      case 'SAIL':
        this.sailingService.choose(activity.id);
        void this.router.navigateByUrl('/sailing');
    }
  }

  protected signedKilograms(grams: number): string {
    const sign = grams > 0 ? '+' : grams < 0 ? '−' : '';
    return `${sign}${this.sportTextService.kilograms(Math.abs(grams))}`;
  }

  private describe(activity: Activity): RecentActivity {
    const translate = (key: string, params?: Record<string, unknown>) =>
      this.translocoService.translate(key, params);
    switch (activity.kind) {
      case 'SWIM': {
        const swim = this.swimService.swims().find((one) => one.id === activity.id);
        if (!swim) {
          return { activity, title: '', meta: '' };
        }
        const style = translate(`sport.swim.styles.${swim.style}`).toLowerCase();
        const pace = this.sportTextService.clock(this.swimStatsService.pace(swim));
        return {
          activity,
          title: translate('sport.overview.swimTitle', {
            metres: this.sportTextService.whole(swim.distance),
            style,
          }),
          meta: [swim.place, translate('sport.swim.perHundred', { pace })]
            .filter(Boolean)
            .join(' · '),
        };
      }
      case 'GYM': {
        const workout = this.gymService.workouts().find((one) => one.id === activity.id);
        if (!workout) {
          return { activity, title: '', meta: '' };
        }
        const exercises = workout.exercises.length;
        const volume = this.sportTextService.whole(this.gymStatsService.volumeKilograms(workout));
        return {
          activity,
          title: workout.name,
          meta: translate(
            this.localFormatService.pluralKey('sport.overview.workoutMeta', exercises),
            { count: exercises, volume },
          ),
        };
      }
      case 'HIKE':
      case 'RIDE': {
        const trip = this.trailService.tripsOf(activity.kind).find((one) => one.id === activity.id);
        if (!trip) {
          return { activity, title: '', meta: '' };
        }
        const distance = translate('sport.trail.kilometres', {
          distance: this.sportTextService.kilometres(trip.track.distance),
        });
        const speed = this.trailStatsService.speedOf(trip);
        const second =
          activity.kind === 'HIKE'
            ? translate('sport.overview.climb', {
                metres: this.sportTextService.whole(trip.track.climb),
              })
            : speed === null
              ? ''
              : translate('sport.trail.kilometresPerHour', {
                  speed: this.localFormatService.number(speed, 1),
                });
        return { activity, title: trip.name, meta: [distance, second].filter(Boolean).join(' · ') };
      }
      case 'SAIL': {
        const cruise = this.sailingService.cruises().find((one) => one.id === activity.id);
        if (!cruise) {
          return { activity, title: '', meta: '' };
        }
        const miles = translate('sport.sailing.inMiles', {
          miles: this.localFormatService.number(
            this.sailingGeometryService.miles(cruise.waypoints),
            1,
          ),
        });
        const hours =
          cruise.hours === null ? '' : translate('sport.sailing.inHours', { hours: cruise.hours });
        return { activity, title: cruise.name, meta: [miles, hours].filter(Boolean).join(' · ') };
      }
    }
  }
}
