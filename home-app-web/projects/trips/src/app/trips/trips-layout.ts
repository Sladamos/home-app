import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { filter, map } from 'rxjs/operators';
import { TripsBackupService } from './backup/trips-backup.service';
import { TripStatus } from './data/trips-models';
import { TripsService } from './data/trips.service';
import { CostForm } from './forms/cost-form';
import { PlaceForm } from './forms/place-form';
import { StayForm } from './forms/stay-form';
import { TripForm } from './forms/trip-form';
import { TripsDialogService } from './shared/trips-dialog.service';

export const SIDE_PAGES = ['planned', 'ideas', 'past', 'trash'] as const;
type SidePage = (typeof SIDE_PAGES)[number];

const STATUS_OF_PAGE: Readonly<Record<string, TripStatus>> = {
  planned: 'PLANNED',
  ideas: 'IDEA',
  past: 'PAST',
};

export const PAGE_OF_STATUS: Readonly<Record<TripStatus, SidePage>> = {
  PLANNED: 'planned',
  IDEA: 'ideas',
  PAST: 'past',
};

interface SidePlace {
  readonly name: SidePage;
  readonly address: string;
  readonly count: number;
  readonly open: boolean;
}

@Component({
  selector: 'app-trips-layout',
  imports: [AppIcon, CostForm, PlaceForm, RouterOutlet, StayForm, TranslocoDirective, TripForm],
  templateUrl: './trips-layout.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TripsLayout {
  private readonly router = inject(Router);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsDialogService = inject(TripsDialogService);
  protected readonly tripsBackupService = inject(TripsBackupService);

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );

  private readonly openStatus = computed<TripStatus | null>(() => {
    const url = this.url();
    if (url.startsWith('/trip/')) {
      return this.tripsService.current()?.status ?? null;
    }
    return null;
  });

  protected readonly places = computed<readonly SidePlace[]>(() =>
    SIDE_PAGES.map((name) => {
      const address = `/${name}`;
      const status = STATUS_OF_PAGE[name];
      const count = status
        ? this.tripsService.tripsOf(status).length
        : this.tripsService.trash().length;
      const open = this.url().startsWith(address) || (!!status && this.openStatus() === status);
      return { name, address, count, open };
    }),
  );

  constructor() {
    this.tripsService.load();
    this.tripsService.startPolling();
    inject(DestroyRef).onDestroy(() => this.tripsService.stopPolling());
  }

  protected restoreBackup(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.tripsBackupService.restore(file);
    }
  }

  protected open(address: string): void {
    void this.router.navigateByUrl(address);
  }
}
