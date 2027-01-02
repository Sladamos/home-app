import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { filter, map } from 'rxjs/operators';
import { SportBackupService } from './backup/sport-backup.service';
import { ChessStatsService } from './chess/chess-stats.service';
import { ChessService } from './chess/chess.service';
import { CsService } from './games/cs.service';
import { LolService } from './games/lol.service';
import { SportLoadingService } from './data/sport-loading.service';
import { ExerciseForm } from './gym/exercise-form';
import { GymService } from './gym/gym.service';
import { PlanForm } from './gym/plan-form';
import { WorkoutForm } from './gym/workout-form';
import { BloodPressureForm } from './health/blood-pressure-form';
import { BloodPressureService } from './health/blood-pressure.service';
import { WeightForm } from './health/weight-form';
import { WeightService } from './health/weight.service';
import { SportDialogService } from './shared/sport-dialog.service';
import { SwimForm } from './swim/swim-form';
import { SwimService } from './swim/swim.service';
import { TrailForm } from './trail/trail-form';
import { TrailService } from './trail/trail.service';

export const SIDE_PAGES = [
  'swimming',
  'mountains',
  'bike',
  'workouts',
  'plan',
  'exercises',
  'weight',
  'bloodPressure',
  'chessGames',
  'openings',
  'cs',
  'lol',
  'trash',
] as const;
export const SIDE_GROUPS = ['gym', 'health', 'chess', 'games'] as const;
type SidePage = (typeof SIDE_PAGES)[number];

interface PageLink {
  readonly name: SidePage;
  readonly address: string;
  readonly count: number;
  readonly open: boolean;
}

interface SidePlace {
  readonly name: SidePage | (typeof SIDE_GROUPS)[number];
  readonly address: string;
  readonly count: number | null;
  readonly open: boolean;
  readonly tabs: readonly PageLink[];
}

@Component({
  selector: 'app-sport-layout',
  imports: [
    AppIcon,
    BloodPressureForm,
    ExerciseForm,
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
  private readonly chessService = inject(ChessService);
  private readonly chessStatsService = inject(ChessStatsService);
  private readonly csService = inject(CsService);
  private readonly lolService = inject(LolService);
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

  protected readonly places = computed<readonly SidePlace[]>(() => {
    const trashCount =
      this.swimService.trash().length +
      this.weightService.trash().length +
      this.bloodPressureService.trash().length +
      this.gymService.trash().length +
      this.trailService.routeTrash().length +
      this.trailService.tripTrash().length;
    return [
      this.single(this.page('swimming', '/swimming', this.swimService.swims().length)),
      this.single(this.page('mountains', '/mountains', this.trailService.tripsOf('HIKE').length)),
      this.single(this.page('bike', '/bike', this.trailService.tripsOf('RIDE').length)),
      this.group('gym', [
        this.page('workouts', '/workouts', this.gymService.workouts().length),
        this.page('plan', '/plan', this.gymService.plans().length),
        this.page('exercises', '/exercises', this.gymService.exercises().length),
      ]),
      this.group('health', [
        this.page('weight', '/weight', this.weightService.weights().length),
        this.page(
          'bloodPressure',
          '/blood-pressure',
          this.bloodPressureService.bloodPressures().length,
        ),
      ]),
      this.group('chess', [
        this.page('chessGames', '/chess', this.chessService.games().length),
        this.page(
          'openings',
          '/openings',
          this.chessStatsService.openingsOf(this.chessService.games()).length,
        ),
      ]),
      this.group('games', [
        this.page('cs', '/cs', this.csService.matches().length),
        this.page('lol', '/lol', this.lolService.games().length),
      ]),
      this.single(this.page('trash', '/trash', trashCount)),
    ];
  });
  protected readonly tabs = computed(
    () => this.places().find((place) => place.open && place.tabs.length)?.tabs ?? [],
  );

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

  private page(name: SidePage, address: string, count: number): PageLink {
    return { name, address, count, open: this.url().startsWith(address) };
  }

  private single({ name, address, count, open }: PageLink): SidePlace {
    return { name, address, count, open, tabs: [] };
  }

  private group(name: (typeof SIDE_GROUPS)[number], tabs: readonly PageLink[]): SidePlace {
    const open = tabs.some((tab) => tab.open);
    return { name, address: tabs[0].address, count: null, open, tabs };
  }
}
