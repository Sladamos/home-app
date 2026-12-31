import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { TripsApiService } from '../data/trips-api.service';
import { Place, Trip } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsTextService } from '../shared/trips-text.service';
import { SettlementTextService } from './settlement-text.service';

interface DayGroup {
  readonly day: string;
  readonly title: string;
  readonly places: readonly Place[];
}

interface OtherMark {
  readonly name: string;
  readonly wants: boolean;
  readonly been: boolean;
}

@Component({
  selector: 'app-places-tab',
  imports: [TranslocoDirective],
  templateUrl: './places-tab.html',
  host: { '[class.dragging]': 'moving() !== null' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlacesTab {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly tripsDialogService = inject(TripsDialogService);
  private readonly settlementTextService = inject(SettlementTextService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);

  readonly trip = input.required<Trip>();

  protected readonly onlyWanted = signal(false);
  protected readonly onlyNotVisited = signal(false);
  protected readonly moving = signal<string | null>(null);
  protected readonly over = signal<string | null>(null);
  protected readonly before = signal<string | null>(null);

  protected readonly shown = computed(() =>
    this.trip().places.filter(
      (place) =>
        (!this.onlyWanted() || this.mine(place).wants) &&
        (!this.onlyNotVisited() || !this.mine(place).been),
    ),
  );

  protected readonly timed = computed(() =>
    this.trip().places.some((place) => !!place.time && !!place.day),
  );

  protected readonly groups = computed<readonly DayGroup[]>(() => {
    const trip = this.trip();
    const shown = this.shown();
    if (!trip.days.length) {
      return [{ day: '', title: '', places: shown }];
    }
    const days = trip.days.map((day) => ({
      day,
      title: this.tripsTextService.dayTitle(day),
      places: shown.filter((place) => place.day === day),
    }));
    const noDay = { day: '', title: '', places: shown.filter((place) => !place.day) };
    return [...days, noDay];
  });

  protected mine(place: Place): { readonly wants: boolean; readonly been: boolean } {
    const me = this.tripsService.me();
    return place.marks.find((mark) => mark.personId === me) ?? { wants: false, been: false };
  }

  protected others(place: Place): readonly OtherMark[] {
    const me = this.tripsService.me();
    return place.marks
      .filter((mark) => mark.personId !== me)
      .map((mark) => ({
        name: this.settlementTextService.name(mark.personId),
        wants: mark.wants,
        been: mark.been,
      }));
  }

  protected add(): void {
    this.tripsDialogService.open({ kind: 'place', id: null });
  }

  protected edit(place: Place): void {
    this.tripsDialogService.open({ kind: 'place', id: place.id });
  }

  protected toggleWants(place: Place, event: Event): void {
    event.stopPropagation();
    const wants = !this.mine(place).wants;
    this.tripsService.save(this.tripsApiService.markPlace(place.id, { wants }), () => undefined);
  }

  protected toggleBeen(place: Place, event: Event): void {
    event.stopPropagation();
    const been = !this.mine(place).been;
    this.tripsService.save(this.tripsApiService.markPlace(place.id, { been }), () => undefined);
  }

  protected startDrag(place: Place, event: DragEvent): void {
    if (this.tripsService.readOnly()) {
      event.preventDefault();
      return;
    }
    event.dataTransfer?.setData('text/plain', place.id);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
    }
    this.moving.set(place.id);
  }

  protected endDrag(): void {
    this.moving.set(null);
    this.over.set(null);
    this.before.set(null);
  }

  protected dragOver(day: string, event: DragEvent): void {
    if (this.moving() === null) {
      return;
    }
    event.preventDefault();
    this.over.set(day);
    const target = (event.target as HTMLElement).closest<HTMLElement>('[data-place]');
    this.before.set(target ? this.placeBefore(target, event.clientY) : null);
  }

  /** Over the upper half of a place the dragged one goes before it, over the lower half after it. */
  private placeBefore(target: HTMLElement, pointerY: number): string | null {
    const box = target.getBoundingClientRect();
    const upper = pointerY < box.top + box.height / 2;
    const next = upper ? target : target.nextElementSibling;
    const id = this.placeIdOf(next);
    return id === this.moving() ? this.placeIdOf(next?.nextElementSibling ?? null) : id;
  }

  private placeIdOf(element: Element | null): string | null {
    return element?.getAttribute('data-place') ?? null;
  }

  protected drop(day: string, event: DragEvent): void {
    event.preventDefault();
    const placeId = this.moving();
    const place = this.trip().places.find((candidate) => candidate.id === placeId);
    const before = this.before();
    this.endDrag();
    if (!place) {
      return;
    }
    const sortKey = this.sortKeyFor(place, { day, before });
    if (place.day === (day || undefined) && sortKey === place.sortKey) {
      return;
    }
    const move = { version: place.version, day: day || undefined, sortKey };
    this.tripsService.save(this.tripsApiService.movePlace(place.id, move), () => undefined);
  }

  private sortKeyFor(
    place: Place,
    target: { readonly day: string; readonly before: string | null },
  ): number {
    const list = this.trip()
      .places.filter(
        (candidate) => (candidate.day ?? '') === target.day && candidate.id !== place.id,
      )
      .filter((candidate) => !candidate.time);
    const index = target.before
      ? list.findIndex((candidate) => candidate.id === target.before)
      : -1;
    if (index < 0) {
      const last = list.at(-1);
      return last ? last.sortKey + 1 : 1;
    }
    const next = list[index].sortKey;
    const previous = index > 0 ? list[index - 1].sortKey : next - 2;
    return (previous + next) / 2;
  }
}
