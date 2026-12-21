import { Injectable, inject } from '@angular/core';
import { Amenity, Criterion, Flat, Impression } from '../data/flat-models';
import { FlatService } from '../data/flat.service';

export const CRITERIA: readonly Criterion[] = [
  'COST',
  'COMMUTE',
  'SIZE',
  'PETS',
  'BRIGHT',
  'QUIET',
  'KITCHEN',
  'BALCONY',
  'LIFT',
  'WASHER',
  'STORAGE',
];

const IMPRESSION_OF: Partial<Record<Criterion, Impression>> = {
  BRIGHT: 'bright',
  QUIET: 'quiet',
  KITCHEN: 'kitchen',
};
const HIGHEST_FLOOR_WITHOUT_LIFT = 2;
const NO_LIMIT = 0;

/** A value goes from 0 (bad) to 1 (good); null stands for something not known yet. */
@Injectable({ providedIn: 'root' })
export class FlatScoreService {
  private readonly flatService = inject(FlatService);

  monthlyCost({ costs }: Flat): number {
    return costs.rent + costs.administration + costs.utilities;
  }

  startCost(flat: Flat): number {
    return this.monthlyCost(flat) + flat.costs.deposit + flat.costs.commission;
  }

  scoreOf(flat: Flat): number {
    const judged = this.flatService.requirements().map(({ criterion, weight }) => ({
      weight,
      value: this.valueOf(flat, criterion),
    }));
    const known = judged.filter(({ value }) => value !== null);
    const weight = known.reduce((sum, { weight }) => sum + weight, 0);
    const points = known.reduce((sum, { weight, value }) => sum + weight * (value ?? 0), 0);
    return weight > 0 ? Math.round((points / weight) * 100) : 0;
  }

  valueOf(flat: Flat, criterion: Criterion): number | null {
    const limit = this.limitOf(criterion);
    const { size, commuteMinutes } = flat.facts;
    switch (criterion) {
      case 'COST': {
        const cost = this.monthlyCost(flat);
        return cost > 0 ? this.between(1 - (cost - limit * 0.7) / (limit * 0.6)) : null;
      }
      case 'COMMUTE':
        return commuteMinutes === undefined
          ? null
          : this.between(1 - (commuteMinutes - limit * 0.4) / (limit * 0.9));
      case 'SIZE':
        return size === undefined ? null : this.between((size - limit * 0.6) / (limit * 0.6));
      case 'BRIGHT':
      case 'QUIET':
      case 'KITCHEN':
        return (flat.impressions[IMPRESSION_OF[criterion] ?? 'bright'] - 1) / 4;
      case 'LIFT':
        return this.needsNoStairs(flat) ? 1 : 0;
      default:
        return this.has(flat, criterion) ? 1 : 0;
    }
  }

  brokenOf(flat: Flat): readonly Criterion[] {
    return this.flatService
      .requirements()
      .filter(({ required, criterion }) => required && this.breaks(flat, criterion))
      .map(({ criterion }) => criterion);
  }

  ranked(flats: readonly Flat[]): readonly Flat[] {
    const judged = flats.map((flat) => ({
      flat,
      broken: this.brokenOf(flat).length > 0,
      score: this.scoreOf(flat),
    }));
    judged.sort(
      (first, second) => Number(first.broken) - Number(second.broken) || second.score - first.score,
    );
    return judged.map(({ flat }) => flat);
  }

  private breaks(flat: Flat, criterion: Criterion): boolean {
    const limit = this.limitOf(criterion);
    const { size, commuteMinutes } = flat.facts;
    switch (criterion) {
      case 'COST':
        return this.monthlyCost(flat) > limit;
      case 'COMMUTE':
        return commuteMinutes !== undefined && commuteMinutes > limit;
      case 'SIZE':
        return size !== undefined && size < limit;
      default:
        return this.valueOf(flat, criterion) === 0;
    }
  }

  private limitOf(criterion: Criterion): number {
    const requirement = this.flatService
      .requirements()
      .find((known) => known.criterion === criterion);
    return requirement?.limit ?? NO_LIMIT;
  }

  private needsNoStairs(flat: Flat): boolean {
    const { floor } = flat.facts;
    return this.has(flat, 'LIFT') || (floor !== undefined && floor <= HIGHEST_FLOOR_WITHOUT_LIFT);
  }

  private has({ amenities }: Flat, amenity: Amenity): boolean {
    return amenities.includes(amenity);
  }

  private between(value: number): number {
    return Math.min(1, Math.max(0, value));
  }
}
