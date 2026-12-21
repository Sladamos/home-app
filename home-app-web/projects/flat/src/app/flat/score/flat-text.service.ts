import { Injectable, inject } from '@angular/core';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { Criterion, Flat, IMPRESSIONS } from '../data/flat-models';
import { FlatScoreService } from './flat-score.service';

const DATE_LENGTH = 10;
const LIKED = 4;

@Injectable({ providedIn: 'root' })
export class FlatTextService {
  private readonly flatScoreService = inject(FlatScoreService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);

  money(amount: number): string {
    return this.text('flat.money', { amount: this.localFormatService.number(Math.round(amount)) });
  }

  monthlyCost(flat: Flat): string {
    const cost = this.flatScoreService.monthlyCost(flat);
    return cost > 0 ? this.money(cost) : this.unknown();
  }

  size({ facts }: Flat): string {
    return facts.size === undefined ? this.unknown() : this.squareMetres(facts.size);
  }

  squareMetres(size: number): string {
    const digits = Number.isInteger(size) ? 0 : 1;
    return this.text('flat.squareMetres', { size: this.localFormatService.number(size, digits) });
  }

  floor({ facts }: Flat): string {
    if (facts.floor === undefined) {
      return this.unknown();
    }
    return facts.floor === 0
      ? this.text('flat.groundFloor')
      : this.text('flat.floorNumber', { floor: facts.floor });
  }

  commute({ facts }: Flat): string {
    return facts.commuteMinutes === undefined
      ? this.unknown()
      : this.text('flat.minutes', { minutes: facts.commuteMinutes });
  }

  about(flat: Flat): string {
    const { size, floor, commuteMinutes } = flat.facts;
    const parts = [
      ...(size === undefined ? [] : [this.size(flat)]),
      ...(floor === undefined ? [] : [this.floor(flat)]),
      ...(commuteMinutes === undefined
        ? []
        : [this.text('flat.minutesToWork', { minutes: commuteMinutes })]),
    ];
    return parts.join(' · ');
  }

  visit(visitAt: string): string {
    const day = visitAt.slice(0, DATE_LENGTH);
    const time = this.localFormatService.time(visitAt);
    if (day === this.clockService.today()) {
      return this.text('flat.visit.today', { time });
    }
    const date = this.localFormatService.weekdayAndDay(day, 'short');
    return this.text('flat.visit.onDay', { date, time });
  }

  value(flat: Flat, criterion: Criterion): string {
    switch (criterion) {
      case 'COST':
        return this.monthlyCost(flat);
      case 'COMMUTE':
        return this.commute(flat);
      case 'SIZE':
        return this.size(flat);
      case 'BRIGHT':
        return this.outOfFive(flat.impressions.bright);
      case 'QUIET':
        return this.outOfFive(flat.impressions.quiet);
      case 'KITCHEN':
        return this.outOfFive(flat.impressions.kitchen);
      case 'LIFT':
        return flat.amenities.includes('LIFT') ? this.text('flat.yes') : this.floor(flat);
      default:
        return this.text(flat.amenities.includes(criterion) ? 'flat.yes' : 'flat.no');
    }
  }

  names(criteria: readonly Criterion[]): string {
    return criteria.map((criterion) => this.text(`flat.criterion.${criterion}`)).join(', ');
  }

  advantages({ amenities, impressions }: Flat): readonly string[] {
    const liked = IMPRESSIONS.filter((impression) => impressions[impression] >= LIKED);
    return [
      ...liked.map((impression) => this.text(`flat.impression.${impression}`)),
      ...amenities.map((amenity) => this.text(`flat.amenity.${amenity}`)),
    ];
  }

  private outOfFive(value: number): string {
    return this.text('flat.outOfFive', { value });
  }

  private unknown(): string {
    return this.text('flat.unknown');
  }

  private text(key: string, params: Record<string, string | number> = {}): string {
    return this.translocoService.translate(key, params);
  }
}
