import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { filter, map } from 'rxjs/operators';
import { SportBackupService } from './backup/sport-backup.service';
import { ChessStatsService } from './chess/chess-stats.service';
import { ChessService } from './chess/chess.service';
import { SportLoadingService } from './data/sport-loading.service';
import { ExerciseForm } from './gym/exercise-form';
import { GymService } from './gym/gym.service';
import { PlanForm } from './gym/plan-form';
import { WorkoutForm } from './gym/workout-form';
import { BloodPressureForm } from './health/blood-pressure-form';
import { BloodPressureService } from './health/blood-pressure.service';
import { WeightForm } from './health/weight-form';
import { WeightService } from './health/weight.service';
import { CruiseForm } from './sailing/cruise-form';
import { LogbookForm } from './sailing/logbook-form';
import { SailingService } from './sailing/sailing.service';
import { SportDialogService } from './shared/sport-dialog.service';
import { SwimForm } from './swim/swim-form';
import { SwimService } from './swim/swim.service';
import { TrailForm } from './trail/trail-form';
import { TrailService } from './trail/trail.service';

export const SIDE_PAGES = [
  'swimming',
  'sailing',
  'mountains',
  'bike',
  'plan',
  'workouts',
  'exercises',
  'weight',
  'bloodPressure',
  'chessGames',
  'openings',
  'trash',
] as const;
export const SIDE_SECTIONS = ['water', 'terrain', 'gym', 'health', 'chess', 'tidying'] as const;
type SidePage = (typeof SIDE_PAGES)[number];

interface SideSection {
  readonly name: (typeof SIDE_SECTIONS)[number];
  readonly pages: readonly {
    readonly name: SidePage;
    readonly address: string;
    readonly count: number;
    readonly open: boolean;
  }[];
}

@Component({
  selector: 'app-sport-layout',
  imports: [
    AppIcon,
    BloodPressureForm,
    CruiseForm,
    ExerciseForm,
    LogbookForm,
    PlanForm,
    RouterOutlet,
    SwimForm,
    TrailForm,
    TranslocoDirective,
    WeightForm,
    WorkoutForm,
  ],
  templateUrl: './sport-layout.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SportLayout {
  private readonly swimService = inject(SwimService);
  private readonly weightService = inject(WeightService);
  private readonly bloodPressureService = inject(BloodPressureService);
  private readonly gymService = inject(GymService);
  private readonly trailService = inject(TrailService);
  private readonly sailingService = inject(SailingService);
  private readonly chessService = inject(ChessService);
  private readonly chessStatsService = inject(ChessStatsService);
  private readonly router = inject(Router);
  protected readonly sportLoadingService = inject(SportLoadingService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportBackupService = inject(SportBackupService);

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );

  protected readonly overviewOpen = computed(() => this.url().startsWith('/overview'));

  protected readonly sections = computed<readonly SideSection[]>(() => {
    const trashCount =
      this.swimService.trash().length +
      this.weightService.trash().length +
      this.bloodPressureService.trash().length +
      this.gymService.trash().length +
      this.trailService.routeTrash().length +
      this.trailService.tripTrash().length +
      this.sailingService.trash().length;
    return [
      {
        name: 'water',
        pages: [
          this.page('swimming', '/swimming', this.swimService.swims().length),
          this.page('sailing', '/sailing', this.sailingService.cruises().length),
        ],
      },
      {
        name: 'terrain',
        pages: [
          this.page('mountains', '/mountains', this.trailService.tripsOf('HIKE').length),
          this.page('bike', '/bike', this.trailService.tripsOf('RIDE').length),
        ],
      },
      {
        name: 'gym',
        pages: [
          this.page('plan', '/plan', this.gymService.plans().length),
          this.page('workouts', '/workouts', this.gymService.workouts().length),
          this.page('exercises', '/exercises', this.gymService.exercises().length),
        ],
      },
      {
        name: 'health',
        pages: [
          this.page('weight', '/weight', this.weightService.weights().length),
          this.page(
            'bloodPressure',
            '/blood-pressure',
            this.bloodPressureService.bloodPressures().length,
          ),
        ],
      },
      {
        name: 'chess',
        pages: [
          this.page('chessGames', '/chess', this.chessService.games().length),
          this.page(
            'openings',
            '/openings',
            this.chessStatsService.openingsOf(this.chessService.games()).length,
          ),
        ],
      },
      { name: 'tidying', pages: [this.page('trash', '/trash', trashCount)] },
    ];
  });

  constructor() {
    this.sportLoadingService.load();
  }

  protected restoreBackup(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.sportBackupService.restore(file);
    }
  }

  protected open(address: string): void {
    void this.router.navigateByUrl(address);
  }

  private page(name: SidePage, address: string, count: number) {
    return { name, address, count, open: this.url().startsWith(address) };
  }
}
